package com.adventure_long;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A bounded water-only route, followed in both directions without cutting across the dry island. */
final class BaiTzaIdleSwimming {
    private final BaiTzaEntity boss;
    private List<Vec3> route=List.of();
    private int index,direction=1,nextPlan,nextBite,stalled;
    private Vec3 lastPosition=Vec3.ZERO;
    BaiTzaIdleSwimming(BaiTzaEntity boss){this.boss=boss;}
    boolean moving(){return boss.getDeltaMovement().horizontalDistanceSqr()>.0025;}
    void stop(){route=List.of();index=0;nextPlan=0;boss.getNavigation().stop();}

    static boolean aquatic(LivingEntity mob){
        if(mob instanceof Player||mob instanceof BaiTzaEntity)return false;
        var category=mob.getType().getCategory();
        if(category==MobCategory.WATER_CREATURE||category==MobCategory.WATER_AMBIENT
            ||category==MobCategory.UNDERGROUND_WATER_CREATURE||category==MobCategory.AXOLOTLS)return true;
        return Set.of("guardian","elder_guardian","drowned","turtle","frog","nautilus","zombie_nautilus")
            .contains(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath());
    }
    boolean eatNearby(ServerLevel level){
        if(boss.tickCount<nextBite)return false;
        nextBite=boss.tickCount+10;
        var prey=level.getEntitiesOfClass(LivingEntity.class,boss.getBoundingBox().inflate(1.2),
            e->e!=boss&&e.isAlive()&&aquatic(e)&&e.isInWater()&&boss.isInWater()
                &&boss.distanceToSqr(e)<=3*3&&boss.hasLineOfSight(e))
            .stream().min(Comparator.comparingDouble(boss::distanceToSqr)).orElse(null);
        if(prey==null)return false;
        nextBite=boss.tickCount+20;
        prey.hurtServer(level,prey.damageSources().genericKill(),Float.MAX_VALUE);
        if(prey.isAlive())return false;
        boss.heal(5);
        boss.playSound(BaiTzaSounds.FEED,.85f,1);
        level.sendParticles(ParticleTypes.BUBBLE,prey.getX(),prey.getY()+.4,prey.getZ(),18,.35,.35,.35,.03);
        level.sendParticles(ParticleTypes.HEART,boss.getX(),boss.getY()+2,boss.getZ(),3,.5,.35,.5,.01);
        boss.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }
    /** Full collision and water depth, using the actual four-block-deep palace canals. */
    Vec3 waterPoint(ServerLevel level,BlockPos at){
        if(!level.hasChunkAt(at)||!level.getFluidState(at).is(FluidTags.WATER))return null;
        var bottom=at;for(int i=0;i<12&&level.getFluidState(bottom.below()).is(FluidTags.WATER);i++)bottom=bottom.below();
        Vec3 point=new Vec3(at.getX()+.5,bottom.getY()+.12,at.getZ()+.5);
        var box=boss.getDimensions(boss.getPose()).makeBoundingBox(point.x,point.y,point.z);
        if(!level.noCollision(boss,box))return null;
        for(double x:new double[]{box.minX+.05,point.x,box.maxX-.05})for(double z:new double[]{box.minZ+.05,point.z,box.maxZ-.05}){
            var feet=BlockPos.containing(x,point.y,z);var head=BlockPos.containing(x,box.maxY+.15,z);
            if(!patrolWater(level,feet)||!patrolWater(level,head))return null;
        }
        return point;
    }
    private boolean patrolWater(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos))return false;
        var fluid=level.getFluidState(pos);
        return fluid.is(FluidTags.WATER)&&fluid.isSource();
    }

    private Vec3 approachAtCurrentHeight(Vec3 entry){
        return new Vec3(entry.x,Math.max(entry.y,boss.getY()),entry.z);
    }

    private Vec3 findEntry(ServerLevel level){
        Vec3 best=null, fallback=null;
        double score=Double.MAX_VALUE,fallbackScore=Double.MAX_VALUE;
        for(var at:BlockPos.betweenClosed(boss.blockPosition().offset(-12,-5,-12),boss.blockPosition().offset(12,1,12))){
            var point=waterPoint(level,at);if(point==null)continue;
            double distance=point.distanceToSqr(boss.position());
            if(distance<fallbackScore){fallbackScore=distance;fallback=point;}
            if(distance>=score)continue;
            Vec3 lip=approachAtCurrentHeight(point);
            if(boss.clearWaterEntry(boss.position(),lip)&&boss.clearWaterEntry(lip,point)){
                score=distance;best=point;
            }
        }
        return best==null?fallback:best;
    }
    boolean plan(ServerLevel level){
        Vec3 entry=findEntry(level);if(entry==null){route=List.of();return false;}
        BlockPos start=BlockPos.containing(entry);var queue=new ArrayDeque<BlockPos>();queue.add(start);
        var parent=new HashMap<BlockPos,BlockPos>();parent.put(start,null);BlockPos farthest=start;
        while(!queue.isEmpty()&&parent.size()<2400){
            var current=queue.removeFirst();farthest=current;
            for(var offset:List.of(new BlockPos(1,0,0),new BlockPos(-1,0,0),new BlockPos(0,0,1),new BlockPos(0,0,-1))){
                var next=current.offset(offset);if(parent.containsKey(next))continue;
                Vec3 point=waterPoint(level,next);if(point==null||Math.abs(point.y-entry.y)>.5)continue;
                if(point.subtract(boss.idleCenter()).horizontalDistanceSqr()>40*40)continue;
                parent.put(next,current);queue.addLast(next);
            }
        }
        var path=new ArrayList<Vec3>();
        for(BlockPos node=farthest;node!=null;node=parent.get(node))path.add(new Vec3(node.getX()+.5,entry.y,node.getZ()+.5));
        Collections.reverse(path);route=List.copyOf(path);index=0;direction=1;stalled=0;lastPosition=boss.position();
        return route.size()>1;
    }
    void tick(ServerLevel level){
        if(route.isEmpty()&&boss.tickCount>=nextPlan){nextPlan=boss.tickCount+100;plan(level);}
        if(route.isEmpty()){boss.getNavigation().stop();boss.setDeltaMovement(boss.getDeltaMovement().multiply(.6,1,.6));return;}
        var destination=route.get(index);
        if(waterPoint(level,BlockPos.containing(destination))==null){route=List.of();nextPlan=boss.tickCount+20;return;}
        if(boss.position().distanceToSqr(destination)<.45){
            if(index+direction>=route.size()||index+direction<0)direction=-direction;
            index=Math.clamp(index+direction,0,route.size()-1);destination=route.get(index);
        }
        if(boss.tickCount%20==0){
            stalled=boss.position().distanceToSqr(lastPosition)<.15?stalled+20:0;lastPosition=boss.position();
            if(stalled>=100){route=List.of();nextPlan=boss.tickCount+40;return;}
        }
        // Move across the lip before descending. A direct diagonal to the
        // canal floor would cut through the solid altar platform.
        if(index==0&&!boss.swimming()||index==0&&boss.getY()>destination.y+.5){
            Vec3 lip=approachAtCurrentHeight(destination);
            if(boss.position().subtract(lip).horizontalDistanceSqr()>.09
                &&boss.clearWaterEntry(boss.position(),lip)){
                steer(lip,true);
                return;
            }
            if(!boss.clearWaterEntry(boss.position(),destination)){
                boss.getNavigation().moveTo(lip.x,lip.y,lip.z,.8);
                return;
            }
        }else if(!boss.swimming()&&!boss.clearWaterEntry(boss.position(),destination)){
            boss.getNavigation().moveTo(destination.x,destination.y,destination.z,.8);
            return;
        }
        steer(destination,false);
        if(boss.tickCount%8==0&&boss.isInWater())level.sendParticles(ParticleTypes.BUBBLE,boss.getX(),boss.getY()+.5,boss.getZ(),3,.25,.2,.25,.01);
    }
    private void steer(Vec3 destination,boolean keepVerticalMotion){
        boss.getNavigation().stop();Vec3 delta=destination.subtract(boss.position());
        Vec3 desired=delta.length()<.08?Vec3.ZERO:delta.normalize().scale(Math.min(.22,delta.length()*.3));
        Vec3 velocity=boss.getDeltaMovement().scale(.55).add(desired.scale(.45));
        if(keepVerticalMotion)velocity=new Vec3(velocity.x,boss.getDeltaMovement().y,velocity.z);
        // Entity.move resolves vertical and horizontal collisions independently,
        // so gravity against the floor cannot cancel a clear horizontal step.
        boss.setDeltaMovement(velocity);
        if(delta.horizontalDistanceSqr()>.01){float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));boss.setYRot(yaw);boss.yBodyRot=yaw;boss.setYHeadRot(yaw);}
    }
}
