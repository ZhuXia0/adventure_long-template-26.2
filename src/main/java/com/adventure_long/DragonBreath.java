package com.adventure_long;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared cone geometry for authoritative damage and the client breath effect. */
public final class DragonBreath {
    private DragonBreath() { }

    public static boolean contains(Vec3 start, Vec3 end, double radius, Vec3 point) {
        Vec3 axis=end.subtract(start);
        double length=axis.length();
        if(length<1.0e-6) return false;
        Vec3 offset=point.subtract(start);
        double along=offset.dot(axis.scale(1/length));
        if(along<0 || along>length) return false;
        double width=radius*along/length;
        return Math.max(0,offset.lengthSqr()-along*along)<=width*width+1.0e-6;
    }

    static void damage(ServerLevel level, Player player, Vec3 start, Vec3 end, float radius, float damage) {
        var bounds=new AABB(start,end).inflate(radius);
        var source=level.damageSources().source(DragonAbility.BLAST,player);
        for(var target:level.getEntitiesOfClass(LivingEntity.class,bounds)) {
            if(target==player || !target.isAlive() || target.isSpectator()
                    || (target instanceof Player && !TalismanConfig.pvpEnabled)) continue;
            Vec3 point=target.getBoundingBox().getCenter();
            if(!contains(start,end,radius,point)) continue;
            var obstruction=level.clip(new ClipContext(start,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
            if(obstruction.getType()!=HitResult.Type.MISS) continue;
            target.hurtServer(level,source,damage);
        }
    }
}
