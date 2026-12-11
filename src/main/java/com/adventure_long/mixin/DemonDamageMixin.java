package com.adventure_long.mixin;

import com.adventure_long.BossRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class DemonDamageMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float adventureLong$scaleDemonDamage(float amount, ServerLevel level, DamageSource source) {
        return BossRules.scaleDamage((LivingEntity) (Object) this, source, amount);
    }
}
