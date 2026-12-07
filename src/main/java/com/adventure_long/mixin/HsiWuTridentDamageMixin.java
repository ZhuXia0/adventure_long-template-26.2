package com.adventure_long.mixin;

import com.adventure_long.HsiWuEntity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ThrownTrident.class)
abstract class HsiWuTridentDamageMixin {
    @ModifyConstant(method = "onHitEntity", constant = @Constant(floatValue = 8))
    private float adventureLong$bossTridentDamage(float vanilla) {
        return ((ThrownTrident) (Object) this).getOwner() instanceof HsiWuEntity ? 10 : vanilla;
    }
}
