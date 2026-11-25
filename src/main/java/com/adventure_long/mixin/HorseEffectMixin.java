package com.adventure_long.mixin;

import com.adventure_long.HorseAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class HorseEffectMixin {
	@Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
	private void adventureLong$rejectHarmfulEffect(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player && HorseAbility.blocks(player, effect))
			cir.setReturnValue(false);
	}

	@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
	static abstract class Instant {
		@Inject(method = "applyInstantaneousEffect", at = @At("HEAD"), cancellable = true)
		private void adventureLong$rejectInstantHarm(ServerLevel level, Entity directSource, Entity attacker,
			LivingEntity target, int amplifier, double proximity, CallbackInfo ci) {
			if (target instanceof ServerPlayer player && HorseAbility.blocks(player, (MobEffect) (Object) this))
				ci.cancel();
		}
	}
}
