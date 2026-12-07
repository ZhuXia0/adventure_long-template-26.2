package com.adventure_long.mixin;

import com.adventure_long.Adventure_long;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Protect ordinary loot at the entity boundary, including block-breaking dragon explosions. */
@Mixin(ItemEntity.class)
public abstract class DragonLootProtectionMixin {
    private static final ResourceKey<DamageType> DRAGON_BLAST = ResourceKey.create(Registries.DAMAGE_TYPE,Adventure_long.id("dragon_blast"));

    @Inject(method="ignoreExplosion",at=@At("HEAD"),cancellable=true)
    private void adventureLong$ignoreDragonBlast(Explosion explosion,CallbackInfoReturnable<Boolean> result){
        if(explosion instanceof ServerExplosion server && server.getDamageSource().is(DRAGON_BLAST)) result.setReturnValue(true);
    }

    @Inject(method="hurtServer",at=@At("HEAD"),cancellable=true)
    private void adventureLong$protectDragonLoot(ServerLevel level,DamageSource source,float amount,CallbackInfoReturnable<Boolean> result){
        if(source.is(DRAGON_BLAST))result.setReturnValue(false);
    }
}
