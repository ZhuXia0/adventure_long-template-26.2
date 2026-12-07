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

/** Server-authoritative Bai Tza combat and six-node breathing chain. */
public final class BaiTzaEntity extends Monster implements GeoEntity {
    private final BossPursuit pursuit = new BossPursuit();
    final BaiTzaIdleSwimming idleSwimming=new BaiTzaIdleSwimming(this);

    public static final float MAX_HEALTH=800.0f,MELEE_DAMAGE=10.0f,SKILL_DAMAGE=10.0f;
    public static final int ARENA_RADIUS=18,CHASE_RANGE=200,ENRAGE_THRESHOLD=400;
    public enum State { SPAWN,IDLE,COIL,ALERT,CHASE,MELEE_SWING,SKILL_TELEGRAPH,
        SKILL_EXECUTE,WATER_CHAIN,LIQUID_ESCAPE,STAGGER,DEATH,TIDAL_RITUAL }
    public enum Skill { NONE,TENTACLE_COIL,DELUGE_SURGE,LIQUEFY_GLIDE,ORB_CAGE }
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(BaiTzaEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> STATE_AGE=SynchedEntityData.defineId(BaiTzaEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(BaiTzaEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED=SynchedEntityData.defineId(BaiTzaEntity.class,EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache animationCache=GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar=new ServerBossEvent(getUUID(),getDisplayName(),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.PROGRESS);
    private final long[] skillReadyAt=new long[4];
    private final Set<UUID> hitVictims=new HashSet<>();
    private int actionStart,nextTargetScan,nextMelee,staggerReadyAt,deathAge;
    private boolean firstServerTick=true,deathDropped;
    private LivingEntity actionTarget;
    private int repositionUntil,castSequence;
    private Vec3 repositionPoint;
    private Vec3 waterEntry;
    private int nextWaterSearch;
    private static final EntityDataAccessor<Boolean> COMBAT=SynchedEntityData.defineId(BaiTzaEntity.class,EntityDataSerializers.BOOLEAN);
    private UUID summonId;
    private GlobalPos center;
    private List<GlobalPos> tides=List.of();

    public BaiTzaEntity(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=80;setPersistenceRequired();
        setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER,0);}
    public static AttributeSupplier.Builder attributes(){return Monster.createMonsterAttributes()
        .add(Attributes.MAX_HEALTH,MAX_HEALTH).add(Attributes.ATTACK_DAMAGE,MELEE_DAMAGE)
        .add(Attributes.MOVEMENT_SPEED,0.28).add(Attributes.KNOCKBACK_RESISTANCE,0.85)
        .add(Attributes.STEP_HEIGHT,1.0).add(Attributes.FOLLOW_RANGE,CHASE_RANGE);}
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level){
        return new net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation(this,level);
    }
    @Override protected void registerGoals(){ }
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);
        b.define(STATE,State.SPAWN.ordinal()).define(STATE_AGE,0L).define(ACTION,Skill.NONE.ordinal()).define(ENRAGED,false).define(COMBAT,false);}
    public boolean combatActive(){return entityData.get(COMBAT);}
    public State state(){return State.values()[Math.min(State.values().length-1,entityData.get(STATE))];}
    public Skill skill(){return Skill.values()[Math.min(Skill.values().length-1,entityData.get(ACTION))];}
    public boolean enraged(){return entityData.get(ENRAGED);}
    public int stateAge(){return (int)Math.max(0,Math.min(Integer.MAX_VALUE,level().getGameTime()-entityData.get(STATE_AGE)));}
    public int animationAge(){
        if(state()==State.SKILL_TELEGRAPH)return (int)Math.round(stateAge()*(double)windup(skill())/Math.max(1,effectiveWindup(skill())));
        return stateAge();
    }
    public long animationStart(){return entityData.get(STATE_AGE);}
    /** A wet foot is not swimming: the entire upright collision body needs water clearance. */
    public boolean swimming(){return isInWater()&&waterColumn(blockPosition())!=null;}
    private double[] waterColumn(BlockPos pos){
        if(!level().getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER))return null;
        BlockPos bottom=pos,top=pos;
        for(int i=0;i<16&&level().getFluidState(bottom.below()).is(net.minecraft.tags.FluidTags.WATER);i++)bottom=bottom.below();
        for(int i=0;i<16&&level().getFluidState(top.above()).is(net.minecraft.tags.FluidTags.WATER);i++)top=top.above();
        double surface=top.getY()+level().getFluidState(top).getHeight(level(),top);
        return surface-bottom.getY()>=getBbHeight()+.3?new double[]{bottom.getY(),surface}:null;
    }
    Vec3 submergedDestination(Vec3 destination){
        double[] column=waterColumn(BlockPos.containing(destination.x,getY(),destination.z));
        if(column==null)column=waterColumn(blockPosition());
        if(column==null)return destination;
        double ceiling=column[1]-getBbHeight()-.25;
        return new Vec3(destination.x,Math.max(column[0]+.1,Math.min(destination.y,ceiling)),destination.z);
    }
    public double animationDuration(){return state()==State.SKILL_EXECUTE||state()==State.WATER_CHAIN
        ?(length(skill())-windup(skill()))/20.0:0;}
    public boolean hasActionAnimation(){return state()!=State.IDLE&&state()!=State.COIL&&state()!=State.CHASE;}
    public UUID summonId(){return summonId;}
    public List<GlobalPos> tides(){return tides;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean canBreatheUnderwater(){return true;}
    @Override public void travel(Vec3 input){
        if(swimming()){
            moveRelative(.02f,input);
            move(net.minecraft.world.entity.MoverType.SELF,getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.9));
        }else if(isInWater()){
            // Thin flowing water uses grounded slithering, with gravity instead of buoyancy.
            moveRelative(onGround()?getSpeed():.02f,input);
            move(net.minecraft.world.entity.MoverType.SELF,getDeltaMovement());
            setDeltaMovement(getDeltaMovement().multiply(.91,.98,.91).add(0,isNoGravity()?0:-.08,0));
        }else super.travel(input);
    }
    public void setArena(UUID id,BlockPos origin,List<GlobalPos> tideList){summonId=id;center=GlobalPos.of(level().dimension(),origin);tides=List.copyOf(tideList);}

    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return animationCache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new BaiTzaAnimationController());
        controllers.add(new AnimationController<BaiTzaEntity>("combat_hair",6,test->test.setAndContinue(
            RawAnimation.begin().thenLoop(test.animatable().combatActive()?"animation.bai_tza.combat_hair":"animation.bai_tza.relaxed_hair"))).additiveAnimations());
        controllers.add(new AnimationController<BaiTzaEntity>("enrage_layer",BaiTzaTimings.TRANSITION,test->
            test.animatable().enraged()?test.setAndContinue(RawAnimation.begin().thenLoop("animation.bai_tza.enrage")):
                com.geckolib.animation.object.PlayState.STOP).additiveAnimations());
    }
    public String animationName(boolean moving){return switch(state()){
        case SPAWN->"spawn";case IDLE->swimming()?idleSwimming.moving()?"swim_fast":"swim_idle":"idle";case COIL->swimming()?idleSwimming.moving()?"swim_fast":"swim_idle":"coil";case ALERT->"alert";
        case CHASE->swimming()?"swim_fast":"slither";case MELEE_SWING->"melee_swing";
        case SKILL_TELEGRAPH->"telegraph_"+skill().name().toLowerCase(java.util.Locale.ROOT);
        case SKILL_EXECUTE,WATER_CHAIN->skill().name().toLowerCase(java.util.Locale.ROOT);
        case LIQUID_ESCAPE->"liquid_escape";case STAGGER->"stagger";case DEATH->"death";case TIDAL_RITUAL->"tidal_ritual";};}
    private void enter(State next){entityData.set(STATE,next.ordinal());entityData.set(STATE_AGE,level().getGameTime());actionStart=tickCount;
        if(next==State.ALERT&&!level().isClientSide())playSound(BaiTzaSounds.ALERT,1.0f,1);
        if(next!=State.IDLE&&next!=State.COIL&&next!=State.CHASE){getNavigation().stop();setDeltaMovement(0,getDeltaMovement().y*.2,0);}}
    private int elapsed(){return tickCount-actionStart;}
    private boolean eligible(LivingEntity e){if(e==this||!e.isAlive())return false;
        if(e instanceof Player p)return !p.isSpectator()&&!p.isCreative();return e instanceof Mob m&&m.getTarget()==this;}
    private boolean insideArena(Vec3 p){return position().distanceToSqr(p)<=CHASE_RANGE*CHASE_RANGE;}

    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){
        if(state()==State.DEATH)return false;boolean hurt=super.hurtServer(level,source,amount);if(!hurt)return false;
        Entity attacker=source.getEntity();if(attacker instanceof LivingEntity living&&eligible(living))setTarget(living);
        if(amount>=7&&state()!=State.WATER_CHAIN&&state()!=State.TIDAL_RITUAL&&tickCount>=staggerReadyAt&&getRandom().nextFloat()<.18f){
            staggerReadyAt=tickCount+100;enter(State.STAGGER);}
        return true;
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bossBar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bossBar.removePlayer(p);}

    @Override protected void customServerAiStep(ServerLevel level){super.customServerAiStep(level);
        if(firstServerTick){firstServerTick=false;if(center==null)setArena(null,blockPosition(),BaiTzaSummoning.tides(blockPosition(),level.dimension()));
            enter(State.SPAWN);playSound(BaiTzaSounds.SPAWN,1.2f,1);}
        bossBar.setProgress(getHealth()/MAX_HEALTH);
        if(getHealth()<=getMaxHealth()*.5f&&!enraged()){
            entityData.set(ENRAGED,true);playSound(BaiTzaSounds.ENRAGE,1.6f,1);
            if(center!=null)tides=BaiTzaSummoning.expandedTides(center.pos(),level.dimension());
            entityData.set(ACTION,Skill.NONE.ordinal());enter(State.TIDAL_RITUAL);
            BaiTzaSummoning.startFlood(this,level);
        }
        BaiTzaSummoning.tickFlood(this,level);
        if(swimming()&&state()==State.CHASE&&tickCount%3==0){
            Vec3 wake=position().subtract(getLookAngle().scale(1.1)).add(0,.6,0);
            level.sendParticles(ParticleTypes.BUBBLE,wake.x,wake.y,wake.z,4,.3,.2,.3,.015);
        }
        tickCage(level);
        if(tickCount>=nextTargetScan){nextTargetScan=tickCount+10;chooseTarget(level);}
        LivingEntity target=getTarget();if(target!=null&&!insideArena(target.position())){setTarget(null);target=null;}
        if(state()!=State.SPAWN&&state()!=State.DEATH&&state()!=State.TIDAL_RITUAL)idleSwimming.eatNearby(level);
        if(target!=null)idleSwimming.stop();
        entityData.set(COMBAT,target!=null&&state()!=State.DEATH);
        int age=elapsed();
        switch(state()){
            case SPAWN->{if(age>=BaiTzaTimings.SPAWN)enter(target==null?State.COIL:State.ALERT);}
            case IDLE,COIL->{if(target!=null)enter(State.ALERT);else {idleSwimming.tick(level);if(age>100)enter(state()==State.IDLE?State.COIL:State.IDLE);}}
            case ALERT->{if(age>=BaiTzaTimings.ALERT)enter(target==null?State.COIL:State.CHASE);}
            case CHASE->{if(target==null)enter(State.COIL);else chooseCombat(level,target);}
            case MELEE_SWING->tickMelee(level,target,age);
            case SKILL_TELEGRAPH->tickTelegraph(level,target,age);
            case SKILL_EXECUTE,WATER_CHAIN->tickSkill(level,target,age);
            case STAGGER->{if(age>=BaiTzaTimings.STAGGER)enter(target==null?State.COIL:State.CHASE);}
            case LIQUID_ESCAPE->{if(target!=null)enter(State.ALERT);}
            case TIDAL_RITUAL->{
                getNavigation().stop();setDeltaMovement(0,0,0);
                if(age%2==0){
                    level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP,getX(),getY()+1.7,getZ(),55,1.7,1.8,1.7,.09);
                    level.sendParticles(ParticleTypes.BUBBLE,getX(),getY()+1,getZ(),45,2,1,2,.12);
                    AbilityEffects.send(level,AbilityEffects.WATER_CHARGE,position().add(0,1.8,0),position().add(0,3,0));
                }
                if(age==60)playSound(BaiTzaSounds.RITUAL,1.25f,1);
                if(age>=120&&age%40==0)playSound(BaiTzaSounds.RITUAL_PULSE,.65f,1);
                if(age>=60&&BaiTzaSummoning.floodComplete(this,level))enter(target==null?State.COIL:State.CHASE);
            }
            case DEATH->{ }
        }
    }
    private void chooseTarget(ServerLevel level){LivingEntity current=getTarget();if(current!=null&&eligible(current)&&insideArena(current.position()))return;
        LivingEntity best=null;double distance=Double.MAX_VALUE;
        for(var candidate:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(CHASE_RANGE),this::eligible)){
            if(!insideArena(candidate.position()))continue;double d=distanceToSqr(candidate);if(d<distance){distance=d;best=candidate;}}
        setTarget(best);
    }
    private void chooseCombat(ServerLevel level,LivingEntity target){double d=distanceTo(target);face(target);
        // The tidal phase seeks water before casting. Phase one fights where it finds its target.
        if(enraged()&&seekWater(level,target))return;
        if(swimming()&&getY()>submergedDestination(position()).y+.2){
            swimToward(submergedDestination(position()));return;
        }
        if(tickCount<repositionUntil&&repositionPoint!=null){moveToward(repositionPoint);return;}
        if(d>10.5||!hasLineOfSight(target)){moveToward(target.position());return;}
        if(d<7){
            Vec3 away=position().subtract(target.position()).multiply(1,0,1).normalize();
            if(away.lengthSqr()<.01)away=new Vec3(1,0,0);
            moveToward(target.position().add(away.scale(10)));return;
        }
        long now=level.getGameTime();
        Skill[] cycle={Skill.TENTACLE_COIL,Skill.DELUGE_SURGE,Skill.ORB_CAGE,Skill.LIQUEFY_GLIDE};
        for(int i=0;i<cycle.length;i++){
            int index=(castSequence+i)%cycle.length;
            if(ready(cycle[index],now)){castSequence=index+1;prepare(cycle[index],target);return;}
        }
        reposition(target);
    }
    private boolean seekWater(ServerLevel level,LivingEntity target){
        if(swimming()){waterEntry=null;return false;}
        if(waterEntry!=null&&(waterColumn(BlockPos.containing(waterEntry))==null
            ||!clearWaterEntry(waterEntry)))waterEntry=null;
        if(waterEntry==null&&tickCount>=nextWaterSearch){
            nextWaterSearch=tickCount+30;double best=Double.MAX_VALUE;
            for(var pos:BlockPos.betweenClosed(blockPosition().offset(-16,-3,-16),blockPosition().offset(16,1,16))){
                if(!level.hasChunkAt(pos)||waterColumn(pos)==null)continue;
                Vec3 candidate=Vec3.atBottomCenterOf(pos);
                double score=position().distanceToSqr(candidate)+.15*target.position().distanceToSqr(candidate);
                if(score>=best||!clearWaterEntry(candidate))continue;
                best=score;waterEntry=candidate;
            }
        }
        if(waterEntry==null)return false;
        repositionPoint=null;repositionUntil=0;getNavigation().stop();
        Vec3 direction=waterEntry.subtract(position()).multiply(1,0,1).normalize();
        double speed=enraged()?.34:.28;
        setDeltaMovement(direction.x*speed,getDeltaMovement().y,direction.z*speed);
        float yaw=(float)Math.toDegrees(Math.atan2(-direction.x,direction.z));
        setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);
        return true;
    }
    private boolean clearWaterEntry(Vec3 destination){
        return clearWaterEntry(position(),destination);
    }
    boolean clearWaterEntry(Vec3 start,Vec3 destination){
        // Check the full body along the approach; never push directly through palace walls.
        Vec3 delta=destination.subtract(start);
        int steps=Math.max(1,(int)Math.ceil(delta.length()*2));
        for(int i=1;i<=steps;i++){
            Vec3 p=start.add(delta.scale((double)i/steps));
            if(!level().noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z)))return false;
        }
        return true;
    }
    private void moveToward(Vec3 destination){
        if(swimming())swimToward(destination);
        else pursuit.move(this,destination,enraged()?1.35:1.05);
    }
    private void reposition(LivingEntity target){
        Vec3 radial=position().subtract(target.position()).multiply(1,0,1).normalize();
        if(radial.lengthSqr()<.01)radial=new Vec3(1,0,0);
        double angle=(castSequence%2==0?1:-1)*Math.PI*.45;
        Vec3 offset=new Vec3(radial.x*Math.cos(angle)-radial.z*Math.sin(angle),swimming()?.1:0,radial.x*Math.sin(angle)+radial.z*Math.cos(angle));
        repositionPoint=target.position().add(offset.scale(10));
        repositionUntil=tickCount+(enraged()?20:28);enter(State.CHASE);
    }
    void swimToward(Vec3 destination){
        getNavigation().stop();
        destination=submergedDestination(destination);
        if(!clearSwimRoute(destination))destination=submergedDestination(pursuit.waypoint(this,destination));
        Vec3 delta=destination.subtract(position());
        double speed=enraged()?.55:.42;
        Vec3 desired=delta.length()<.15?Vec3.ZERO:delta.normalize().scale(Math.min(speed,delta.length()*.35));
        setDeltaMovement(getDeltaMovement().scale(.65).add(desired.scale(.35)));
    }
    private boolean clearSwimRoute(Vec3 destination){
        int steps=Math.max(1,(int)Math.ceil(distanceToSqr(destination)>.01?position().distanceTo(destination)*2:1));
        for(int i=1;i<=steps;i++){Vec3 p=position().lerp(destination,i/(double)steps);
            if(!level().hasChunkAt(BlockPos.containing(p))||!level().noCollision(this,getBoundingBox().move(p.subtract(position()))))return false;}
        return true;
    }
    private void face(LivingEntity target){getLookControl().setLookAt(target,45,45);float yaw=(float)(Math.atan2(target.getZ()-getZ(),target.getX()-getX())*180/Math.PI)-90;
        setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);}
    Vec3 idleCenter(){return center==null?position():Vec3.atBottomCenterOf(center.pos());}
    private boolean ready(Skill s,long now){return now>=skillReadyAt[s.ordinal()-1];}
    private int cooldown(Skill s){return switch(s){case TENTACLE_COIL->BaiTzaTimings.DRAW_COOLDOWN;case DELUGE_SURGE->BaiTzaTimings.GALE_COOLDOWN;
        case LIQUEFY_GLIDE->BaiTzaTimings.DASH_COOLDOWN;case ORB_CAGE->BaiTzaTimings.VORTEX_COOLDOWN;default->0;};}
    private int windup(Skill s){return switch(s){case TENTACLE_COIL->BaiTzaTimings.DRAW_WINDUP;case DELUGE_SURGE->BaiTzaTimings.GALE_WINDUP;
        case LIQUEFY_GLIDE->BaiTzaTimings.DASH_WINDUP;case ORB_CAGE->BaiTzaTimings.VORTEX_WINDUP;default->0;};}
    private int hitFrame(Skill s){return switch(s){case TENTACLE_COIL->BaiTzaTimings.DRAW_HIT;case DELUGE_SURGE->BaiTzaTimings.GALE_HIT;
        case LIQUEFY_GLIDE->BaiTzaTimings.DASH_HIT;case ORB_CAGE->BaiTzaTimings.VORTEX_HIT;default->0;};}
    private int length(Skill s){return switch(s){case TENTACLE_COIL->BaiTzaTimings.DRAW_LENGTH;case DELUGE_SURGE->BaiTzaTimings.GALE_LENGTH;
        case LIQUEFY_GLIDE->BaiTzaTimings.DASH_LENGTH;case ORB_CAGE->BaiTzaTimings.VORTEX_LENGTH;default->0;};}
    private void prepare(Skill s,LivingEntity target){entityData.set(ACTION,s.ordinal());actionTarget=target;hitVictims.clear();
        skillReadyAt[s.ordinal()-1]=level().getGameTime()+cooldown(s);enter(State.SKILL_TELEGRAPH);
        playSound(s==Skill.TENTACLE_COIL?BaiTzaSounds.INHALE:BaiTzaSounds.CHARGE,.95f,enraged()?1.08f:1);}
    private int effectiveWindup(Skill s){return enraged()?Math.max(8,(int)(windup(s)*.8)):windup(s);}
    private void tickTelegraph(ServerLevel level,LivingEntity target,int age){if(target!=null)face(target);
        if(age%6==0){
            Vec3 start=position().add(0,1.8,0);
            AbilityEffects.send(level,AbilityEffects.WATER_CHARGE,start,start.add(getLookAngle()),skill().ordinal());
        }
        if(age>=effectiveWindup(skill()))enter(skill()==Skill.ORB_CAGE?State.SKILL_EXECUTE:State.WATER_CHAIN);}
    private void tickSkill(ServerLevel level,LivingEntity target,int age){int clock=age+effectiveWindup(skill());if(target!=null)face(target);
        if(age==hitFrame(skill())-windup(skill()))execute(level,target);
        if(skill()==Skill.LIQUEFY_GLIDE&&age>=3&&age<=14){
            if(age%2==0)AbilityEffects.send(level,AbilityEffects.WATER_DASH,position().subtract(getDeltaMovement()),position().add(0,.6,0));
            for(var victim:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(1.1),this::eligible))hurtOnce(level,victim);
        }
        if(age>=length(skill())-windup(skill())){entityData.set(ACTION,Skill.NONE.ordinal());if(target==null)enter(State.COIL);else reposition(target);}}
    private void tickMelee(ServerLevel level,LivingEntity target,int age){if(target!=null)face(target);if(age==BaiTzaTimings.MELEE_HIT&&target!=null&&distanceTo(target)<4.6)
        target.hurtServer(level,damageSources().mobAttack(this),MELEE_DAMAGE);if(age>=BaiTzaTimings.MELEE)enter(target==null?State.COIL:State.CHASE);}

    private void execute(ServerLevel level,LivingEntity target){
        Vec3 start=position().add(0,1.7,0);
        Vec3 end=target==null?start.add(getLookAngle().scale(12)):target.getBoundingBox().getCenter();
        int effect=switch(skill()){
            case TENTACLE_COIL->AbilityEffects.WATER_TETHER;case ORB_CAGE->AbilityEffects.WATER_CAGE;
            case LIQUEFY_GLIDE->AbilityEffects.WATER_DASH;default->AbilityEffects.WATER_SURGE;};
        AbilityEffects.send(level,effect,start,end);
        switch(skill()){
        case TENTACLE_COIL->draw(level,target);case DELUGE_SURGE->gale(level);case LIQUEFY_GLIDE->dash(level,target);case ORB_CAGE->vortex(level,target);default->{ }} }
    private boolean hurtOnce(ServerLevel level,LivingEntity target){if(target==null||!target.isAlive()||!hitVictims.add(target.getUUID()))return false;
        return target.hurtServer(level,damageSources().mobAttack(this),SKILL_DAMAGE);}
    private void draw(ServerLevel level,LivingEntity target){if(target==null||distanceTo(target)>12)return;if(hurtOnce(level,target)){
        Vec3 pull=position().add(0,1.6,0).subtract(target.position()).normalize().scale(1.35);target.push(pull.x,.18,pull.z);}
        level.sendParticles(ParticleTypes.BUBBLE,getX(),getY()+1.8,getZ(),32,1.2,.7,1.2,.09);playSound(BaiTzaSounds.TETHER,1.1f,1);}
    private void gale(ServerLevel level){Vec3 forward=getLookAngle().normalize();AABB box=getBoundingBox().inflate(13,5,13);
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,box,this::eligible)){Vec3 delta=victim.position().subtract(position());double distance=delta.length();
            if(distance>13||distance<.1||delta.normalize().dot(forward)<.45)continue;if(hurtOnce(level,victim)){Vec3 blast=forward.scale(2.2);victim.push(blast.x,.72,blast.z);}}
        level.sendParticles(ParticleTypes.SPLASH,getX()+forward.x*2,getY()+2.0,getZ()+forward.z*2,70,2.4,1.3,2.4,.16);playSound(BaiTzaSounds.EXHALE,1.35f,1);}
    private void dash(ServerLevel level,LivingEntity target){GlobalPos chosen=null;double best=Double.MAX_VALUE;
        for(var vent:tides){if(vent.dimension()!=level.dimension())continue;double score=target==null?vent.pos().distSqr(blockPosition()):vent.pos().distSqr(target.blockPosition());
            if(score<best){best=score;chosen=vent;}}
        Vec3 destination=target==null?(chosen==null?position():Vec3.atBottomCenterOf(chosen.pos())):
            target.position().add(position().subtract(target.position()).multiply(1,0,1).normalize().scale(9));
        if(swimming())destination=submergedDestination(destination);
        Vec3 direction=destination.subtract(position()).normalize();
        setDeltaMovement(direction.x*.95,swimming()?direction.y*.95:.25,direction.z*.95);hurtMarked=true;
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(2.2),this::eligible))if(hurtOnce(level,victim)){
            Vec3 away=victim.position().subtract(position()).normalize().scale(1.1);victim.push(away.x,.45,away.z);}
        level.sendParticles(ParticleTypes.SPLASH,getX(),getY()+.5,getZ(),42,1.5,.5,1.5,.13);playSound(BaiTzaSounds.VENT,1.1f,1);}
    private void vortex(ServerLevel level,LivingEntity target){if(target==null||distanceTo(target)>16)return;if(hurtOnce(level,target)){
        target.setDeltaMovement(target.getDeltaMovement().multiply(.15,0,.15).add(0,.5,0));target.hurtMarked=true;
        cageVictim=target.getUUID();cageAnchor=target.position().add(0,.6,0);cageUntil=level.getGameTime()+40;}
        level.sendParticles(ParticleTypes.SPLASH,target.getX(),target.getY()+1,target.getZ(),50,1.0,1.8,1.0,.1);playSound(BaiTzaSounds.VORTEX,1.1f,1);}

    private UUID cageVictim;private Vec3 cageAnchor=Vec3.ZERO;private long cageUntil;
    private void tickCage(ServerLevel level){
        if(cageVictim==null||level.getGameTime()>cageUntil){cageVictim=null;return;}
        if(!(level.getEntity(cageVictim) instanceof LivingEntity victim)||!victim.isAlive()){cageVictim=null;return;}
        Vec3 pull=cageAnchor.subtract(victim.position()).scale(.25);
        victim.setDeltaMovement(pull);victim.hurtMarked=true;
        if(victim instanceof Mob mob)mob.getNavigation().stop();victim.stopUsingItem();
        if(tickCount%4==0)level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP,cageAnchor.x,cageAnchor.y+1,cageAnchor.z,12,.8,1,.8,.02);
    }
    private void tickDeath(ServerLevel level){deathAge++;if(deathAge%3==0)level.sendParticles(ParticleTypes.SPLASH,
        getX(),getY()+Math.max(.2,2.6-deathAge*.04),getZ(),28,1.7,.7,1.7,.12);
        if(deathAge==BaiTzaTimings.DEATH_DROP&&!deathDropped){deathDropped=true;spawnAtLocation(level,new ItemStack(BaiTzaContent.WATER_MEMBRANE,2+getRandom().nextInt(4)));
            spawnAtLocation(level,new ItemStack(BaiTzaContent.BAI_TZA_CORE));spawnAtLocation(level,new ItemStack(BaiTzaContent.DUI_STONE_SHARD,2+getRandom().nextInt(3)));}
        if(deathAge>=BaiTzaTimings.DEATH){BaiTzaSummoning.finish(this);level.broadcastEntityEvent(this,(byte)60);remove(RemovalReason.KILLED);}}
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean hitByPlayer){ }
    @Override public void die(DamageSource source){if(state()==State.DEATH)return;super.die(source);enter(State.DEATH);deathAge=0;getNavigation().stop();}
    @Override protected void tickDeath(){if(level() instanceof ServerLevel server)tickDeath(server);}
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putBoolean("BaiTzaFirstTick",firstServerTick);
        out.putBoolean("BaiTzaDeathDropped",deathDropped);out.putInt("BaiTzaDeathAge",deathAge);if(summonId!=null)out.putString("BaiTzaSummon",summonId.toString());
        if(center!=null){out.putString("BaiTzaDimension",center.dimension().identifier().toString());out.putLong("BaiTzaCenter",center.pos().asLong());}
        out.store("BaiTzaTides",GlobalPos.CODEC.listOf(),tides);out.putBoolean("BaiTzaEnraged",enraged());
        out.putBoolean("BaiTzaRitual",state()==State.TIDAL_RITUAL);}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BossPursuit.RANGE);firstServerTick=in.getBooleanOr("BaiTzaFirstTick",false);
        deathDropped=in.getBooleanOr("BaiTzaDeathDropped",false);deathAge=in.getIntOr("BaiTzaDeathAge",0);
        try{String raw=in.getStringOr("BaiTzaSummon","");if(!raw.isEmpty())summonId=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }
        try{String dimension=in.getStringOr("BaiTzaDimension","");if(!dimension.isEmpty())center=GlobalPos.of(
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(dimension)),BlockPos.of(in.getLongOr("BaiTzaCenter",0)));}catch(IllegalArgumentException ignored){ }
        tides=in.read("BaiTzaTides",GlobalPos.CODEC.listOf()).orElse(List.of());entityData.set(ENRAGED,in.getBooleanOr("BaiTzaEnraged",false));
        enter(isDeadOrDying()?State.DEATH:in.getBooleanOr("BaiTzaRitual",false)?State.TIDAL_RITUAL:State.COIL);}
    @Override protected SoundEvent getAmbientSound(){return combatActive()?null:BaiTzaSounds.AMBIENT;}
    @Override public int getAmbientSoundInterval(){return 240;}
    @Override protected SoundEvent getHurtSound(DamageSource source){return BaiTzaSounds.HURT;}
    @Override protected SoundEvent getDeathSound(){return BaiTzaSounds.DEATH;}
}

