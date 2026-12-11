package com.adventure_long;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

/** Server-authoritative Po Kong combat state machine. */
public final class PoKongEntity extends Monster implements GeoEntity {
    private final BossPursuit pursuit = new BossPursuit();

    // The shared attribute range is extended during mod initialization on both sides.
    public static final float MAX_HEALTH=1500.0f, MELEE_DAMAGE=10.0f, SKILL_DAMAGE=10.0f;
    public static final float ROCKSLIDE_DAMAGE=30.0f;
    public static final float MOUNTAIN_CRASH_DAMAGE=25.0f, SEISMIC_SLAM_DAMAGE=32.0f;
    public static final int ARENA_RADIUS=18, DESTROY_RADIUS=14, ENRAGE_THRESHOLD=750;
    public static final int CHASE_RADIUS=200;
    private static final int ROCK_RANGE=32;
    private static final int SEISMIC_RADIUS=18;
    private static final double SEISMIC_STEP=0.9;
    private static final double FEED_RANGE = 5;
    private static final float FEED_HEALING = 50;
    public enum State { SPAWN, IDLE, ALERT, CHASE, MELEE_SWING, SKILL_TELEGRAPH, SKILL_EXECUTE,
        INFLATE_HOLD, CRASH_LAND, STAGGER, DEATH, SEISMIC_SLAM, SIT_DOWN, SEATED_DEVOUR, STAND_UP }
    public enum Skill { NONE, DEVOUR, MOUNTAIN_CRASH, ROCKSLIDE, BELLOW_BLAST, SEISMIC_SLAM }
    private record Threat(LivingEntity entity,long lastHit) { }
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(PoKongEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> STATE_AGE=SynchedEntityData.defineId(PoKongEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(PoKongEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED=SynchedEntityData.defineId(PoKongEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MELEE_VARIANT=SynchedEntityData.defineId(PoKongEntity.class,EntityDataSerializers.INT);
    private final AnimatableInstanceCache animationCache=GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar=new ServerBossEvent(getUUID(),getDisplayName(),BossEvent.BossBarColor.GREEN,BossEvent.BossBarOverlay.PROGRESS);
    private final long[] skillReadyAt=new long[Skill.values().length-1];
    private Vec3 seismicOrigin=Vec3.ZERO;
    private final Map<UUID,Threat> threats=new HashMap<>();
    private final Set<UUID> hitVictims=new HashSet<>();
    private int actionStart;
    private int nextTargetScan;
    private int nextMelee;
    private int nextPathUpdate, chaseStalledTicks;
    private Vec3 lastChasePosition=Vec3.ZERO;
    private int nextIdleDecision;
    private int idleWalkUntil;
    private Vec3 idleDestination;
    private int meleeSequence;
    private int consecutiveInterrupts;
    private int staggerReadyAt;
    private LivingEntity actionTarget;
    private Mob feedingTarget;
    private long nextFeedingScan;
    private Vec3 lockedPoint=Vec3.ZERO;
    private Vec3 boulderPosition=Vec3.ZERO;
    private Vec3 boulderVelocity=Vec3.ZERO;
    private BlockPos boulderLanding;
    private int boulderTicks;
    private BlockState boulderState=Blocks.ANDESITE.defaultBlockState();
    private int deathAge;
    private boolean deathDropped;
    private boolean firstServerTick=true;
    private UUID summonId;
    private GlobalPos center;
    private List<GlobalPos> wells=List.of();

    public PoKongEntity(EntityType<? extends Monster> type,Level level) {
        super(type,level);
        xpReward=150;
        setPersistenceRequired();
    }

    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        var navigation=new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this,level);
        navigation.setCanPathToTargetsBelowSurface(true);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override public int getMaxFallDistance(){return 3;}

    @Override public void tick() {
        super.tick();
        if(level() instanceof ServerLevel server&&tickCount%4==0&&state()!=State.DEATH
                && state()!=State.SIT_DOWN && state()!=State.SEATED_DEVOUR && state()!=State.STAND_UP)
            clearObstructingBlocks(server,getTarget());
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,MAX_HEALTH)
            .add(Attributes.ATTACK_DAMAGE,MELEE_DAMAGE).add(Attributes.MOVEMENT_SPEED,0.28)
            .add(Attributes.KNOCKBACK_RESISTANCE,1.0)
            .add(Attributes.STEP_HEIGHT,1.25)
            .add(Attributes.FOLLOW_RANGE,CHASE_RADIUS);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE,State.SPAWN.ordinal()).define(STATE_AGE,0L).define(ACTION,Skill.NONE.ordinal())
            .define(ENRAGED,false).define(MELEE_VARIANT,0);
    }

    public State state(){return State.values()[Math.min(State.values().length-1,entityData.get(STATE))];}
    public Skill skill(){return Skill.values()[Math.min(Skill.values().length-1,entityData.get(ACTION))];}
    public int stateAge(){return (int)Math.max(0,Math.min(Integer.MAX_VALUE,level().getGameTime()-entityData.get(STATE_AGE)));}
    /** Full action clock used to keep late-tracking clients on the server hit frame. */
    public int animationAge(){
        int offset=switch(state()){
            case SKILL_EXECUTE -> switch(skill()){
                case DEVOUR -> PoKongTimings.DEVOUR_WINDUP;
                case ROCKSLIDE -> PoKongTimings.ROCK_WINDUP;
                default -> 0;
            };
            case CRASH_LAND -> PoKongTimings.CRASH_WINDUP;
            default -> 0;
        };
        return stateAge()+offset;
    }
    public boolean hasActionAnimation(){return state()!=State.IDLE&&state()!=State.CHASE;}
    public boolean enraged(){return entityData.get(ENRAGED);}
    public int meleeVariant(){return entityData.get(MELEE_VARIANT);}
    public UUID summonId(){return summonId;}
    public GlobalPos arenaCenter(){return center;}
    public List<GlobalPos> wells(){return wells;}

    public void setSummonData(UUID id,GlobalPos center,List<GlobalPos> wells) {
        this.summonId=id;this.center=center;this.wells=List.copyOf(wells);setPersistenceRequired();
    }

    @Override protected void registerGoals() { }

    @Override public boolean removeWhenFarAway(double distance){return false;}

    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount) {
        if(state()==State.DEATH)return false;
        boolean hurt=super.hurtServer(level,source,amount);
        if(!hurt)return false;
        Entity attacker=source.getEntity();
        if(attacker instanceof LivingEntity living && eligible(living)) {
            threats.put(living.getUUID(),new Threat(living,level.getGameTime()));
            setTarget(living);
        } else if(source.getDirectEntity() instanceof LivingEntity living && eligible(living)) {
            threats.put(living.getUUID(),new Threat(living,level.getGameTime()));setTarget(living);
        }
        if(amount>=7&&state()!=State.INFLATE_HOLD&&state()!=State.DEATH&&tickCount>=staggerReadyAt
            &&consecutiveInterrupts<2&&getRandom().nextFloat()<0.18f) {
            consecutiveInterrupts++;staggerReadyAt=tickCount+100;enter(State.STAGGER);
        }
        return true;
    }

    private boolean eligible(LivingEntity entity) {
        if(entity==this||!entity.isAlive())return false;
        if(entity instanceof Player player)return !player.isSpectator();
        return entity instanceof Mob && ((Mob)entity).getTarget()==this;
    }

    @Override public void startSeenByPlayer(ServerPlayer player){super.startSeenByPlayer(player);bossBar.addPlayer(player);}
    @Override public void stopSeenByPlayer(ServerPlayer player){super.stopSeenByPlayer(player);bossBar.removePlayer(player);}

    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return animationCache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new PoKongAnimationController());
        controllers.add(new AnimationController<PoKongEntity>("enrage_layer",PoKongTimings.TRANSITION,test->
            test.animatable().enraged()?test.setAndContinue(RawAnimation.begin().thenLoop("animation.po_kong.enrage")):
                com.geckolib.animation.object.PlayState.STOP).additiveAnimations());
    }

    public String animationName(boolean moving) {
        return switch(state()) {
            case SPAWN -> "spawn";case IDLE -> moving?"walk":"idle";case ALERT -> "alert";case CHASE -> moving?"walk":"idle";
            case MELEE_SWING -> switch(meleeVariant()){case 1->"belly_bump";case 2->"tongue_whip";default->"melee_sweep";};
            case SKILL_TELEGRAPH -> "telegraph_"+skill().name().toLowerCase(java.util.Locale.ROOT);
            case SKILL_EXECUTE -> skill().name().toLowerCase(java.util.Locale.ROOT);
            case INFLATE_HOLD -> "bellow_blast";case CRASH_LAND -> "mountain_crash";
            case STAGGER -> "stagger";case DEATH -> "death";case SEISMIC_SLAM -> "seismic_slam";
            case SIT_DOWN -> "sit_down";
            case SEATED_DEVOUR -> "seated_devour";
            case STAND_UP -> "stand_up";
        };
    }

    private void enter(State state) {
        if(state!=State.IDLE)idleDestination=null;
        if (state != State.SIT_DOWN && state != State.SEATED_DEVOUR) feedingTarget = null;
        entityData.set(STATE,state.ordinal());entityData.set(STATE_AGE,level().getGameTime());actionStart=tickCount;
        if(state==State.ALERT&&!level().isClientSide())playSound(PoKongSounds.ROAR,.85f,1.1f);
        if(state!=State.IDLE&&state!=State.CHASE){getNavigation().stop();Vec3 motion=getDeltaMovement();setDeltaMovement(motion.x*0.2,motion.y,motion.z*0.2);}
    }
    private int elapsed(){return tickCount-actionStart;}

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if(firstServerTick){firstServerTick=false;if(center==null){center=GlobalPos.of(level.dimension(),blockPosition().below());wells=PoKongSummoning.wells(center.pos(),level.dimension());}
            enter(State.SPAWN);level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.TUFF.defaultBlockState()),
            getX(),getY(),getZ(),48,1.2,0.15,1.2,0.08);playSound(PoKongSounds.CRASH,1.15f,1.08f);}
        threats.entrySet().removeIf(entry->!entry.getValue().entity().isAlive()||!insideArena(entry.getValue().entity().position())
            ||level.getGameTime()-entry.getValue().lastHit()>300);
        updateBoulder(level);
        bossBar.setProgress(getHealth()/MAX_HEALTH);
        if(getHealth()<MAX_HEALTH*0.5f&&!enraged()) {
            entityData.set(ENRAGED,true);playSound(PoKongSounds.ROAR,1.3f,.93f);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER,getX(),getY()+5.5,getZ(),16,1.5,1,1.5,0.03);
        }
        if(tickCount>=nextTargetScan){nextTargetScan=tickCount+10;chooseTarget(level);}
        LivingEntity target=getTarget();if(target!=null&&!insideArena(target.position())){setTarget(null);target=null;}
        if ((state() == State.IDLE || state() == State.CHASE) && tryFeeding(level)) return;
        int age=elapsed();
        if(state()!=State.IDLE&&state()!=State.CHASE&&state()!=State.DEATH){getNavigation().stop();Vec3 motion=getDeltaMovement();setDeltaMovement(motion.x*0.48,motion.y,motion.z*0.48);}
        switch(state()) {
            case SPAWN -> {if(age>=PoKongTimings.SPAWN)enter(target==null?State.IDLE:State.ALERT);}
            case IDLE -> {
                if(target!=null){lockedPoint=target.position();enter(State.ALERT);}
                else tickIdleBehaviour(level);
            }
            case ALERT -> {if(age>=PoKongTimings.ALERT)enter(target==null?State.IDLE:State.CHASE);}
            case STAGGER -> {if(age>=PoKongTimings.STAGGER){consecutiveInterrupts=0;enter(target==null?State.IDLE:State.CHASE);}}
            case CHASE -> {
                if(target==null){enter(State.IDLE);getNavigation().stop();}
                else {faceTarget(target);chooseCombat(level,target);}
            }
            case MELEE_SWING -> tickMelee(level,target,age);
            case SKILL_TELEGRAPH -> tickTelegraph(level,target,age);
            case SKILL_EXECUTE -> tickExecute(level,target,age);
            case INFLATE_HOLD -> tickBellow(level,target,age);
            case CRASH_LAND -> tickCrash(level,target,age);
            case SEISMIC_SLAM -> tickSeismicSlam(level,target,age);
            case SIT_DOWN -> {
                if (feedingTarget != null && feedingTarget.isAlive()) faceTarget(feedingTarget);
                if (age >= PoKongTimings.SIT_DOWN) enter(State.SEATED_DEVOUR);
            }
            case SEATED_DEVOUR -> {
                if (age < PoKongTimings.DEVOUR_HIT && feedingTarget != null && feedingTarget.isAlive()) faceTarget(feedingTarget);
                if (age == PoKongTimings.DEVOUR_HIT) swallowMob(level);
                if (age >= PoKongTimings.DEVOUR_LENGTH) enter(State.STAND_UP);
            }
            case STAND_UP -> {
                if (age >= PoKongTimings.STAND_UP) enter(target == null ? State.IDLE : State.CHASE);
            }
            case DEATH -> { }
        }
        if(getTarget()==null&&state()==State.CHASE)enter(State.IDLE);
        if(onGround()&&(state()==State.IDLE||state()==State.CHASE)&&tickCount%15==0&&getDeltaMovement().horizontalDistanceSqr()>0.002)
        playSound(PoKongSounds.STEP,.9f,.96f+getRandom().nextFloat()*.08f);
    }

    private void chooseTarget(ServerLevel level) {
        // Keep pursuing an acquired target through cover instead of forgetting
        // it every scan when a wall or a lower platform hides its body.
        LivingEntity current=getTarget();
        if(current!=null&&eligible(current)&&insideArena(current.position())&&current.level()==level)return;
        LivingEntity best=null;double score=Double.NEGATIVE_INFINITY;
        for(LivingEntity candidate:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(CHASE_RADIUS),e->eligible(e)&&insideArena(e.position()))) {
            boolean remembered=threats.containsKey(candidate.getUUID());

            double distance=distanceToSqr(candidate);double threat=remembered?(level.getGameTime()-threats.get(candidate.getUUID()).lastHit())*0.02:0;
            double rating=(remembered?100:0)-distance*0.08-threat;
            if(rating>score){score=rating;best=candidate;}
        }
        setTarget(best);
    }

    /** Slow exploratory walks interleaved with pauses, preempted by ALERT. */
    private void tickIdleBehaviour(ServerLevel level) {
        if(idleDestination!=null){
            Vec3 to=idleDestination.subtract(position()).multiply(1,0,1);
            if(to.horizontalDistanceSqr()<1.5||tickCount>=idleWalkUntil){
                idleDestination=null;getNavigation().stop();nextIdleDecision=tickCount+40+getRandom().nextInt(41);
            } else {
                if(getNavigation().isDone()&&tickCount%20==0)
                    getNavigation().moveTo(idleDestination.x,idleDestination.y,idleDestination.z,0.55);
                if(safeForwardStep(level,to.normalize()))
                    getMoveControl().setWantedPosition(idleDestination.x,getY(),idleDestination.z,0.55);
                return;
            }
        }
        if(tickCount<nextIdleDecision)return;
        nextIdleDecision=tickCount+40+getRandom().nextInt(61);
        float yaw=getYRot()+getRandom().nextFloat()*100-50;
        setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);
        for(int attempt=0;attempt<8;attempt++){
            double angle=getRandom().nextDouble()*Math.PI*2;
            double radius=5+getRandom().nextDouble()*7;
            int x=Mth.floor(getX()+Math.cos(angle)*radius),z=Mth.floor(getZ()+Math.sin(angle)*radius);
            for(int dy=2;dy>=-3;dy--){
                BlockPos feet=new BlockPos(x,Mth.floor(getY())+dy,z);
                if(!level.hasChunkAt(feet)||!insideArena(Vec3.atBottomCenterOf(feet)))continue;
                if(!level.getBlockState(feet.below()).isSolid()||!level.getFluidState(feet).isEmpty())continue;
                Vec3 destination=Vec3.atBottomCenterOf(feet);
                if(!level.noCollision(this,getBoundingBox().move(destination.subtract(position()))))continue;
                if(getNavigation().moveTo(destination.x,destination.y,destination.z,0.55)
                    ||safeForwardStep(level,destination.subtract(position()).multiply(1,0,1).normalize())){
                    idleDestination=destination;idleWalkUntil=tickCount+140;return;
                }
            }
        }
    }
    String idleMovementDebug(){return "tick="+tickCount+", next="+nextIdleDecision+", destination="+idleDestination
        +", path="+getNavigation().getPath()+", motion="+getDeltaMovement()+", floor="+level().getBlockState(blockPosition().below());}

    private void faceTarget(LivingEntity target) {
        double dx=target.getX()-getX(),dz=target.getZ()-getZ();float yaw=(float)(Mth.atan2(dz,dx)*180/Math.PI)-90;
        setYRot(Mth.approachDegrees(getYRot(),yaw,enraged()?9:7));yBodyRot=getYRot();setYHeadRot(getYRot());
    }

    private void chooseCombat(ServerLevel level,LivingEntity target) {
        faceTarget(target);double distance=distanceToSqr(target);
        long now=level.getGameTime();boolean nearWell=nearWell(target.position(),4.0);
        boolean blocked=!hasLineOfSight(target);boolean high=target.getY()>getY()+2.3;
        if(blocked||distance>ROCK_RANGE*ROCK_RANGE){pursueTarget(level,target);return;}
        if(enraged()&&onGround()&&distance<169&&Math.abs(target.getY()-getY())<=3
                &&ready(Skill.SEISMIC_SLAM,now)){prepare(Skill.SEISMIC_SLAM,target);return;}
        if((nearWell||enraged()&&distance<100)&&distance<196&&ready(Skill.BELLOW_BLAST,now)){
            prepare(Skill.BELLOW_BLAST,target);enter(State.INFLATE_HOLD);return;
        }
        if(distance<49&&ready(Skill.DEVOUR,now)){prepare(Skill.DEVOUR,target);return;}
        if(distance<196&&distance>=49&&ready(Skill.MOUNTAIN_CRASH,now)){prepare(Skill.MOUNTAIN_CRASH,target);return;}
        if(distance<=ROCK_RANGE*ROCK_RANGE&&(high||blocked||distance>81)&&ready(Skill.ROCKSLIDE,now)){prepare(Skill.ROCKSLIDE,target);return;}
        if(distance<100&&ready(Skill.BELLOW_BLAST,now)){prepare(Skill.BELLOW_BLAST,target);return;}
        if(distance<15&&now>=nextMelee){meleeSequence++;entityData.set(MELEE_VARIANT,(meleeSequence-1)%3);lockedPoint=target.position();enter(State.MELEE_SWING);return;}
        pursueTarget(level,target);
    }

    /** Repath at a bounded rate; never stop a working path between skill casts. */
    void pursueTarget(ServerLevel level,LivingEntity target) {
        if(!target.isAlive()||!insideArena(target.position())){getNavigation().stop();return;}
        double speed=enraged()?1.25:1.1;
        if(tickCount>=nextPathUpdate){
            chaseStalledTicks=position().subtract(lastChasePosition).horizontalDistanceSqr()<0.04
                ?chaseStalledTicks+10:0;
            lastChasePosition=position();nextPathUpdate=tickCount+10;
            pursuit.move(this,target.position(),speed);
        }
        if(getNavigation().isDone()||getNavigation().isStuck()||chaseStalledTicks>=20){
            clearObstructingBlocks(level,target);
            Vec3 direction=target.position().subtract(position()).multiply(1,0,1).normalize();
            if(direction.horizontalDistanceSqr()>0&&safeForwardStep(level,direction))
                getMoveControl().setWantedPosition(target.getX(),getY(),target.getZ(),speed);
        }
    }

    /** A giant can still stand on the rear lip of a one-block step while its
     * path is exhausted. Drive over that lip only if solid ground is within
     * three blocks ahead; this does not push it into an unbounded cliff. */
    private boolean safeForwardStep(ServerLevel level,Vec3 direction) {
        if(!level.noCollision(this,getBoundingBox().move(direction.scale(0.6))))return false;
        Vec3 edge=position().add(direction.scale(getBbWidth()*0.5+0.8));
        Vec3 sideways=new Vec3(-direction.z,0,direction.x).scale(getBbWidth()*0.3);
        int supported=0;
        for(int side=-1;side<=1;side++){
            BlockPos sample=BlockPos.containing(edge.add(sideways.scale(side)));
            for(int drop=1;drop<=getMaxFallDistance()+1;drop++){
                BlockPos below=sample.below(drop);
                if(!level.hasChunkAt(below))return false;
                if(level.getBlockState(below).isSolid()&&level.getFluidState(below).isEmpty()){supported++;break;}
            }
        }
        return supported>=2;
    }

    private boolean ready(Skill skill,long time){return time>=skillReadyAt[skill.ordinal()-1];}
    private int cooldown(Skill skill){return switch(skill){case DEVOUR->PoKongTimings.DEVOUR_COOLDOWN;case MOUNTAIN_CRASH->PoKongTimings.CRASH_COOLDOWN;case ROCKSLIDE->PoKongTimings.ROCK_COOLDOWN;case BELLOW_BLAST->PoKongTimings.BELLOW_COOLDOWN;case SEISMIC_SLAM->PoKongTimings.SEISMIC_COOLDOWN;default->0;};}
    private void prepare(Skill skill,LivingEntity target) {
        hitVictims.clear();entityData.set(ACTION,skill.ordinal());actionTarget=target;lockedPoint=target.position();
        skillReadyAt[skill.ordinal()-1]=level().getGameTime()+cooldown(skill);
        if(skill==Skill.SEISMIC_SLAM){
            seismicOrigin=position();
            enter(State.SEISMIC_SLAM);
            playSound(PoKongSounds.ROAR,1.35f,.65f);
            return;
        }
        if(skill==Skill.BELLOW_BLAST){enter(State.INFLATE_HOLD);}else enter(State.SKILL_TELEGRAPH);
        playSound(PoKongSounds.CHARGE,.8f,skill==Skill.DEVOUR?1.5f:skill==Skill.BELLOW_BLAST?.85f:1.05f);
    }

    private void tickMelee(ServerLevel level,LivingEntity target,int age) {
        int hit=PoKongTimings.MELEE_HIT;
        if(age==0)hitVictims.clear();
        if(age==hit-2){double yaw=Math.toRadians(getYRot());setDeltaMovement(-Math.sin(yaw)*0.28,getDeltaMovement().y,Math.cos(yaw)*0.28);}
        if(age==hit&&target!=null&&target.isAlive()&&distanceToSqr(target)<25&&hasLineOfSight(target)) {
            double angle=Math.toRadians(getYRot());Vec3 flat=target.position().subtract(position());
            if(new Vec3(-Math.sin(angle),0,Math.cos(angle)).dot(new Vec3(flat.x,0,flat.z).normalize())>0.05)
                hitOnce(level,target,MELEE_DAMAGE,false);
            playSound(meleeVariant()==1?PoKongSounds.BOUNCE:PoKongSounds.ATTACK,1.05f,meleeVariant()==2?1.12f:1);
        }
        if(age>=PoKongTimings.MELEE){nextMelee=tickCount+(enraged()?6:11);enter(target==null?State.IDLE:State.CHASE);}
    }

    private void tickTelegraph(ServerLevel level,LivingEntity target,int age) {
        int wind=switch(skill()){case DEVOUR->PoKongTimings.DEVOUR_WINDUP;case MOUNTAIN_CRASH->PoKongTimings.CRASH_WINDUP;case ROCKSLIDE->PoKongTimings.ROCK_WINDUP;default->PoKongTimings.BELLOW_WINDUP;};
        if(age%3==0){var dust=new BlockParticleOption(ParticleTypes.BLOCK,Blocks.TUFF.defaultBlockState());
            level.sendParticles(dust,getX(),getY()+0.08,getZ(),18,1.1,0.04,1.1,0.04);}
        if(age>=wind){if(skill()==Skill.MOUNTAIN_CRASH)enter(State.CRASH_LAND);else enter(State.SKILL_EXECUTE);}
    }

    private void tickExecute(ServerLevel level,LivingEntity target,int age) {
        int hit=switch(skill()){case DEVOUR->PoKongTimings.DEVOUR_HIT-PoKongTimings.DEVOUR_WINDUP;case ROCKSLIDE->PoKongTimings.ROCK_HIT-PoKongTimings.ROCK_WINDUP;default->0;};
        if(skill()==Skill.DEVOUR&&age==hit)executeDevour(level,target);
        if(skill()==Skill.ROCKSLIDE&&age==PoKongTimings.ROCK_HIT-PoKongTimings.ROCK_WINDUP)throwBoulder(level,target);
        int length=skill()==Skill.DEVOUR?PoKongTimings.DEVOUR_LENGTH-PoKongTimings.DEVOUR_WINDUP:PoKongTimings.ROCK_LENGTH-PoKongTimings.ROCK_WINDUP;
        if(age>=length)enter(target==null?State.IDLE:State.CHASE);
    }

    private void executeDevour(ServerLevel level,LivingEntity target) {
        if(target!=null&&target.isAlive()&&distanceToSqr(target)<25){hitOnce(level,target,SKILL_DAMAGE,false);}
        devourImpact(level, lockedPoint);
    }

    private boolean tryFeeding(ServerLevel level) {
        long now = level.getGameTime();
        if (!onGround() || now < nextFeedingScan) return false;
        nextFeedingScan = now + 10;
        Mob nearest = null;
        double bestDistance = FEED_RANGE * FEED_RANGE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(FEED_RANGE), this::canSwallow)) {
            double distance = distanceToSqr(mob);
            if (distance < bestDistance) {
                nearest = mob;
                bestDistance = distance;
            }
        }
        if (nearest == null) return false;
        feedingTarget = nearest;
        lockedPoint = nearest.position();
        faceTarget(nearest);
        entityData.set(ACTION, Skill.DEVOUR.ordinal());
        nextFeedingScan = now + PoKongTimings.DEVOUR_COOLDOWN;
        enter(State.SIT_DOWN);
        return true;
    }

    private boolean canSwallow(Mob mob) {
        return mob != null && mob != this && mob.isAlive() && mob.level() == level() && !BossRules.isBoss(mob)
                && distanceToSqr(mob) <= FEED_RANGE * FEED_RANGE && hasLineOfSight(mob);
    }

    private void swallowMob(ServerLevel level) {
        if (canSwallow(feedingTarget)) {
            lockedPoint = feedingTarget.position();
            feedingTarget.kill(level);
            if (!feedingTarget.isAlive()) heal(FEED_HEALING);
        }
        devourImpact(level, lockedPoint);
    }

    private void devourImpact(ServerLevel level, Vec3 bitePoint) {
        BlockPos under=BlockPos.containing(bitePoint).below();
        if(canEditArena(under)&&isEdible(level.getBlockState(under)))changeBlock(level,under,Blocks.AIR.defaultBlockState());
        raiseDevourPillar(level, under);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.DIRT.defaultBlockState()),getX(),getY()+0.1,getZ(),35,1.1,0.15,1.1,0.1);
        level.playSound(null,blockPosition(),PoKongSounds.ATTACK,SoundSource.HOSTILE,.9f,.9f);
    }

    private boolean isEdible(BlockState state){return state.is(Blocks.DIRT)||state.is(Blocks.GRASS_BLOCK)||state.is(Blocks.COARSE_DIRT)
        ||state.is(Blocks.SAND)||state.is(Blocks.GRAVEL)||state.is(Blocks.STONE)||state.is(Blocks.ANDESITE)||state.is(Blocks.TUFF);}

    private void raiseDevourPillar(ServerLevel level, BlockPos biteGround) {
        for (int radius = 2; radius <= 4; radius++) {
            for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos column = biteGround.relative(direction, radius);
                if (!level.hasChunkAt(column)) continue;
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos base = column.offset(0, dy, 0);
                    if (!level.getBlockState(base).isFaceSturdy(level, base, net.minecraft.core.Direction.UP)
                            || !level.getBlockState(base.above()).isAir()) continue;
                    var space = new AABB(base.above()).expandTowards(0, 5, 0);
                    if (space.intersects(getBoundingBox())
                            || !level.getEntitiesOfClass(LivingEntity.class, space).isEmpty()) continue;
                    int height = activateObsidianPillar(level, base);
                    if (height > 0) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OBSIDIAN.defaultBlockState()),
                                base.getX()+.5, base.getY()+height+.5, base.getZ()+.5, 35, .35, .8, .35, .12);
                        return;
                    }
                }
            }
        }
        for (GlobalPos well : wells) {
            if (!well.dimension().equals(level.dimension()) || !level.hasChunkAt(well.pos())) continue;
            if (activateObsidianPillar(level, well.pos()) > 0) return;
        }
    }

    private void tickCrash(ServerLevel level,LivingEntity target,int age) {
        if(age==PoKongTimings.CRASH_HIT-PoKongTimings.CRASH_WINDUP)executeMountainCrash(level);
        if(age>=PoKongTimings.CRASH_LENGTH-PoKongTimings.CRASH_WINDUP)enter(target==null?State.IDLE:State.CHASE);
    }

    private void executeMountainCrash(ServerLevel level) {
        var victims=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(5.2,2.2,5.2),e->e!=this&&eligible(e)&&insideArena(e.position()));
        hitAreaOnce(level,victims,MOUNTAIN_CRASH_DAMAGE);
        for(var victim:victims)victim.push((victim.getX()-getX())*0.28,0.72,(victim.getZ()-getZ())*0.28);
        BlockPos step=stepToCollapse(level);
        if(step!=null&&canEditArena(step))changeBlock(level,step,Blocks.AIR.defaultBlockState());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.TUFF.defaultBlockState()),getX(),getY()+0.2,getZ(),90,3.3,0.25,3.3,0.17);
        level.playSound(null,blockPosition(),PoKongSounds.CRASH,SoundSource.HOSTILE,1.25f,1);
        if(!victims.isEmpty())playSound(PoKongSounds.BOUNCE,.8f,.92f);
    }

    private void tickSeismicSlam(ServerLevel level, LivingEntity target, int age) {
        int waveTick=age-PoKongTimings.SEISMIC_HIT;
        if(waveTick<0){
            // Growing cracks and a marked outer edge give players time to jump or retreat.
            if(age%6==0){
                for(int ray=0;ray<8;ray++){
                    double angle=ray*Math.PI/4;
                    for(int step=1;step<=5;step++){
                        double r=step*(1+0.07*age);
                        double branch=angle+((step&1)==0?.06:-.06);
                        seismicParticles(level,branch,r);
                    }
                }
                for(int i=0;i<32;i++)seismicParticles(level,i*Math.PI/16,SEISMIC_RADIUS);
            }
        }else if(waveTick*SEISMIC_STEP<SEISMIC_RADIUS){
            double inner=waveTick*SEISMIC_STEP;
            double outer=Math.min(SEISMIC_RADIUS,inner+SEISMIC_STEP);
            if(waveTick==0){
                playSound(PoKongSounds.CRASH,2.3f,.5f);
                double facing=Math.toRadians(getYRot())+Math.PI/2;
                for(int side:new int[]{-1,1}){
                    double angle=facing+side*.48;
                    for(double radius=3.5;radius<=5;radius+=.5)seismicParticles(level,angle,radius);
                }
            }else if(waveTick==7||waveTick==14){
                playSound(PoKongSounds.CRASH,1.25f,.76f+waveTick*.009f);
            }
            breakSeismicRing(level,inner,outer);
            if(waveTick%2==0||outer==SEISMIC_RADIUS)throwSeismicRim(level,outer);
            var targets=level.getEntitiesOfClass(LivingEntity.class,
                    AABB.ofSize(seismicOrigin,outer*2,6,outer*2),
                    e->eligible(e)&&insideArena(e.position())&&e.onGround()&&!hitAlready(e.getUUID()));
            for(var victim:targets){
                Vec3 away=victim.position().subtract(seismicOrigin).multiply(1,0,1);
                double distance=away.horizontalDistanceSqr();
                if(distance>=inner*inner&&distance<=outer*outer&&hitOnce(level,victim,SEISMIC_SLAM_DAMAGE,false)){
                    Vec3 push=away.normalize().scale(1.15);
                    victim.push(push.x,.86,push.z);
                }
            }
        }
        if(age>=PoKongTimings.SEISMIC_LENGTH)enter(target==null?State.IDLE:State.CHASE);
    }

    private void breakSeismicRing(ServerLevel level,double inner,double outer) {
        int minX=BlockPos.containing(seismicOrigin.x-SEISMIC_RADIUS-.5,0,seismicOrigin.z).getX();
        int maxX=BlockPos.containing(seismicOrigin.x+SEISMIC_RADIUS+.5,0,seismicOrigin.z).getX();
        int minZ=BlockPos.containing(seismicOrigin.x,0,seismicOrigin.z-SEISMIC_RADIUS-.5).getZ();
        int maxZ=BlockPos.containing(seismicOrigin.x,0,seismicOrigin.z+SEISMIC_RADIUS+.5).getZ();
        double innerSquared=inner*inner,outerSquared=outer*outer+.01;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++) {
            double dx=x+.5-seismicOrigin.x,dz=z+.5-seismicOrigin.z;
            double distance=dx*dx+dz*dz;
            if(distance<=innerSquared||distance>outerSquared)continue;
            BlockPos column=new BlockPos(x,BlockPos.containing(seismicOrigin).getY(),z);
            if(!level.hasChunkAt(column))continue;
            BlockPos floor=level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column).below();
            for(int depth=0;depth<2;depth++) {
                BlockPos at=floor.below(depth);
                if(!canBreakSeismicBlock(level,at))continue;
                BlockState before=level.getBlockState(at);
                BlockState air=Blocks.AIR.defaultBlockState();
                if(canEditArena(at))recordBlockChange(level,at,air);
                else level.setBlock(at,air,3);
                level.levelEvent(2001,at,Block.getId(before));
            }
        }
    }

    private boolean canBreakSeismicBlock(ServerLevel level,BlockPos pos) {
        BlockPos origin=centerPos();
        int dx=pos.getX()-BlockPos.containing(seismicOrigin).getX();
        int dz=pos.getZ()-BlockPos.containing(seismicOrigin).getZ();
        if(dx*dx+dz*dz>SEISMIC_RADIUS*SEISMIC_RADIUS
                ||Math.max(Math.abs(pos.getX()-origin.getX()),Math.abs(pos.getZ()-origin.getZ()))>SEISMIC_RADIUS
                ||pos.getY()<origin.getY()-1||pos.getY()>origin.getY()+12
                ||pos.getX()==origin.getX()&&pos.getZ()==origin.getZ()
                ||pos.getZ()==origin.getZ()&&(pos.getX()-origin.getX()==16||pos.getX()-origin.getX()==17)
                ||!level.hasChunkAt(pos)||level.getBlockEntity(pos)!=null
                ||!level.getFluidState(pos).isEmpty())return false;
        BlockState state=level.getBlockState(pos);
        return !state.isAir()&&!state.is(PoKongContent.GEN_STONE)
                &&!state.getCollisionShape(level,pos).isEmpty()
                &&state.getDestroySpeed(level,pos)>=0;
    }

    private void throwSeismicRim(ServerLevel level,double radius) {
        int points=Math.min(96,Math.max(24,(int)(radius*8)));
        for(int i=0;i<points;i++)seismicParticles(level,i*2*Math.PI/points,radius);
    }

    private void seismicParticles(ServerLevel level,double angle,double radius) {
        double x=seismicOrigin.x+Math.cos(angle)*radius,z=seismicOrigin.z+Math.sin(angle)*radius;
        BlockPos at=BlockPos.containing(x,seismicOrigin.y+2,z);
        if(!level.hasChunkAt(at))return;
        // Find the local floor, including in underground arenas.
        for(int i=0;i<6;i++,at=at.below()){
            BlockState ground=level.getBlockState(at);
            var shape=ground.getCollisionShape(level,at);
            if(shape.isEmpty()||!level.getBlockState(at.above()).getCollisionShape(level,at.above()).isEmpty())continue;
            double y=at.getY()+shape.max(net.minecraft.core.Direction.Axis.Y)+.08;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,ground),x,y+.12,z,
                    5,.18,.12,.18,.09);
            return;
        }
    }

    private BlockPos stepToCollapse(ServerLevel level) {
        BlockPos origin=centerPos();
        for(int r=1;r<=6;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(Math.max(Math.abs(x),Math.abs(z))==r){
            BlockPos pos=origin.offset(x,1,z);BlockState state=level.getBlockState(pos);
            if(state.is(Blocks.STONE_BRICKS)||state.is(Blocks.TUFF_BRICKS)||state.is(Blocks.ANDESITE)||state.is(Blocks.STONE))return pos;
        }
        return null;
    }

    private void throwBoulder(ServerLevel level,LivingEntity target) {
        if(target==null||!target.isAlive()||distanceToSqr(target)>ROCK_RANGE*ROCK_RANGE)return;
        var aim=lockedPoint.add(0,target.getBbHeight()*0.45,0).subtract(position().add(0,5.4,0));
        boulderPosition=position().add(0,5.4,0);boulderVelocity=aim.normalize().scale(0.68).add(0,0.12,0);
        boulderTicks=Math.min(40,Math.max(8,(int)(aim.length()/0.7)));
        boulderState=switch(getRandom().nextInt(3)){case 0->Blocks.ANDESITE.defaultBlockState();case 1->Blocks.TUFF.defaultBlockState();default->Blocks.STONE.defaultBlockState();};
        String tag="al_pokong_rock_"+getUUID().toString().replace("-","");
        String pos=String.format(java.util.Locale.ROOT,"%.3f %.3f %.3f",boulderPosition.x,boulderPosition.y,boulderPosition.z);
        var commands=level.getServer().getCommands();var source=level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
        commands.performPrefixedCommand(source,"kill @e[type=minecraft:block_display,tag="+tag+"]");
        commands.performPrefixedCommand(source,"summon minecraft:block_display "+pos+
            " {Tags:[\""+tag+"\"],block_state:{Name:\""+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(boulderState.getBlock())+"\"},brightness:{block:15,sky:15},view_range:1.0f,transformation:{scale:[1.0f,1.0f,1.0f],left_rotation:[0.0f,0.0f,0.0f,1.0f],right_rotation:[0.0f,0.0f,0.0f,1.0f],translation:[-0.5f,0.0f,-0.5f]}}");
        playSound(PoKongSounds.ROCK_THROW,1.0f,1);
    }

    private void updateBoulder(ServerLevel level) {
        if(boulderTicks<=0)return;boulderTicks--;boulderVelocity=boulderVelocity.add(0,-0.045,0);Vec3 from=boulderPosition;boulderPosition=boulderPosition.add(boulderVelocity);
        String tag="al_pokong_rock_"+getUUID().toString().replace("-","");
        String pos=String.format(java.util.Locale.ROOT,"%.3f %.3f %.3f",boulderPosition.x,boulderPosition.y,boulderPosition.z);
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
            "execute as @e[type=minecraft:block_display,tag="+tag+"] run tp @s "+pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,boulderState),boulderPosition.x,boulderPosition.y,boulderPosition.z,8,0.15,0.15,0.15,0.02);
        var victims=level.getEntitiesOfClass(LivingEntity.class,new AABB(from,boulderPosition).inflate(1.15),e->e!=this&&eligible(e)&&insideArena(e.position()));
        if(!victims.isEmpty()){
            hitOnce(level,victims.getFirst(),ROCKSLIDE_DAMAGE,false);rockImpact(level);return;
        }
        BlockPos impact=BlockPos.containing(boulderPosition.x,boulderPosition.y,boulderPosition.z);
        if(!level.getBlockState(impact).getCollisionShape(level,impact).isEmpty()||boulderTicks==0){rockImpact(level);}
    }

    private void rockImpact(ServerLevel level) {
        boulderTicks=0;String tag="al_pokong_rock_"+getUUID().toString().replace("-","");
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
            "kill @e[type=minecraft:block_display,tag="+tag+"]");
        BlockPos landing=BlockPos.containing(boulderPosition.x,boulderPosition.y,boulderPosition.z).below();
        if(canEditArena(landing)&&level.getBlockState(landing).isAir())changeBlock(level,landing,boulderState);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,boulderState),boulderPosition.x,boulderPosition.y,boulderPosition.z,40,0.8,0.55,0.8,0.12);
        level.playSound(null,boulderPosition.x,boulderPosition.y,boulderPosition.z,PoKongSounds.CRASH,SoundSource.HOSTILE,1.0f,1.15f);
    }

    private void tickBellow(ServerLevel level,LivingEntity target,int age) {
        if(age%4==0)level.sendParticles(ParticleTypes.CLOUD,getX(),getY()+4.5,getZ(),12,1.5,0.7,1.5,0.015);
        if(age==PoKongTimings.BELLOW_HIT)executeBellow(level);
        if(age>=PoKongTimings.BELLOW_LENGTH)enter(target==null?State.IDLE:State.CHASE);
    }

    private void executeBellow(ServerLevel level) {
        boolean bounced=false;
        List<GlobalPos> active=new ArrayList<>(wells);
        if(enraged()) {
            BlockPos origin=centerPos();
            for(BlockPos pos:List.of(origin.offset(14,0,0),origin.offset(-14,0,0),origin.offset(0,0,14),origin.offset(0,0,-14)))
                active.add(GlobalPos.of(level.dimension(),pos));
        }
        hitVictims.clear();
        // The roar is a true close-range shockwave too; wells amplify it but are no longer
        // the only way this signature attack can threaten a player.
        var nearby=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(8.0,3.0,8.0),
            e->e!=this&&eligible(e)&&insideArena(e.position()));
        for(var victim:nearby)if(!hitAlready(victim.getUUID())){
            hitOnce(level,victim,SKILL_DAMAGE,false);
            Vec3 push=victim.position().subtract(position()).multiply(1,0,1).normalize().scale(0.95);
            victim.push(push.x,0.68,push.z);
            bounced=true;
        }
        for(GlobalPos well:active) {
            if(!well.dimension().equals(level.dimension()))continue;
            BlockPos pos=well.pos();if(!insideArena(pos.getX()+0.5, pos.getZ()+0.5))continue;
            int pillarHeight=activateObsidianPillar(level,pos);
            var victims=level.getEntitiesOfClass(LivingEntity.class,new AABB(pos.getX()-1,pos.getY(),pos.getZ()-1,pos.getX()+2,pos.getY()+7,pos.getZ()+2),
                e->e!=this&&eligible(e)&&insideArena(e.position()));
            for(var victim:victims){
                // The shockwave and all pillars share the same per-cast hit set.
                if(!hitAlready(victim.getUUID()))hitOnce(level,victim,SKILL_DAMAGE,false);
                if(pillarHeight>0&&victim.getBoundingBox().intersects(new AABB(
                    pos.getX(),pos.getY()+1,pos.getZ(),pos.getX()+1,pos.getY()+pillarHeight+1,pos.getZ()+1)))
                    victim.setPos(victim.getX(),pos.getY()+pillarHeight+1.01,victim.getZ());
                victim.stopUsingItem();victim.push((victim.getX()-getX())*0.08,0.82,(victim.getZ()-getZ())*0.08);
                bounced=true;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.OBSIDIAN.defaultBlockState()),
                pos.getX()+0.5,pos.getY()+3.2,pos.getZ()+0.5,35,0.35,2.0,0.35,0.12);
        }
        level.playSound(null,blockPosition(),PoKongSounds.ROAR,SoundSource.HOSTILE,1.15f,1);
        if(bounced)playSound(PoKongSounds.BOUNCE,.9f,1);
    }

    int activateObsidianPillar(ServerLevel level,BlockPos base) {
        int height=0;
        for(int y=1;y<=6;y++){
            BlockPos pos=base.above(y);BlockState state=level.getBlockState(pos);
            if(!canEditArena(pos)||level.getBlockEntity(pos)!=null
                ||!(state.isAir()||state.canBeReplaced()||state.is(Blocks.BUBBLE_COLUMN)||state.is(Blocks.OBSIDIAN)))break;
            changeBlock(level,pos,Blocks.OBSIDIAN.defaultBlockState());height=y;
        }
        return height;
    }

    private boolean nearWell(Vec3 pos,double radius) {
        double max=radius*radius;for(GlobalPos well:wells)if(well.dimension().equals(level().dimension())&&pos.distanceToSqr(Vec3.atCenterOf(well.pos()))<=max)return true;
        return false;
    }

    private boolean insideArena(Vec3 pos) {return position().distanceToSqr(pos)<=CHASE_RADIUS*CHASE_RADIUS;}
    private boolean insideArena(double x,double z) {
        double dx=x-getX(),dz=z-getZ();
        return dx*dx+dz*dz<=CHASE_RADIUS*CHASE_RADIUS;
    }
    private BlockPos centerPos(){return center==null?BlockPos.containing(getX(),getY(),getZ()):center.pos();}
    private boolean canEditArena(BlockPos pos) {
        BlockPos origin=centerPos();int dx=pos.getX()-origin.getX(),dz=pos.getZ()-origin.getZ();
        if(Math.max(Math.abs(dx),Math.abs(dz))>DESTROY_RADIUS||dx==0&&dz==0)return false;
        if(dx==16&&dz==0||dx==17&&dz==0)return false;
        return center==null||pos.getY()>=center.pos().getY()-1&&pos.getY()<=center.pos().getY()+12;
    }
    private void changeBlock(ServerLevel level,BlockPos pos,BlockState placed) {
        if(!canEditArena(pos))return;
        recordBlockChange(level,pos,placed);
    }
    private void recordBlockChange(ServerLevel level,BlockPos pos,BlockState placed) {
        BlockState before=level.getBlockState(pos);
        if(before.equals(placed))return;
        level.setBlock(pos,placed,3);PoKongSummoning.journal(this,level,pos,before,placed);
    }
    /** Clear a short forward corridor so the oversized boss can push through walls. */
    void clearObstructingBlocks(ServerLevel level,LivingEntity target) {
        if(!level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))return;
        Vec3 direction;
        if(target!=null)direction=target.position().subtract(position()).multiply(1,0,1).normalize();
        else {
            double yaw=Math.toRadians(getYRot());
            direction=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
        }
        int removed=0;
        for(double distance=0.0;distance<=2.5&&removed<16;distance+=0.5) {
            AABB scan=getBoundingBox().move(direction.scale(distance));
            BlockPos min=BlockPos.containing(scan.minX,scan.minY,scan.minZ);
            BlockPos max=BlockPos.containing(scan.maxX-1.0E-4,scan.maxY-1.0E-4,scan.maxZ-1.0E-4);
            for(BlockPos pos:BlockPos.betweenClosed(min,max)) {
                BlockPos immutable=pos.immutable();
                BlockState state=level.getBlockState(immutable);
                if(state.isAir()||state.getCollisionShape(level,immutable).isEmpty()
                        ||!state.getCollisionShape(level,immutable).bounds().move(immutable).intersects(scan)
                        ||!canClearPursuitBlock(immutable)||level.getBlockEntity(immutable)!=null
                        ||state.is(PoKongContent.GEN_STONE)||!level.getFluidState(immutable).isEmpty()
                        ||state.getDestroySpeed(level,immutable)<0)continue;
                recordBlockChange(level,immutable,Blocks.AIR.defaultBlockState());
                level.levelEvent(2001,immutable,Block.getId(state));
                removed++;
                if(removed>=16)break;
            }
        }
    }
    private boolean canClearPursuitBlock(BlockPos pos) {
        BlockPos origin=centerPos();int dx=pos.getX()-origin.getX(),dz=pos.getZ()-origin.getZ();
        return Math.max(Math.abs(dx),Math.abs(dz))<=CHASE_RADIUS&&Math.abs(pos.getY()-origin.getY())<=CHASE_RADIUS
            &&!(dx==0&&dz==0)&&!(dx==16&&dz==0)&&!(dx==17&&dz==0);
    }
    private boolean hitOnce(ServerLevel level,LivingEntity target,float damage,boolean knockback) {
        if(!target.isAlive()||target==this||hitAlready(target.getUUID()))return false;
        rememberHit(target.getUUID());boolean hurt=target.hurtServer(level,damageSources().mobAttack(this),damage);
        if(hurt&&knockback){Vec3 away=target.position().subtract(position()).normalize().scale(0.7);target.push(away.x,0.38,away.z);}
        return hurt;
    }
    private void hitAreaOnce(ServerLevel level,List<LivingEntity> targets,float damage) {
        clearHitSet();for(var target:targets)hitOnce(level,target,damage,false);
    }
    private void clearHitSet(){hitVictims.clear();}
    private boolean hitAlready(UUID uuid){return hitVictims.contains(uuid);}
    private void rememberHit(UUID uuid){hitVictims.add(uuid);}

    private void tickDeath(ServerLevel level) {
        deathAge++;
        if(deathAge%4==0)level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.TUFF.defaultBlockState()),getX(),getY()+4.2-deathAge*0.075,getZ(),32,2.4,1.5,2.4,0.1);
        if(deathAge==PoKongTimings.DEATH_DROP){
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,Blocks.STONE.defaultBlockState()),getX(),getY()+0.2,getZ(),120,2.1,0.4,2.1,0.18);
            playSound(PoKongSounds.CRASH,1.25f,.9f);
            int count=3+getRandom().nextInt(4);spawnAtLocation(level,new ItemStack(PoKongContent.MOUNTAIN_SHARD,count));
            spawnAtLocation(level,new ItemStack(PoKongContent.PO_KONG_CORE));
            int genShards=2+getRandom().nextInt(3);
            spawnAtLocation(level,new ItemStack(PoKongContent.GEN_STONE_SHARD,genShards));
            deathDropped=true;
        }
        if(deathAge>=PoKongTimings.DEATH){
            clearBoulder(level);PoKongSummoning.restoreTerrain(this,level);PoKongSummoning.beginCooldown(this);
            level.broadcastEntityEvent(this,(byte)60);remove(RemovalReason.KILLED);
        }
    }

    private void clearBoulder(ServerLevel level) {
        String tag="al_pokong_rock_"+getUUID().toString().replace("-","");
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),"kill @e[type=minecraft:block_display,tag="+tag+"]");
    }

    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean hitByPlayer) { }
    @Override public void die(DamageSource source) {if(state()==State.DEATH)return;super.die(source);enter(State.DEATH);deathAge=0;getNavigation().stop();}
    @Override protected void tickDeath(){if(level() instanceof ServerLevel server)tickDeath(server);}
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);out.putBoolean("PoKongFirstTick",firstServerTick);out.putBoolean("PoKongDeathDropped",deathDropped);
        out.putInt("PoKongDeathAge",deathAge);out.putInt("PoKongNextMelee",nextMelee);
        if(summonId!=null)out.putString("PoKongSummon",summonId.toString());
        if(center!=null){out.putString("PoKongDimension",center.dimension().identifier().toString());out.putLong("PoKongCenter",center.pos().asLong());}
        out.store("PoKongWells",GlobalPos.CODEC.listOf(),wells);
        out.putInt("PoKongState",state().ordinal());out.putLong("PoKongStateAge",entityData.get(STATE_AGE));
        out.putInt("PoKongAction",skill().ordinal());out.putBoolean("PoKongEnraged",enraged());
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BossPursuit.RANGE);firstServerTick=in.getBooleanOr("PoKongFirstTick",false);deathDropped=in.getBooleanOr("PoKongDeathDropped",false);
        // Migrate the old 1024-health boss without healing an injured boss to full.
        var maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null && maxHealth.getBaseValue() == 1024.0) {
            float remaining = getHealth() / getMaxHealth();
            maxHealth.setBaseValue(MAX_HEALTH);
            setHealth(remaining * getMaxHealth());
        }
        deathAge=in.getIntOr("PoKongDeathAge",0);nextMelee=in.getIntOr("PoKongNextMelee",0);
        try{String raw=in.getStringOr("PoKongSummon","");if(!raw.isEmpty())summonId=UUID.fromString(raw);}catch(IllegalArgumentException ignored){}
        try{String dimension=in.getStringOr("PoKongDimension","");if(!dimension.isEmpty())center=GlobalPos.of(
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(dimension)),
            BlockPos.of(in.getLongOr("PoKongCenter",0)));}catch(IllegalArgumentException ignored){}
        wells=in.read("PoKongWells",GlobalPos.CODEC.listOf()).orElse(List.of());
        enter(isDeadOrDying()?State.DEATH:State.IDLE);
    }
    @Override protected void playStepSound(BlockPos pos,BlockState state){}
    @Override public int getAmbientSoundInterval(){return 240;}
    @Override protected SoundEvent getAmbientSound(){return state()==State.IDLE&&getTarget()==null?PoKongSounds.AMBIENT:null;}
    @Override protected SoundEvent getHurtSound(DamageSource source){return PoKongSounds.HURT;}
    @Override protected SoundEvent getDeathSound(){return PoKongSounds.DEATH;}
}
