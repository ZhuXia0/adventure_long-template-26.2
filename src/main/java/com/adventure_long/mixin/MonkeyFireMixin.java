package com.adventure_long.mixin;

import com.adventure_long.MonkeyAbility;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class MonkeyFireMixin {
	@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
	private void adventureLong$fireproof(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && MonkeyAbility.fireproof(player)) cir.setReturnValue(true);
	}
}
