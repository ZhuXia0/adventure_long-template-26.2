package com.adventure_long;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
public final class ShurikenEntity extends ThrowableItemProjectile {
    public ShurikenEntity(EntityType<? extends ShurikenEntity> type,Level level){super(type,level);}
    @Override protected Item getDefaultItem(){return ShadowNinjaContent.SHURIKEN;}
    @Override protected double getDefaultGravity(){return .015;}
    @Override public void tick(){super.tick();if(!level().isClientSide()&&tickCount>100)discard();}
    @Override protected boolean canHitEntity(Entity target){
        if(getOwner() instanceof ShadowNinjaEntity guard){
            if(guard.guardOwner()!=null){
                if(guard.guardOwner().equals(target.getUUID())||target instanceof ShadowNinjaEntity other&&guard.guardOwner().equals(other.guardOwner()))return false;
            }else if(target instanceof ShadowNinjaEntity)return false;
        }
        return super.canHitEntity(target);
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        super.onHitEntity(hit);
        if(level() instanceof ServerLevel level)hit.getEntity().hurtServer(level,damageSources().thrown(this,getOwner()),3);
    }
    @Override protected void onHit(HitResult hit){super.onHit(hit);if(!level().isClientSide())discard();}
}
