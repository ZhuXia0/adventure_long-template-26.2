package com.adventure_long;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative Xiao Fung combat and six-node breathing chain. */
public final class XiaoFungEntity extends Monster implements GeoEntity {
    private final BossPursuit pursuit = new BossPursuit();

    public static final float MAX_HEALTH=600.0f,MELEE_DAMAGE=10.0f,SKILL_DAMAGE=12.0f;
    public static final int ARENA_RADIUS=18,ENRAGE_THRESHOLD=300;
    public enum State { SPAWN,IDLE,CROUCH,ALERT,CHASE,MELEE_SWING,SKILL_TELEGRAPH,
        SKILL_EXECUTE,BREATH_CHAIN,DISGUISE,STAGGER,DEATH,ENRAGED_COMBO }
    public enum Skill { NONE,INHALE_DRAW,GALE_BLAST,VENT_DASH,VORTEX_BIND }
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(XiaoFungEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> STATE_AGE=SynchedEntityData.defineId(XiaoFungEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(XiaoFungEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED=SynchedEntityData.defineId(XiaoFungEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> HOP_START=SynchedEntityData.defineId(XiaoFungEntity.class,EntityDataSerializers.LONG);
    private final AnimatableInstanceCache animationCache=GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar=new ServerBossEvent(getUUID(),getDisplayName(),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS);
    private final long[] skillReadyAt=new long[4];
    private final Set<UUID> hitVictims=new HashSet<>();
    private int actionStart,nextTargetScan,nextMelee,staggerReadyAt,deathAge;
    private boolean firstServerTick=true,deathDropped;
    private LivingEntity actionTarget;
    private Vec3 hopDirection=Vec3.ZERO;
    private int nextHop;
    private long comboReadyAt;
    private boolean comboLifted;
    private Vec3 comboDestination=Vec3.ZERO;
    private UUID summonId;
    private GlobalPos center;
    private List<GlobalPos> vents=List.of();

    public XiaoFungEntity(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=80;setPersistenceRequired();}
    public static AttributeSupplier.Builder attributes(){return Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH,MAX_HEALTH).add(Attributes.ATTACK_DAMAGE,MELEE_DAMAGE)
        .add(Attributes.MOVEMENT_SPEED,0.28).add(Attributes.KNOCKBACK_RESISTANCE,0.85)
        .add(Attributes.STEP_HEIGHT,1.0).add(Attributes.FOLLOW_RANGE,BossPursuit.RANGE);}
    @Override protected void registerGoals(){ }
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);
        b.define(STATE,State.SPAWN.ordinal()).define(STATE_AGE,0L).define(ACTION,Skill.NONE.ordinal()).define(ENRAGED,false).define(HOP_START,-1000L);}
    public State state(){return State.values()[Math.min(State.values().length-1,entityData.get(STATE))];}
    public Skill skill(){return Skill.values()[Math.min(Skill.values().length-1,entityData.get(ACTION))];}
    public boolean enraged(){return entityData.get(ENRAGED);}
    public int stateAge(){return (int)Math.max(0,Math.min(Integer.MAX_VALUE,level().getGameTime()-entityData.get(STATE_AGE)));}
    public int hopAge(){return (int)(level().getGameTime()-entityData.get(HOP_START));}
    public boolean hopping(){return state()==State.CHASE&&hopAge()<24;}
    public long animationStart(){return hopping()?entityData.get(HOP_START):entityData.get(STATE_AGE);}
    public int animationAge(){return hopping()?hopAge():stateAge();}
    public double animationDuration(){return switch(state()){
        case BREATH_CHAIN,SKILL_EXECUTE->(length(skill())-windup(skill()))/20.0;
        default->0;
    };}
    public boolean hasActionAnimation(){return hopping()||(state()!=State.IDLE&&state()!=State.CROUCH&&state()!=State.CHASE);}
    public UUID summonId(){return summonId;}
    public void setArena(UUID id,BlockPos origin,List<GlobalPos> ventList){summonId=id;center=GlobalPos.of(level().dimension(),origin);vents=List.copyOf(ventList);}

    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return animationCache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new XiaoFungAnimationController());
        controllers.add(new AnimationController<XiaoFungEntity>("enrage_layer",XiaoFungTimings.TRANSITION,test->
            test.animatable().enraged()?test.setAndContinue(RawAnimation.begin().thenLoop("animation.xiao_fung.enrage")):
                com.geckolib.animation.object.PlayState.STOP).additiveAnimations());
    }
    public String animationName(boolean moving){return switch(state()){
        case SPAWN->"spawn";case IDLE->moving?"chase":"idle";case CROUCH->"crouch";case ALERT->"alert";
        case CHASE->hopping()?"chase":"crouch";case MELEE_SWING->"melee_swing";
        case SKILL_TELEGRAPH->"telegraph_"+skill().name().toLowerCase(java.util.Locale.ROOT);
        case SKILL_EXECUTE,BREATH_CHAIN->skill().name().toLowerCase(java.util.Locale.ROOT);
        case DISGUISE->"disguise";case STAGGER->"stagger";case DEATH->"death";case ENRAGED_COMBO->"enraged_combo";};}
    private void enter(State next){entityData.set(STATE,next.ordinal());entityData.set(STATE_AGE,level().getGameTime());actionStart=tickCount;
        if(next!=State.IDLE&&next!=State.CROUCH&&next!=State.CHASE)getNavigation().stop();}
    private int elapsed(){return tickCount-actionStart;}
    private boolean eligible(LivingEntity e){if(e==this||!e.isAlive())return false;
        if(e instanceof Player p)return !p.isSpectator()&&!p.isCreative();return e instanceof Mob m&&m.getTarget()==this;}
    private boolean insideArena(Vec3 p){return position().distanceToSqr(p)<=BossPursuit.RANGE*BossPursuit.RANGE;}

    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){
        if(source.is(net.minecraft.world.damagesource.DamageTypes.FALL))return false;
        if(state()==State.DEATH)return false;boolean hurt=super.hurtServer(level,source,amount);if(!hurt)return false;
        Entity attacker=source.getEntity();if(attacker instanceof LivingEntity living&&eligible(living))setTarget(living);
        if(amount>=7&&state()!=State.BREATH_CHAIN&&state()!=State.ENRAGED_COMBO&&tickCount>=staggerReadyAt&&getRandom().nextFloat()<.18f){
            staggerReadyAt=tickCount+100;enter(State.STAGGER);playSound(XiaoFungSounds.HURT,1.8f,.72f);}
        return true;
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bossBar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bossBar.removePlayer(p);}

    @Override protected void customServerAiStep(ServerLevel level){super.customServerAiStep(level);
        if(firstServerTick){firstServerTick=false;if(center==null)setArena(null,blockPosition(),XiaoFungSummoning.vents(blockPosition(),level.dimension()));
            enter(State.SPAWN);playSound(XiaoFungSounds.VENT,1.8f,.68f);}
        bossBar.setProgress(getHealth()/MAX_HEALTH);
        if(getHealth()<ENRAGE_THRESHOLD&&!enraged()){entityData.set(ENRAGED,true);playSound(XiaoFungSounds.INHALE,2.0f,.82f);}
        if(tickCount>=nextTargetScan){nextTargetScan=tickCount+10;chooseTarget(level);}
        LivingEntity target=getTarget();if(target!=null&&!insideArena(target.position())){setTarget(null);target=null;}
        int age=elapsed();
        switch(state()){
            case SPAWN->{if(age>=XiaoFungTimings.SPAWN)enter(target==null?State.CROUCH:State.ALERT);}
            case IDLE,CROUCH->{if(target!=null)enter(State.ALERT);else if(age>100)enter(state()==State.IDLE?State.CROUCH:State.IDLE);}
            case ALERT->{if(age>=XiaoFungTimings.ALERT)enter(target==null?State.CROUCH:State.CHASE);}
            case CHASE->{if(target==null)enter(State.CROUCH);else chooseCombat(level,target);}
            case MELEE_SWING->tickMelee(level,target,age);
            case SKILL_TELEGRAPH->tickTelegraph(level,target,age);
            case SKILL_EXECUTE,BREATH_CHAIN->tickSkill(level,target,age);
            case STAGGER->{if(age>=XiaoFungTimings.STAGGER)enter(target==null?State.CROUCH:State.CHASE);}
            case DISGUISE->{if(target!=null)enter(State.ALERT);}
            case ENRAGED_COMBO->tickEnragedCombo(level,age);
            case DEATH->{ }
        }
    }
    private void chooseTarget(ServerLevel level){LivingEntity current=getTarget();if(current!=null&&eligible(current)&&insideArena(current.position()))return;
        LivingEntity best=null;double distance=Double.MAX_VALUE;
        for(var candidate:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(BossPursuit.RANGE),this::eligible)){
            if(!insideArena(candidate.position()))continue;double d=distanceToSqr(candidate);if(d<distance){distance=d;best=candidate;}}
        setTarget(best);
    }
    private void chooseCombat(ServerLevel level,LivingEntity target){double d=distanceTo(target);face(target);
        if(hopping()) { tickHop();return; }
        if(!onGround())return;
        if(d>16||!hasLineOfSight(target)){if(tickCount>=nextHop)beginHop(target);return;}
        long now=level.getGameTime();int nearby=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(5),this::eligible).size();
        if(enraged()&&target instanceof Player&&now>=comboReadyAt&&d<=16&&hasLineOfSight(target)){
            beginEnragedCombo(target);return;
        }
        if(nearby>=2&&ready(Skill.GALE_BLAST,now)){prepare(Skill.GALE_BLAST,target);return;}
        if((d>10||!hasLineOfSight(target))&&ready(Skill.VORTEX_BIND,now)){prepare(Skill.VORTEX_BIND,target);return;}
        if(d>8&&ready(Skill.VENT_DASH,now)){prepare(Skill.VENT_DASH,target);return;}
        if(d>3&&d<9&&ready(Skill.INHALE_DRAW,now)){prepare(Skill.INHALE_DRAW,target);return;}
        if(d<4.2&&tickCount>=nextMelee){nextMelee=tickCount+20;enter(State.MELEE_SWING);return;}
        if(d<7&&ready(Skill.GALE_BLAST,now)){prepare(Skill.GALE_BLAST,target);return;}
        if(tickCount>=nextHop)beginHop(target);}
    void beginHop(LivingEntity target){
        if(state()!=State.CHASE)enter(State.CHASE);
        Vec3 destination=pursuit.waypoint(this,target.position());
        hopDirection=destination.subtract(position()).multiply(1,0,1).normalize();
        getNavigation().stop();entityData.set(HOP_START,level().getGameTime());nextHop=tickCount+24;
        setDeltaMovement(0,getDeltaMovement().y,0);
    }
    void tickHop(){
        int age=hopAge();
        if(age==5&&onGround()){
            double speed=enraged()?.58:.46;
            setDeltaMovement(hopDirection.x*speed,.55,hopDirection.z*speed);hurtMarked=true;
        } else if(age>5&&age<20&&!onGround()){
            double speed=enraged()?.58:.46;
            setDeltaMovement(hopDirection.x*speed,getDeltaMovement().y,hopDirection.z*speed);
        } else if(onGround())setDeltaMovement(0,getDeltaMovement().y,0);
    }
    private void face(LivingEntity target){getLookControl().setLookAt(target,45,45);float yaw=(float)(Math.atan2(target.getZ()-getZ(),target.getX()-getX())*180/Math.PI)-90;
        setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);}
    void beginEnragedCombo(LivingEntity target){
        actionTarget=target;comboLifted=false;comboReadyAt=level().getGameTime()+180;
        Vec3 delta=target.position().subtract(position()).multiply(1,0,1);
        comboDestination=target.position().subtract(delta.normalize().scale(2));
        entityData.set(ACTION,Skill.NONE.ordinal());enter(State.ENRAGED_COMBO);
    }
    void tickEnragedCombo(ServerLevel level,int age){
        var target=actionTarget;
        if(target==null||!eligible(target)||!insideArena(target.position())){enter(State.CHASE);return;}
        face(target);
        if(age<6&&onGround())setDeltaMovement(0,getDeltaMovement().y,0);
        if(age==6){
            Vec3 delta=comboDestination.subtract(position()).multiply(1,0,1);
            double flight=18;
            setDeltaMovement(delta.x/flight,.72,delta.z/flight);hurtMarked=true;
            playSound(XiaoFungSounds.VENT,2,.9f);
        }
        if(age>6&&age<24&&!onGround()){
            Vec3 delta=comboDestination.subtract(position()).multiply(1,0,1);
            double remaining=Math.max(1,24-age);
            setDeltaMovement(delta.x/remaining,getDeltaMovement().y,delta.z/remaining);
        }
        if(age>=24&&onGround())setDeltaMovement(0,getDeltaMovement().y,0);
        if(age==27&&distanceTo(target)<=6&&hasLineOfSight(target)){
            target.hurtServer(level,damageSources().mobAttack(this),12);
            target.setDeltaMovement(0,1.25,0);syncComboMotion(target);comboLifted=true;
            level.sendParticles(ParticleTypes.GUST,target.getX(),target.getY()+.5,target.getZ(),35,.65,.4,.65,.12);
            playSound(XiaoFungSounds.EXHALE,2.4f,1.15f);
        }
        if(age>27&&age<49&&comboLifted&&distanceTo(target)<=12){
            // Updraft holds the launched target aloft while the air sac inflates.
            target.setDeltaMovement(target.getDeltaMovement().multiply(.8,1,.8).add(0,.075,0));syncComboMotion(target);
            if(age%3==0)level.sendParticles(ParticleTypes.GUST,target.getX(),target.getY()-.4,target.getZ(),5,.5,.3,.5,.02);
        }
        if(age==50&&comboLifted&&distanceTo(target)<=16&&hasLineOfSight(target)){
            target.hurtServer(level,damageSources().mobAttack(this),16);
            Vec3 away=target.position().subtract(position()).multiply(1,0,1).normalize();
            if(away.lengthSqr()<.01)away=getLookAngle().multiply(1,0,1).normalize();
            target.setDeltaMovement(away.x*2.4,.55,away.z*2.4);syncComboMotion(target);
            level.sendParticles(ParticleTypes.GUST,target.getX(),target.getY()+1,target.getZ(),65,1.2,1,1.2,.16);
            playSound(XiaoFungSounds.EXHALE,3,.7f);
        }
        if(age>=72)enter(State.CHASE);
    }
    private void syncComboMotion(LivingEntity target){
        target.hurtMarked=true;
        if(target instanceof ServerPlayer player)player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(target));
    }
    private boolean ready(Skill s,long now){return now>=skillReadyAt[s.ordinal()-1];}
    private int cooldown(Skill s){return switch(s){case INHALE_DRAW->XiaoFungTimings.DRAW_COOLDOWN;case GALE_BLAST->XiaoFungTimings.GALE_COOLDOWN;
        case VENT_DASH->XiaoFungTimings.DASH_COOLDOWN;case VORTEX_BIND->XiaoFungTimings.VORTEX_COOLDOWN;default->0;};}
    private int windup(Skill s){return switch(s){case INHALE_DRAW->XiaoFungTimings.DRAW_WINDUP;case GALE_BLAST->XiaoFungTimings.GALE_WINDUP;
        case VENT_DASH->XiaoFungTimings.DASH_WINDUP;case VORTEX_BIND->XiaoFungTimings.VORTEX_WINDUP;default->0;};}
    private int hitFrame(Skill s){return switch(s){case INHALE_DRAW->XiaoFungTimings.DRAW_HIT;case GALE_BLAST->XiaoFungTimings.GALE_HIT;
        case VENT_DASH->XiaoFungTimings.DASH_HIT;case VORTEX_BIND->XiaoFungTimings.VORTEX_HIT;default->0;};}
    private int length(Skill s){return switch(s){case INHALE_DRAW->XiaoFungTimings.DRAW_LENGTH;case GALE_BLAST->XiaoFungTimings.GALE_LENGTH;
        case VENT_DASH->XiaoFungTimings.DASH_LENGTH;case VORTEX_BIND->XiaoFungTimings.VORTEX_LENGTH;default->0;};}
    private void prepare(Skill s,LivingEntity target){entityData.set(ACTION,s.ordinal());actionTarget=target;hitVictims.clear();
        skillReadyAt[s.ordinal()-1]=level().getGameTime()+cooldown(s);enter(State.SKILL_TELEGRAPH);
        playSound(s==Skill.VORTEX_BIND?XiaoFungSounds.VORTEX:XiaoFungSounds.INHALE,2.0f,enraged()?.92f:.78f);}
    private void tickTelegraph(ServerLevel level,LivingEntity target,int age){if(target!=null)face(target);if(age>=windup(skill()))enter(skill()==Skill.VORTEX_BIND?State.SKILL_EXECUTE:State.BREATH_CHAIN);}
    private void tickSkill(ServerLevel level,LivingEntity target,int age){int clock=age+windup(skill());if(target!=null)face(target);
        if(clock==hitFrame(skill()))execute(level,target);
        if(skill()==Skill.VENT_DASH&&clock>=hitFrame(skill()))dashImpact(level);
        if(clock>=length(skill())){entityData.set(ACTION,Skill.NONE.ordinal());enter(target==null?State.CROUCH:State.CHASE);}}
    private void tickMelee(ServerLevel level,LivingEntity target,int age){if(target!=null)face(target);if(age==XiaoFungTimings.MELEE_HIT&&target!=null&&distanceTo(target)<4.6)
        target.hurtServer(level,damageSources().mobAttack(this),MELEE_DAMAGE);if(age>=XiaoFungTimings.MELEE)enter(target==null?State.CROUCH:State.CHASE);}

    private void execute(ServerLevel level,LivingEntity target){switch(skill()){
        case INHALE_DRAW->draw(level,target);case GALE_BLAST->gale(level);case VENT_DASH->dash(level,target);case VORTEX_BIND->vortex(level,target);default->{ }} }
    private boolean hurtOnce(ServerLevel level,LivingEntity target){if(target==null||!target.isAlive()||!hitVictims.add(target.getUUID()))return false;
        return target.hurtServer(level,damageSources().mobAttack(this),SKILL_DAMAGE);}
    private void draw(ServerLevel level,LivingEntity target){if(target==null||distanceTo(target)>12)return;if(hurtOnce(level,target)){
        Vec3 pull=position().add(0,1.6,0).subtract(target.position()).normalize().scale(1.35);target.push(pull.x,.18,pull.z);}
        level.sendParticles(ParticleTypes.CLOUD,getX(),getY()+1.8,getZ(),32,1.2,.7,1.2,.09);}
    private void gale(ServerLevel level){Vec3 forward=getLookAngle().normalize();AABB box=getBoundingBox().inflate(13,5,13);
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,box,this::eligible)){Vec3 delta=victim.position().subtract(position());double distance=delta.length();
            if(distance>13||distance<.1||delta.normalize().dot(forward)<.45)continue;if(hurtOnce(level,victim)){Vec3 blast=forward.scale(2.2);victim.push(blast.x,.72,blast.z);}}
        level.sendParticles(ParticleTypes.GUST,getX()+forward.x*2,getY()+2.0,getZ()+forward.z*2,70,2.4,1.3,2.4,.16);playSound(XiaoFungSounds.EXHALE,2.7f,.72f);}
    private void dash(ServerLevel level,LivingEntity target){GlobalPos chosen=null;double best=Double.MAX_VALUE;
        for(var vent:vents){if(vent.dimension()!=level.dimension())continue;double score=target==null?vent.pos().distSqr(blockPosition()):vent.pos().distSqr(target.blockPosition());
            if(score<best){best=score;chosen=vent;}}
        Vec3 destination=chosen==null?(target==null?position():target.position()):Vec3.atBottomCenterOf(chosen.pos());
        // Launch through the world instead of teleporting; normal collision handles walls.
        Vec3 direction=destination.subtract(position()).multiply(1,0,1).normalize();
        setDeltaMovement(direction.x*1.05,.6,direction.z*1.05);hurtMarked=true;
        level.sendParticles(ParticleTypes.GUST,getX(),getY()+.5,getZ(),42,1.5,.5,1.5,.13);playSound(XiaoFungSounds.VENT,2.2f,.92f);}
    private void dashImpact(ServerLevel level){
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(1.2),this::eligible))if(hurtOnce(level,victim)){
            Vec3 away=victim.position().subtract(position()).normalize().scale(1.1);victim.push(away.x,.45,away.z);}
    }
    private void vortex(ServerLevel level,LivingEntity target){if(target==null||distanceTo(target)>16)return;if(hurtOnce(level,target)){
        target.setDeltaMovement(target.getDeltaMovement().multiply(.15,0,.15).add(0,.9,0));target.hurtMarked=true;}
        level.sendParticles(ParticleTypes.GUST,target.getX(),target.getY()+1,target.getZ(),50,1.0,1.8,1.0,.1);playSound(XiaoFungSounds.VORTEX,2.0f,.82f);}

    private void tickDeath(ServerLevel level){deathAge++;if(deathAge%3==0)level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.SAND.defaultBlockState()),
        getX(),getY()+Math.max(.2,2.6-deathAge*.04),getZ(),28,1.7,.7,1.7,.12);
        if(deathAge==XiaoFungTimings.DEATH_DROP&&!deathDropped){deathDropped=true;spawnAtLocation(level,new ItemStack(XiaoFungContent.WIND_HIDE,2+getRandom().nextInt(4)));
            spawnAtLocation(level,new ItemStack(XiaoFungContent.XIAO_FUNG_CORE));spawnAtLocation(level,new ItemStack(XiaoFungContent.XUN_STONE_SHARD,2+getRandom().nextInt(3)));playSound(XiaoFungSounds.DEATH,2.5f,.64f);}
        if(deathAge>=XiaoFungTimings.DEATH){XiaoFungSummoning.finish(this);level.broadcastEntityEvent(this,(byte)60);remove(RemovalReason.KILLED);}}
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean hitByPlayer){ }
    @Override public void die(DamageSource source){if(state()==State.DEATH)return;super.die(source);enter(State.DEATH);deathAge=0;getNavigation().stop();}
    @Override protected void tickDeath(){if(level() instanceof ServerLevel server)tickDeath(server);}
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putBoolean("XiaoFungFirstTick",firstServerTick);
        out.putBoolean("XiaoFungDeathDropped",deathDropped);out.putInt("XiaoFungDeathAge",deathAge);if(summonId!=null)out.putString("XiaoFungSummon",summonId.toString());
        if(center!=null){out.putString("XiaoFungDimension",center.dimension().identifier().toString());out.putLong("XiaoFungCenter",center.pos().asLong());}
        out.store("XiaoFungVents",GlobalPos.CODEC.listOf(),vents);out.putBoolean("XiaoFungEnraged",enraged());}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BossPursuit.RANGE);firstServerTick=in.getBooleanOr("XiaoFungFirstTick",false);
        deathDropped=in.getBooleanOr("XiaoFungDeathDropped",false);deathAge=in.getIntOr("XiaoFungDeathAge",0);
        try{String raw=in.getStringOr("XiaoFungSummon","");if(!raw.isEmpty())summonId=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }
        try{String dimension=in.getStringOr("XiaoFungDimension","");if(!dimension.isEmpty())center=GlobalPos.of(
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(dimension)),BlockPos.of(in.getLongOr("XiaoFungCenter",0)));}catch(IllegalArgumentException ignored){ }
        vents=in.read("XiaoFungVents",GlobalPos.CODEC.listOf()).orElse(List.of());entityData.set(ENRAGED,in.getBooleanOr("XiaoFungEnraged",false));enter(isDeadOrDying()?State.DEATH:State.CROUCH);}
    @Override protected SoundEvent getAmbientSound(){return XiaoFungSounds.AMBIENT;}
    @Override protected SoundEvent getHurtSound(DamageSource source){return XiaoFungSounds.HURT;}
    @Override protected SoundEvent getDeathSound(){return XiaoFungSounds.DEATH;}
}
