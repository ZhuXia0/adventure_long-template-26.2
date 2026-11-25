
package com.adventure_long.mixin;

import com.adventure_long.SnakeAbility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class SnakeEffectMixin {
	@Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
	private void adventureLong$preserveExternalEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player && effect.getEffect().equals(MobEffects.INVISIBILITY)
			&& !SnakeAbility.ownsEffect(player, effect) && player.canBeAffected(effect)) SnakeAbility.yieldToExternalEffect(player);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	private void adventureLong$omitTalismanInvisibility(ValueOutput out, CallbackInfo ci) {
		if (!((Object) this instanceof ServerPlayer player)
			|| !SnakeAbility.ownsEffect(player, player.getEffect(MobEffects.INVISIBILITY))) return;
		var effects = player.getActiveEffects().stream().filter(effect -> !SnakeAbility.ownsEffect(player, effect)).toList();
		out.discard("active_effects");
		if (!effects.isEmpty()) out.store("active_effects", MobEffectInstance.CODEC.listOf(), effects);
	}
}
