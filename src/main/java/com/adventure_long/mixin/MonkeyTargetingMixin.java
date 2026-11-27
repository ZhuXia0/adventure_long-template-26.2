package com.adventure_long.mixin;

import com.adventure_long.MonkeyAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every {@code NearestAttackableTargetGoal}, {@code HurtByTargetGoal} and sensing lookup funnels through
 * {@link TargetingConditions#test}. Filtering here means a player wearing the shape of a creature is not
 * seen as a valid target by that creature, without touching individual mob goals.
 */
@Mixin(TargetingConditions.class)
abstract class MonkeyTargetingMixin {
	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void adventureLong$skipSameFormTarget(ServerLevel level, LivingEntity attacker, LivingEntity target,
		CallbackInfoReturnable<Boolean> cir) {
		if (attacker != null && target instanceof Player player && MonkeyAbility.wearsFormOf(player, attacker)) {
			cir.setReturnValue(false);
		}
	}
}
