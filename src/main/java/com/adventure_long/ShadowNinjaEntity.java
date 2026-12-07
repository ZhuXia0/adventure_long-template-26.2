package com.adventure_long;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class ShadowNinjaEntity extends Zombie {
    private static final EntityDataAccessor<Long> VANISH=SynchedEntityData.defineId(ShadowNinjaEntity.class,EntityDataSerializers.LONG);
    private int hits,meleeReady,throwReady;
    private Vec3 destination;
    private java.util.UUID guardOwner;
    private int guardSlot;
    private int nextGuardRecall;
    private LivingEntity guardCombatTarget;
    private boolean returningHome;
    public java.util.UUID guardOwner(){return guardOwner;}
    public int guardSlot(){return guardSlot;}
    public void setGuard(java.util.UUID owner,int slot){guardOwner=owner;guardSlot=slot;setPersistenceRequired();setCanPickUpLoot(false);xpReward=0;}
    public void emerge(ServerLevel level){entityData.set(VANISH,level.getGameTime()-8);destination=null;portal(level,position());}
    @Override public boolean removeWhenFarAway(double distance){return guardOwner==null&&super.removeWhenFarAway(distance);}
    @Override public boolean canAttack(LivingEntity target){
        if(guardOwner!=null&&(guardOwner.equals(target.getUUID())||target instanceof ShadowNinjaEntity other&&guardOwner.equals(other.guardOwner)))return false;
        return super.canAttack(target);
    }
    @Override protected void dropAllDeathLoot(ServerLevel level,DamageSource source){if(guardOwner==null)super.dropAllDeathLoot(level,source);}
    public ShadowNinjaEntity(EntityType<? extends Zombie> type,Level level){super(type,level);xpReward=5;}
    public static AttributeSupplier.Builder attributes(){return Zombie.createAttributes().add(Attributes.MAX_HEALTH,30)
        .add(Attributes.ATTACK_DAMAGE,3).add(Attributes.MOVEMENT_SPEED,.23).add(Attributes.FOLLOW_RANGE,35)
        .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE,0);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(VANISH,-1L);}
    public int teleportAge(){long time=entityData.get(VANISH);return time<0?-1:(int)(level().getGameTime()-time);}
    @Override protected boolean isSunSensitive(){return false;}
    @Override protected boolean convertsInWater(){return false;}
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return null;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return ShadowNinjaSounds.HURT;}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return ShadowNinjaSounds.DEATH;}
    @Override protected void playStepSound(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){}
    @Override public void die(DamageSource source){
        if(deathTime==0&&level() instanceof ServerLevel level){entityData.set(VANISH,level.getGameTime());AbilityEffects.send(level,AbilityEffects.SHADOW_PORTAL,position(),position(),1);}
        super.die(source);
    }
    @Override public void setBaby(boolean baby){super.setBaby(false);}
    @Override protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random,net.minecraft.world.DifficultyInstance difficulty){}
    @Override protected void handleAttributes(float difficulty,EntitySpawnReason reason){}
    @Override protected void randomizeReinforcementsChance(){}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new Goal(){
            {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
            @Override public boolean canUse(){return getTarget()!=null&&getTarget().isAlive()&&canAttack(getTarget())&&teleportAge()<0;}
            @Override public boolean requiresUpdateEveryTick(){return true;}
            @Override public void stop(){getNavigation().stop();setAggressive(false);}
            @Override public void tick(){
                var target=getTarget();if(target==null)return;
                getLookControl().setLookAt(target,30,30);double distance=distanceToSqr(target);boolean visible=hasLineOfSight(target);
                setAggressive(distance<9);
                if(distance>16*16||!visible||distance<9)getNavigation().moveTo(target,1);else getNavigation().stop();
                if(!(level() instanceof ServerLevel level)||!visible)return;
                if(distance<6.25&&tickCount>=meleeReady){meleeReady=tickCount+20;swing(net.minecraft.world.InteractionHand.MAIN_HAND);doHurtTarget(level,target);}
                else if(distance>=9&&distance<=16*16&&tickCount>=throwReady){throwReady=tickCount+40;throwShuriken(level,target);}
            }
        });
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,1));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this){@Override public boolean canUse(){return guardOwner==null&&super.canUse();}});
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true){@Override public boolean canUse(){return guardOwner==null&&super.canUse();}});
    }
    void throwShuriken(ServerLevel level,LivingEntity target){
        var star=ShadowNinjaContent.SHURIKEN_ENTITY.create(level,EntitySpawnReason.TRIGGERED);if(star==null)return;
        star.setOwner(this);star.setPos(getX(),getEyeY()-.2,getZ());
        Vec3 delta=target.position().add(0,target.getBbHeight()*.55,0).subtract(star.position());
        star.shoot(delta.x,delta.y+delta.horizontalDistance()*.04,delta.z,1.6f,5);
        level.addFreshEntity(star);swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){
        boolean hit=super.hurtServer(level,source,amount);
        if(hit&&amount>0&&isAlive()&&source.getEntity() instanceof LivingEntity&&teleportAge()<0){
            hits++;if(hits>=3&&beginTeleport(level))hits=0;
        }
        return hit;
    }
    boolean beginTeleport(ServerLevel level){
        for(int i=0;i<32;i++){
            double angle=random.nextDouble()*Math.PI*2,radius=5+random.nextDouble()*7;
            int x=(int)Math.floor(getX()+Math.cos(angle)*radius),z=(int)Math.floor(getZ()+Math.sin(angle)*radius);
            for(int dy=3;dy>=-4;dy--){
                var feet=new BlockPos(x,blockPosition().getY()+dy,z);
                if(!level.hasChunkAt(feet)||!level.getBlockState(feet.below()).isSolid()||!level.getFluidState(feet).isEmpty())continue;
                Vec3 p=Vec3.atBottomCenterOf(feet);
                if(level.noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z))){
                    destination=p;entityData.set(VANISH,level.getGameTime());getNavigation().stop();setDeltaMovement(Vec3.ZERO);
                    portal(level,position());return true;
                }
            }
        }
        return false;
    }
    private void portal(ServerLevel level,Vec3 pos){
        AbilityEffects.send(level,AbilityEffects.SHADOW_PORTAL,pos,pos,1);
        level.playSound(null,pos.x,pos.y,pos.z,ShadowNinjaSounds.DISSOLVE,getSoundSource(),.65f,1);
    }
    /** Select a supported, collision-free arrival beside the subject; never teleport into walls. */
    boolean teleportNear(ServerLevel level,Vec3 subject){
        for(int ring=1;ring<=3;ring++)for(int i=0;i<8;i++){
            double angle=(i+guardSlot*2)*Math.PI/4;
            var base=BlockPos.containing(subject.add(Math.cos(angle)*ring,0,Math.sin(angle)*ring));
            for(int dy=2;dy>=-3;dy--){
                var feet=base.offset(0,dy,0);if(!level.hasChunkAt(feet)||!level.getBlockState(feet.below()).isSolid()||!level.getFluidState(feet).isEmpty())continue;
                var p=Vec3.atBottomCenterOf(feet);
                if(!level.noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z)))continue;
                destination=p;entityData.set(VANISH,level.getGameTime());getNavigation().stop();setDeltaMovement(Vec3.ZERO);portal(level,position());return true;
            }
        }
        return false;
    }
    private boolean returnToOwner(ServerLevel level,net.minecraft.server.level.ServerPlayer owner){
        if(teleportAge()>=0)return false;
        Vec3 f=owner.getLookAngle().multiply(1,0,1).normalize();if(f.lengthSqr()<.1)f=new Vec3(0,0,1);
        Vec3 side=new Vec3(f.z,0,-f.x);
        Vec3 spot=owner.position().add((guardSlot==0?f:guardSlot==1?side:side.scale(-1)).scale(2));
        return teleportNear(level,spot);
    }
    @Override protected void customServerAiStep(ServerLevel level){
        if(guardOwner!=null){
            var owner=DemonTattoo.owner(level,guardOwner);
            if(owner==null||!owner.isAlive()||owner.level()!=level||!DemonTattoo.wearing(owner)){discard();return;}
            var target=getTarget();
            if(guardCombatTarget!=null&&(!guardCombatTarget.isAlive()||!canAttack(guardCombatTarget)||guardCombatTarget.distanceToSqr(owner)>40*40)){
                guardCombatTarget=null;setTarget(null);returningHome=true;
            }
            if(target!=null&&(!target.isAlive()||!canAttack(target)||target.distanceToSqr(owner)>40*40)){setTarget(null);returningHome=true;}
            if(returningHome&&teleportAge()<0&&returnToOwner(level,owner)){returningHome=false;nextGuardRecall=tickCount+30;}
            if(!returningHome&&teleportAge()<0&&tickCount%10==0){
                LivingEntity threat=owner.getLastHurtByMob();
                if(threat==null||!threat.isAlive()||threat.distanceToSqr(owner)>32*32||!canAttack(threat))threat=null;
                if(threat==null)threat=level.getEntitiesOfClass(Mob.class,owner.getBoundingBox().inflate(24),
                    e->e.isAlive()&&canAttack(e)&&(e instanceof net.minecraft.world.entity.monster.Enemy||e.getTarget()==owner)
                        &&!(e instanceof ShadowNinjaEntity n&&guardOwner.equals(n.guardOwner)))
                    .stream().min(java.util.Comparator.comparingDouble(e->e.distanceToSqr(owner))).orElse(null);
                if(threat!=null)setTarget(threat);
            }
            target=getTarget();
            if(!returningHome&&target!=null&&target.isAlive()&&teleportAge()<0&&tickCount>=nextGuardRecall
                &&(target!=guardCombatTarget||distanceToSqr(target)>5*5||!hasLineOfSight(target))){
                if(teleportNear(level,target.position())){guardCombatTarget=target;nextGuardRecall=tickCount+30;}
            }
            if(getTarget()==null&&!returningHome&&teleportAge()<0&&distanceToSqr(owner)>24*24&&tickCount>=nextGuardRecall){
                if(returnToOwner(level,owner))nextGuardRecall=tickCount+30;
            }
            if(getTarget()==null&&teleportAge()<0&&distanceToSqr(owner)>3*3)getNavigation().moveTo(owner,1.2);
        }
        int age=teleportAge();
        if(age>=0){
            getNavigation().stop();setDeltaMovement(Vec3.ZERO);
            if(age==8&&destination!=null){
                if(level.noCollision(this,getDimensions(getPose()).makeBoundingBox(destination.x,destination.y,destination.z))){setPos(destination);portal(level,destination);}
                destination=null;
            }
            if(age>=20){entityData.set(VANISH,-1L);destination=null;}
            return;
        }
        super.customServerAiStep(level);
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putInt("ShadowHits",hits);
        if(guardOwner!=null){out.putString("ShadowGuardOwner",guardOwner.toString());out.putInt("ShadowGuardSlot",guardSlot);}}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);hits=in.getIntOr("ShadowHits",0);destination=null;entityData.set(VANISH,-1L);setBaby(false);
        String owner=in.getStringOr("ShadowGuardOwner","");if(!owner.isEmpty())try{setGuard(java.util.UUID.fromString(owner),Math.clamp(in.getIntOr("ShadowGuardSlot",0),0,2));}catch(IllegalArgumentException ignored){discard();}}
}
