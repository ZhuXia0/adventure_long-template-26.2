package com.adventure_long;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

/** One server-owned hit journal per cast, independent cooldowns, and a shared seven-stage charge chain. */
public final class ZhongSuEntity extends Monster implements GeoEntity {
    private final BossPursuit pursuit = new BossPursuit();
 private final BossPursuit flightPursuit = new BossPursuit();
 private boolean flightStarted;
 private boolean reachedOpenGround;
 private Vec3 openFlightGoal;
 private int nextOpenSearch;
 private boolean ascensionDone;

 public static final float MAX_HEALTH=500,MELEE_DAMAGE=20,SKILL_DAMAGE=25;
 public static final int ARENA_RADIUS=18;
 public enum State {SPAWN,IDLE,SURVEY,ALERT,CHASE,MELEE,SKILL_TELEGRAPH,SKILL_EXECUTE,RAIL_RUN,RECOVER,STAGGER,DEATH,THUNDER_ASCENSION,PATROL}
 public enum Skill {NONE,PALM,ORB,JAVELIN,STAFF}
 public enum Charge {DORMANT_CURRENT,GATHER,CHARGE,OVERLOAD,DISCHARGE,VENT,RECOVER}
 private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(ZhongSuEntity.class,EntityDataSerializers.INT);
 private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(ZhongSuEntity.class,EntityDataSerializers.INT);
 private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(ZhongSuEntity.class,EntityDataSerializers.LONG);
 private static final EntityDataAccessor<Boolean> ENRAGED=SynchedEntityData.defineId(ZhongSuEntity.class,EntityDataSerializers.BOOLEAN);
 private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
 private final ServerBossEvent bossBar=new ServerBossEvent(getUUID(),getDisplayName(),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.PROGRESS);
 private BlockPos center;private UUID summonId;
 private final Set<UUID> contactStruck=new HashSet<>();
 private Vec3 patrolGoal;
 public static final int PATROL_RADIUS=32;
 private List<GlobalPos> rails=List.of();
 private final long[] readyAt=new long[4];private final Set<UUID> victims=new HashSet<>();
 private int staggerReady,nextMelee,deathAge,combo,nextScan,meleeVariant;
 private boolean firstTick=true,dropped;
 private Vec3 aim=Vec3.ZERO,projectile=Vec3.ZERO,projectileEnd=Vec3.ZERO,railDestination;
 private int projectileTick;private boolean projectileActive;
 public ZhongSuEntity(EntityType<? extends Monster> type,Level level){super(type,level);setPersistenceRequired();xpReward=100;}
 public static AttributeSupplier.Builder attributes(){return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,MAX_HEALTH)
  .add(Attributes.ATTACK_DAMAGE,MELEE_DAMAGE).add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.KNOCKBACK_RESISTANCE,.9)
  .add(Attributes.STEP_HEIGHT,1).add(Attributes.FOLLOW_RANGE,BossPursuit.RANGE);}
 @Override protected void registerGoals() { }
 @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(STATE,0).define(ACTION,0).define(START,0L).define(ENRAGED,false);}
 public State state(){return State.values()[entityData.get(STATE)];}
 public Skill skill(){return Skill.values()[entityData.get(ACTION)];}
 public boolean enraged(){return entityData.get(ENRAGED);}
 public long animationStart(){return entityData.get(START);}
 public int stateAge(){return (int)Math.max(0,level().getGameTime()-animationStart());}
 public UUID summonId(){return summonId;}
 public List<GlobalPos> rails(){return rails;}
 public void setArena(UUID id,BlockPos origin,List<GlobalPos> anchors){summonId=id;center=origin.immutable();rails=List.copyOf(anchors);}
 public int windup(Skill s){int value=switch(s){case PALM->4;case ORB->15;case JAVELIN->10;case STAFF->11;default->0;};return enraged()?Math.max(3,(int)(value*.7)):value;}
 public int cooldown(Skill s){return switch(s){case PALM->38;case ORB->enraged()?120:180;case JAVELIN->75;case STAFF->enraged()?90:150;default->0;};}
 public Charge charge(){return switch(state()){
  case THUNDER_ASCENSION->stateAge()<20?Charge.GATHER:stateAge()<45?Charge.CHARGE:Charge.OVERLOAD;
  case SKILL_TELEGRAPH->{int age=stateAge(),total=windup(skill());double f=age/(double)Math.max(1,total);
   if(skill()==Skill.PALM)yield Charge.GATHER;
   if((skill()==Skill.ORB||skill()==Skill.STAFF)&&f>=.62)yield Charge.OVERLOAD;
   yield !enraged()&&f<.32?Charge.GATHER:Charge.CHARGE;}
  case SKILL_EXECUTE,RAIL_RUN->Charge.DISCHARGE;
  case RECOVER->stateAge()<6?Charge.VENT:Charge.RECOVER;
  default->enraged()?Charge.CHARGE:Charge.DORMANT_CURRENT;};}
 public float electricity(){return switch(charge()){case DORMANT_CURRENT->state()==State.IDLE&&stateAge()%100<10?.12f:0;case GATHER->.35f;case CHARGE->.7f;case OVERLOAD->1;case DISCHARGE->1;case VENT->.12f;case RECOVER->0;};}
 public String animationName(){return switch(state()){
  case SPAWN->"spawn";case IDLE->enraged()?"overcharged_idle":"idle";case SURVEY->enraged()?"dominate":"survey";
  case ALERT->"alert";case CHASE,PATROL->enraged()?"hover":getDeltaMovement().horizontalDistanceSqr()>.0004?"walk":"idle";case MELEE->"melee_"+meleeVariant;
  case SKILL_TELEGRAPH->"telegraph_"+skill().name().toLowerCase(Locale.ROOT);
  case SKILL_EXECUTE->skill()==Skill.STAFF?"staff_slam":"cast_"+skill().name().toLowerCase(Locale.ROOT);
  case RAIL_RUN->"rail_run";case RECOVER->"vent";case STAGGER->"stagger";case DEATH->"death";case THUNDER_ASCENSION->"thunder_ascension";};}
 public boolean loopingAnimation(){return state()==State.IDLE||state()==State.CHASE||state()==State.SURVEY||state()==State.PATROL;}
 @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
 @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
  controllers.add(new ZhongSuAnimationController());
  controllers.add(new AnimationController<ZhongSuEntity>("enrage",3,test->test.animatable().enraged()
   ?test.setAndContinue(RawAnimation.begin().thenLoop("animation.zhong_su.enrage")):com.geckolib.animation.object.PlayState.STOP).additiveAnimations());
 }
 private void enter(State s){entityData.set(STATE,s.ordinal());entityData.set(START,level().getGameTime());
  if(s!=State.CHASE&&s!=State.PATROL){getNavigation().stop();setDeltaMovement(Vec3.ZERO);}
  if(s!=State.RAIL_RUN)setInvisible(false);
 }
 private boolean eligible(LivingEntity e){if(e==this||!e.isAlive()||e.isAlliedTo(this))return false;
  return e instanceof Player p?!p.isCreative()&&!p.isSpectator():e instanceof Mob m&&m.getTarget()==this;}
 private boolean inside(Vec3 p){return position().distanceToSqr(p)<=BossPursuit.RANGE*BossPursuit.RANGE;}
 private void scan(ServerLevel level){LivingEntity current=getTarget();if(current!=null&&eligible(current)&&inside(current.position()))return;
  setTarget(level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(BossPursuit.RANGE),e->eligible(e)&&inside(e.position()))
   .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null));}
 @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bossBar.addPlayer(p);}
 @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bossBar.removePlayer(p);}
 @Override public boolean removeWhenFarAway(double d){return false;}
 @Override public boolean isPushedByFluid(){return false;}
 @Override protected void customServerAiStep(ServerLevel level){super.customServerAiStep(level);
  if(summonId!=null){var record=ZhongSuSavedData.get(level.getServer()).records.get(summonId);
   if(record!=null&&record.boss!=null&&!record.boss.equals(getUUID())){discard();return;}}
  if(firstTick){firstTick=false;ZhongSuSummoning.startStorm(level);if(center==null)setArena(null,blockPosition(),ZhongSuSummoning.rails(blockPosition(),level.dimension()));enter(State.SPAWN);}
  bossBar.setProgress(Math.clamp(getHealth()/MAX_HEALTH,0,1));
  if(!enraged()&&getHealth()<=MAX_HEALTH/2){entityData.set(ENRAGED,true);rails=ZhongSuSummoning.expandedRails(center,level.dimension());
   projectileActive=false;combo=0;ascensionDone=false;entityData.set(ACTION,0);enter(State.THUNDER_ASCENSION);
   playSound(SoundEvents.LIGHTNING_BOLT_THUNDER,1.4f,1.4f);}
  if(tickCount>=nextScan){nextScan=tickCount+5;scan(level);}
  if(state()!=State.SPAWN&&state()!=State.DEATH)strikeFirstContact(level);
  LivingEntity target=getTarget();
  if(target!=null&&(!eligible(target)||!inside(target.position()))){setTarget(null);target=null;}
  if(target==null&&state()!=State.SPAWN&&state()!=State.DEATH&&state()!=State.IDLE&&state()!=State.SURVEY&&state()!=State.PATROL&&state()!=State.THUNDER_ASCENSION){
   projectileActive=false;combo=0;entityData.set(ACTION,0);enter(State.IDLE);}
  if(target==null&&center!=null&&Vec3.atCenterOf(center).distanceToSqr(position())>BossPursuit.RANGE*BossPursuit.RANGE&&state()!=State.DEATH){projectileActive=false;combo=0;getNavigation().moveTo(center.getX()+.5,center.getY()+1,center.getZ()+.5,1.2);if(state()!=State.CHASE)enter(State.CHASE);return;}
  if(electricity()>0&&tickCount%3==0)emit(level,15,position().add(0,2.1,0),position().add(0,3.8,0),electricity());
  if(enraged()&&tickCount%20==0)for(var rail:rails)if(level.hasChunkAt(rail.pos()))level.sendParticles(ParticleTypes.ELECTRIC_SPARK,rail.pos().getX()+.5,rail.pos().getY()+.4,rail.pos().getZ()+.5,4,.2,.6,.2,.02);
  if(enraged()&&state()!=State.DEATH){
   startFlight();
   if(openAir(level,position()))reachedOpenGround=true;
   if(!reachedOpenGround&&state()!=State.SPAWN&&state()!=State.STAGGER&&state()!=State.THUNDER_ASCENSION){
    if(openFlightGoal==null||tickCount>=nextOpenSearch){openFlightGoal=findOpenFlightGoal(level,target);nextOpenSearch=tickCount+80;}
    if(openFlightGoal!=null){if(state()!=State.CHASE){projectileActive=false;combo=0;enter(State.CHASE);}flyToward(openFlightGoal);return;}
   }else openFlightGoal=null;
  }
  int age=stateAge();
  switch(state()){
   case SPAWN->{if(age>=35)enter(target==null?State.IDLE:State.ALERT);}
   case IDLE->{if(target!=null)enter(State.ALERT);else if(age>=100)enter(State.SURVEY);}
   case SURVEY->{if(target!=null)enter(State.ALERT);else if(age>=50&&!beginPatrol(level))enter(State.IDLE);}
   case PATROL->{
    if(target!=null){patrolGoal=null;enter(State.ALERT);}
    else if(patrolGoal==null||position().distanceToSqr(patrolGoal)<4||age>=180||!enraged()&&getNavigation().isDone()){patrolGoal=null;enter(State.IDLE);}
    else if(enraged())flyToward(patrolGoal);
   }
   case ALERT->{if(target!=null)face(target);if(age>=12)enter(target==null?State.IDLE:State.CHASE);}
   case CHASE->{if(target!=null)choose(level,target);}
   case MELEE->{if(target!=null){face(target);if(age==5&&distanceTo(target)<4.4)target.hurtServer(level,damageSources().mobAttack(this),MELEE_DAMAGE);}if(age>=13)enter(State.CHASE);}
   case SKILL_TELEGRAPH->{if(target!=null)face(target);if(age==0||age==4)playSound(SoundEvents.BEACON_POWER_SELECT,.75f,.6f+electricity());if(age>=windup(skill())){enter(State.SKILL_EXECUTE);release(level,target);}}
   case SKILL_EXECUTE->{tickProjectile(level);if(skill()==Skill.STAFF&&age>=2){beginRail(level,target);}else if(!projectileActive&&age>=4)enter(State.RECOVER);}
   case RAIL_RUN->{if(railDestination!=null){Vec3 before=position();Vec3 next=position().lerp(railDestination,.5);if(clearSegment(position(),next))setPos(next);emit(level,18,before.add(0,2,0),position().add(0,2,0),.3);}
    if(age>=8){setInvisible(false);if(enraged())combo=1;enter(State.RECOVER);}}
   case RECOVER->{if(age==2||age==5){playSound(SoundEvents.REDSTONE_TORCH_BURNOUT,.4f,1.6f);level.sendParticles(ParticleTypes.SMOKE,getX(),getY()+2.8,getZ(),5,.6,.1,.4,.02);}
    if(age>=10){if(combo>0&&target!=null){combo=0;Skill follow=ready(Skill.PALM)?Skill.PALM:ready(Skill.ORB)?Skill.ORB:Skill.NONE;if(follow!=Skill.NONE){prepare(follow,target);break;}}enter(State.CHASE);}}
   case STAGGER->{if(age>=12)enter(State.CHASE);}
   case THUNDER_ASCENSION->{
    setDeltaMovement(Vec3.ZERO);
    if(age<60)gatherAscensionLightning(level,age);
    else {releaseAscension(level);enter(target==null?State.IDLE:State.CHASE);}
   }
   case DEATH->{ }
  }
  if(enraged()&&state()!=State.DEATH&&state()!=State.CHASE&&state()!=State.PATROL&&state()!=State.RAIL_RUN&&state()!=State.THUNDER_ASCENSION)holdFlightHeight(level);
  if(enraged()&&(state()==State.IDLE||state()==State.SURVEY))holdFlightHeight(level);
 }
 /** A creature is shocked only on its first entry within two blocks, including across saves. */
 int strikeFirstContact(ServerLevel level){
  int count=0;
  for(var other:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(2),e->e!=this&&e.isAlive()&&!e.isSpectator()
    &&!(e instanceof Player p&&p.isCreative())&&distanceToSqr(e)<4)){
   if(contactStruck.add(other.getUUID())){
    var lightning=new DamageSource(damageSources().lightningBolt().typeHolder(),this);
    ClapperDemonChiItem.strike(level,other,lightning,10);count++;
   }
  }
  return count;
 }
 boolean beginPatrol(ServerLevel level){
  if(center==null)center=blockPosition();
  Vec3 home=Vec3.atBottomCenterOf(center);double homeDistance=position().subtract(home).horizontalDistanceSqr();
  for(int attempt=0;attempt<16;attempt++){
   Vec3 candidate=enraged()?position().add(getRandom().nextInt(29)-14,0,getRandom().nextInt(29)-14)
    :homeDistance>PATROL_RADIUS*PATROL_RADIUS?net.minecraft.world.entity.ai.util.LandRandomPos.getPosTowards(this,14,4,home):net.minecraft.world.entity.ai.util.LandRandomPos.getPos(this,14,4);
   if(candidate==null||candidate.distanceToSqr(position())<16)continue;
   double dx=candidate.x-center.getX()-.5,dz=candidate.z-center.getZ()-.5;
   if(dx*dx+dz*dz>PATROL_RADIUS*PATROL_RADIUS&&(homeDistance<=PATROL_RADIUS*PATROL_RADIUS||dx*dx+dz*dz>=homeDistance))continue;
   if(enraged()){
    candidate=hoverPoint(level,candidate);
    if(!clearSegment(position(),candidate))continue;
    patrolGoal=candidate;enter(State.PATROL);return true;
   }
   if(!level.noCollision(this,getDimensions(getPose()).makeBoundingBox(candidate.x,candidate.y,candidate.z)))continue;
   var path=getNavigation().createPath(BlockPos.containing(candidate),0);
   if(path==null||!path.canReach())continue;
   patrolGoal=candidate;enter(State.PATROL);getNavigation().moveTo(path,.7);return true;
  }
  return false;
 }
 private void gatherAscensionLightning(ServerLevel level,int age){
  if(age%3!=0)return;
  Vec3 forward=new Vec3(-Math.sin(Math.toRadians(getYRot())),0,Math.cos(Math.toRadians(getYRot())));
  Vec3 side=new Vec3(forward.z,0,-forward.x);
  for(int hand:new int[]{-1,1}){
   Vec3 palm=position().add(0,2.65,0).add(forward.scale(1.05)).add(side.scale(hand*.85));
   double angle=age*.55+hand;Vec3 from=palm.add(Math.cos(angle)*(3+age*.035),4+age*.035,Math.sin(angle)*3);
   emit(level,16,from,palm,.12+age*.004);
   level.sendParticles(ParticleTypes.ELECTRIC_SPARK,palm.x,palm.y,palm.z,5+age/6,.16,.14,.16,.025);
  }
 }
 int releaseAscension(ServerLevel level){
  if(ascensionDone)return 0;ascensionDone=true;
  int count=0;
  for(var victim:level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(BossPursuit.RANGE),
    e->e.isAlive()&&!e.isSpectator()&&distanceToSqr(e)<=BossPursuit.RANGE*BossPursuit.RANGE)){
   var bolt=EntityTypes.LIGHTNING_BOLT.create(level,EntitySpawnReason.TRIGGERED);
   if(bolt!=null){bolt.setPos(victim.position());level.addFreshEntity(bolt);count++;}
  }
  playSound(SoundEvents.LIGHTNING_BOLT_THUNDER,3,.75f);return count;
 }
 private void startFlight(){
  if(!flightStarted){getNavigation().stop();navigation=new net.minecraft.world.entity.ai.navigation.FlyingPathNavigation(this,level());flightStarted=true;}
  setNoGravity(true);resetFallDistance();
 }
 private Vec3 hoverPoint(ServerLevel level,Vec3 at){
  BlockPos ground=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,BlockPos.containing(at));
  return new Vec3(at.x,ground.getY()+2,at.z);
 }
 private boolean openAir(ServerLevel level,Vec3 at){
  BlockPos ground=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,BlockPos.containing(at));
  // Reject rooftops; prefer open ground outside buildings, not the top of the keep.
  if(center!=null&&ground.getY()>center.getY()+5)return false;
  for(int dx:new int[]{-4,0,4})for(int dz:new int[]{-4,0,4}){
   BlockPos sample=ground.offset(dx,0,dz);
   if(!level.hasChunkAt(sample)||!level.canSeeSky(sample))return false;
   if(Math.abs(level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,sample).getY()-ground.getY())>2)return false;
  }
  Vec3 p=new Vec3(at.x,ground.getY()+2,at.z);
  return level.noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z));
 }
 private Vec3 findOpenFlightGoal(ServerLevel level,LivingEntity target){
  List<Vec3> options=new ArrayList<>();
  for(int radius:new int[]{12,24,36,48,64})for(int i=0;i<16;i++){
   double angle=i*Math.PI/8;
   Vec3 candidate=position().add(Math.cos(angle)*radius,0,Math.sin(angle)*radius);
   if(!level.hasChunkAt(BlockPos.containing(candidate)))continue;
   if(openAir(level,candidate))options.add(hoverPoint(level,candidate));
  }
  options.sort(Comparator.comparingDouble(p->position().distanceTo(p)+(target==null?0:target.position().distanceTo(p)*.3)));
  for(Vec3 candidate:options.stream().limit(8).toList()){
   var route=getNavigation().createPath(BlockPos.containing(candidate),0);
   if(route!=null&&route.canReach())return candidate;
  }
  return null;
 }
 private void flyToward(Vec3 destination){
  getNavigation().stop();
  Vec3 next=clearSegment(position(),destination)?destination:flightPursuit.waypoint(this,destination);
  Vec3 delta=next.subtract(position());double speed=.32;
  Vec3 velocity=delta.length()<.08?Vec3.ZERO:delta.normalize().scale(Math.min(speed,delta.length()*.4));
  velocity=getDeltaMovement().scale(.5).add(velocity.scale(.5));
  if(!level().noCollision(this,getBoundingBox().move(velocity)))velocity=Vec3.ZERO;
  setDeltaMovement(velocity);hurtMarked=true;
 }
 private void holdFlightHeight(ServerLevel level){
  if(openAir(level,position()))flyToward(hoverPoint(level,position()));else setDeltaMovement(Vec3.ZERO);
 }
 private void face(LivingEntity target){getLookControl().setLookAt(target,40,40);float yaw=(float)Math.toDegrees(Math.atan2(target.getZ()-getZ(),target.getX()-getX()))-90;setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);}
 private boolean ready(Skill s){return level().getGameTime()>=readyAt[s.ordinal()-1];}
 private void choose(ServerLevel level,LivingEntity target){face(target);double d=distanceTo(target);
  // Outside relocation is only an entrance to phase two, never a permanent destination.
  // Close the gap before casting, and follow again as soon as the opponent moves away.
  if(enraged()&&position().subtract(target.position()).horizontalDistanceSqr()>7*7){moveTowardTarget(level,target);return;}
  if(d>16||!hasLineOfSight(target)){moveTowardTarget(level,target);return;}
  long nearby=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(6),this::eligible).size();
  Skill chosen=Skill.NONE;
  if(nearby>=2&&ready(Skill.ORB))chosen=Skill.ORB;
  else if(enraged()&&d<=6&&ready(Skill.STAFF)&&(ready(Skill.PALM)||ready(Skill.ORB)))chosen=Skill.STAFF;
  else if((d>(enraged()?4:6)||Math.abs(target.getY()-getY())>2||!hasLineOfSight(target))&&ready(Skill.JAVELIN))chosen=Skill.JAVELIN;
  else if(d<=6&&hasLineOfSight(target)&&ready(Skill.PALM))chosen=Skill.PALM;
  else if((horizontalCollision||d<3)&&ready(Skill.STAFF)&&(!enraged()||ready(Skill.PALM)||ready(Skill.ORB)))chosen=Skill.STAFF;
  if(chosen!=Skill.NONE){prepare(chosen,target);return;}
  if(d<4.2&&tickCount>=nextMelee){nextMelee=tickCount+16;meleeVariant=(meleeVariant+1)%3;enter(State.MELEE);return;}
  if(enraged()&&position().subtract(target.position()).horizontalDistanceSqr()<=4.5*4.5)holdFlightHeight(level);else moveTowardTarget(level,target);
 }
 private void moveTowardTarget(ServerLevel level,LivingEntity target){
  if(!enraged()){pursuit.move(this,target.position(),1.1);return;}
  flyToward(flightApproachPoint(level,target));
 }
 private Vec3 flightApproachPoint(ServerLevel level,LivingEntity target){
  // Chase around the moving target, without the old core-height / flat 9x9 clearing restrictions.
  Vec3 best=null;double score=Double.MAX_VALUE;
  for(int radius:new int[]{0,4,8,16,24}){
   for(int i=0;i<(radius==0?1:8);i++){
    double angle=i*Math.PI/4;Vec3 at=target.position().add(Math.cos(angle)*radius,0,Math.sin(angle)*radius);
    if(!level.hasChunkAt(BlockPos.containing(at)))continue;
    Vec3 p=hoverPoint(level,at);
    // A player under a roof is approached from beside the building, rather than from its rooftop.
    if(p.y>target.getY()+5||!level.noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z)))continue;
    double value=p.distanceTo(target.position())+position().distanceTo(p)*.08;
    if(value<score){score=value;best=p;}
   }
   if(best!=null)break;
  }
  return best==null?target.position().add(0,2,0):best;
 }
 void prepare(Skill s,LivingEntity target){if(s==Skill.NONE||!ready(s))return;
  entityData.set(ACTION,s.ordinal());victims.clear();projectileActive=false;projectileTick=0;aim=target.getBoundingBox().getCenter();
  readyAt[s.ordinal()-1]=level().getGameTime()+cooldown(s);enter(State.SKILL_TELEGRAPH);

 }
 private Vec3 origin(){return position().add(0,2.6,0);}
 private void emit(ServerLevel level,int kind,Vec3 from,Vec3 to,double size){AbilityEffects.sendZhongSu(this,kind,from,to,size);}
 void release(ServerLevel level,LivingEntity target){playSound(SoundEvents.LIGHTNING_BOLT_IMPACT,1.3f,.9f);
  switch(skill()){
   case PALM->{Vec3 start=origin(),end=start.add(aim.subtract(start).normalize().scale(6));var hit=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));end=hit.getLocation();
    var list=lineTargets(level,start,end,.5);if(!list.isEmpty()){var first=list.getFirst();hurtOnce(level,first);end=first.getBoundingBox().getCenter();}emit(level,16,start,end,.5);}
   case ORB,JAVELIN->{projectile=origin();projectileEnd=skill()==Skill.ORB?aim:projectile.add(aim.subtract(projectile).normalize().scale(16));projectileActive=true;projectileTick=0;}
   case STAFF->{Vec3 slam=position().add(getLookAngle().multiply(1,0,1).normalize());
    for(var e:level.getEntitiesOfClass(LivingEntity.class,new AABB(slam,slam).inflate(2),this::eligible))if(e.position().distanceToSqr(slam)<=4&&hasLineOfSight(e)&&hurtOnce(level,e)){e.push(0,.45,0);e.stopUsingItem();}
    for(var anchor:rails){Vec3 to=Vec3.atCenterOf(anchor.pos());for(var e:lineTargets(level,position().add(0,.6,0),to,.65))hurtOnce(level,e);emit(level,18,position().add(0,.2,0),to,.3);}
   }
   default->{ }
  }
 }
 private List<LivingEntity> lineTargets(ServerLevel level,Vec3 start,Vec3 end,double width){return level.getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(width),this::eligible).stream()
  .filter(e->e.getBoundingBox().inflate(width).clip(start,end).isPresent()&&clearRay(level,start,e.getBoundingBox().getCenter()))
  .sorted(Comparator.comparingDouble(e->e.distanceToSqr(start))).toList();}
 private boolean clearRay(ServerLevel level,Vec3 a,Vec3 b){return level.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()==HitResult.Type.MISS;}
 boolean hurtOnce(ServerLevel level,LivingEntity victim){if(!eligible(victim)||!inside(victim.position())||!victims.add(victim.getUUID()))return false;
  return victim.hurtServer(level,damageSources().mobAttack(this),SKILL_DAMAGE);}
 private void tickProjectile(ServerLevel level){if(!projectileActive)return;projectileTick++;
  Vec3 before=projectile;int duration=skill()==Skill.ORB?12:8;
  if(skill()==Skill.ORB){double t=Math.min(1,projectileTick/(double)duration);projectile=origin().lerp(projectileEnd,t).add(0,Math.sin(t*Math.PI)*2,0);}
  else projectile=projectile.add(projectileEnd.subtract(origin()).normalize().scale(2));
  var wall=level.clip(new ClipContext(before,projectile,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
  if(wall.getType()!=HitResult.Type.MISS)projectile=wall.getLocation();
  emit(level,skill()==Skill.ORB?17:19,before,projectile,skill()==Skill.ORB?1:.15);
  if(skill()==Skill.JAVELIN){for(var victim:lineTargets(level,before,projectile,.5)){if(victims.size()>=3)break;hurtOnce(level,victim);}}
  boolean impact=wall.getType()!=HitResult.Type.MISS||projectileTick>=duration||skill()==Skill.JAVELIN&&victims.size()>=3;
  if(skill()==Skill.ORB&&!impact)impact=!lineTargets(level,before,projectile,1).isEmpty();
  if(impact){if(skill()==Skill.ORB){for(var victim:level.getEntitiesOfClass(LivingEntity.class,new AABB(projectile,projectile).inflate(3,2,3),this::eligible)){
     Vec3 delta=victim.position().subtract(projectile);if(delta.x*delta.x+delta.z*delta.z<=9&&Math.abs(delta.y)<=2&&clearRay(level,projectile,victim.getBoundingBox().getCenter())&&hurtOnce(level,victim)){
      victim.push(delta.normalize().x*1.4,.6,delta.normalize().z*1.4);victim.stopUsingItem();}}
    emit(level,20,projectile,projectile,3);for(var anchor:rails)emit(level,18,projectile,Vec3.atCenterOf(anchor.pos()),.15);
   }else {
    emit(level,20,projectile,projectile,1);
    var block=level.getBlockState(net.minecraft.core.BlockPos.containing(projectile.add(projectile.subtract(before).normalize().scale(.15))));
    var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath();
    if((id.contains("copper")||id.contains("iron"))&&victims.size()<3){
     for(var nearby:level.getEntitiesOfClass(LivingEntity.class,new AABB(projectile,projectile).inflate(2),this::eligible)){
      if(victims.size()>=3)break;
      if(clearRay(level,projectile,nearby.getBoundingBox().getCenter())&&hurtOnce(level,nearby))emit(level,16,projectile,nearby.getBoundingBox().getCenter(),.2);
     }
    }
   }projectileActive=false;}
 }
 private boolean clearSegment(Vec3 from,Vec3 to){int steps=Math.max(1,(int)Math.ceil(from.distanceTo(to)*3));
  for(int i=1;i<=steps;i++){Vec3 p=from.lerp(to,i/(double)steps);if(!inside(p)||!level().noCollision(this,getDimensions(getPose()).makeBoundingBox(p.x,p.y,p.z)))return false;}return true;}
 private void beginRail(ServerLevel level,LivingEntity target){railDestination=null;
  for(var rail:rails){if(rail.dimension()!=level.dimension()||!level.hasChunkAt(rail.pos()))continue;
   Vec3 p=Vec3.atBottomCenterOf(rail.pos());if(enraged()){if(!openAir(level,p))continue;p=hoverPoint(level,p);}
   if(clearSegment(position(),p)&&(railDestination==null||target!=null&&target.distanceToSqr(p)<target.distanceToSqr(railDestination)))railDestination=p;}
  if(railDestination==null){if(enraged())combo=1;enter(State.RECOVER);return;}enter(State.RAIL_RUN);setInvisible(true);
 }
 @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){if(state()==State.DEATH||source.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT)||source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))return false;
  boolean hurt=super.hurtServer(level,source,amount);if(!hurt)return false;
  if(source.getEntity() instanceof LivingEntity attacker&&eligible(attacker)&&inside(attacker.position()))setTarget(attacker);
  if(!isDeadOrDying()&&state()!=State.DEATH&&state()!=State.THUNDER_ASCENSION&&amount>=10&&tickCount>=staggerReady&&getRandom().nextFloat()<(enraged()?.10f:.22f)){
   staggerReady=tickCount+80;projectileActive=false;combo=0;enter(State.STAGGER);}
  return true;
 }
 @Override public void die(DamageSource source){if(state()==State.DEATH)return;super.die(source);projectileActive=false;enter(State.DEATH);deathAge=0;}
 @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean hitByPlayer) { }
 @Override protected void tickDeath(){if(!(level() instanceof ServerLevel level))return;deathAge++;
  deathThunder(level,deathAge);
  if(deathAge>=40&&!dropped){dropped=true;spawnAtLocation(level,new ItemStack(ZhongSuContent.CORE));spawnAtLocation(level,new ItemStack(ZhongSuContent.CONDUCTIVE_ARMOR,2+getRandom().nextInt(4)));spawnAtLocation(level,new ItemStack(ZhongSuContent.ZHEN_SHARD,2+getRandom().nextInt(2)));ZhongSuSummoning.finish(this);}
  if(deathAge>=50){bossBar.removeAllPlayers();remove(RemovalReason.KILLED);}
 }
 void deathThunder(ServerLevel level,int age){
  if(age<1||age>39)return; // Finish all lightning before loot is released at tick40.
  if(age%4==0){
   var bolt=EntityTypes.LIGHTNING_BOLT.create(level,EntitySpawnReason.TRIGGERED);
   if(bolt!=null){bolt.setVisualOnly(true);bolt.setPos(position());level.addFreshEntity(bolt);}
  }
  if(age%2==0){
   int count=age>=30?8:4;
   for(int i=0;i<count;i++){
    double angle=i*Math.PI*2/count+age*.37,r=3+getRandom().nextDouble()*4;
    Vec3 sky=position().add(Math.cos(angle)*r,10+getRandom().nextDouble()*8,Math.sin(angle)*r);
    Vec3 impact=position().add((getRandom().nextDouble()-.5)*1.2,1+getRandom().nextDouble()*2.6,(getRandom().nextDouble()-.5)*1.2);
    emit(level,16,sky,impact,.18+age*.006);
   }
   level.sendParticles(ParticleTypes.ELECTRIC_SPARK,getX(),getY()+2,getZ(),age>=30?55:18,.8,1.5,.8,.09);
  }
  if(age==38){emit(level,20,origin(),origin(),4);playSound(SoundEvents.LIGHTNING_BOLT_THUNDER,2,.65f);
   level.sendParticles(ParticleTypes.SMOKE,getX(),getY()+2,getZ(),65,1.1,1.7,1.1,.08);}
 }
 @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putBoolean("ZhongSuEnraged",enraged());out.putBoolean("ZhongSuDropped",dropped);out.putInt("ZhongSuDeathAge",deathAge);
  out.putBoolean("ZhongSuAscensionDone",ascensionDone);out.putInt("ZhongSuAscensionAge",state()==State.THUNDER_ASCENSION?Math.min(60,stateAge()):0);
  out.putBoolean("ZhongSuReachedOpenGround",reachedOpenGround);
  out.store("ZhongSuContactStruck",net.minecraft.core.UUIDUtil.CODEC.listOf(),new ArrayList<>(contactStruck));
  if(center!=null)out.putLong("ZhongSuCenter",center.asLong());if(summonId!=null)out.putString("ZhongSuSummon",summonId.toString());
  out.store("rails",GlobalPos.CODEC.listOf(),rails);for(int i=0;i<4;i++)out.putLong("ZhongSuCooldown"+i,readyAt[i]);}
 @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BossPursuit.RANGE);firstTick=false;entityData.set(ENRAGED,in.getBooleanOr("ZhongSuEnraged",false));dropped=in.getBooleanOr("ZhongSuDropped",false);deathAge=in.getIntOr("ZhongSuDeathAge",0);
  center=BlockPos.of(in.getLongOr("ZhongSuCenter",blockPosition().asLong()));try{String id=in.getStringOr("ZhongSuSummon","");if(!id.isEmpty())summonId=UUID.fromString(id);}catch(IllegalArgumentException ignored){}
  contactStruck.clear();contactStruck.addAll(in.read("ZhongSuContactStruck",net.minecraft.core.UUIDUtil.CODEC.listOf()).orElse(List.of()));patrolGoal=null;
  rails=in.read("rails",GlobalPos.CODEC.listOf()).orElse(ZhongSuSummoning.rails(center,level().dimension()));for(int i=0;i<4;i++)readyAt[i]=in.getLongOr("ZhongSuCooldown"+i,0);
  ascensionDone=in.getBooleanOr("ZhongSuAscensionDone",enraged());
  reachedOpenGround=in.getBooleanOr("ZhongSuReachedOpenGround",enraged()&&level().canSeeSky(blockPosition()));
  enter(isDeadOrDying()?State.DEATH:enraged()&&!ascensionDone?State.THUNDER_ASCENSION:State.IDLE);
  if(state()==State.THUNDER_ASCENSION)entityData.set(START,level().getGameTime()-Math.clamp(in.getIntOr("ZhongSuAscensionAge",0),0,60));}
}
