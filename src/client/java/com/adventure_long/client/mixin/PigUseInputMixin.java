package com.adventure_long.client.mixin;

import com.adventure_long.client.PigFiringClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PigUseInputMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void adventureLong$pigTap(CallbackInfo ci) {
		if (PigFiringClient.request((Minecraft) (Object) this)) ci.cancel();
	}
}
