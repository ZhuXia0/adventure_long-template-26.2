package com.adventure_long.client.mixin;

import com.adventure_long.BandolierSelectionNetworking;
import com.adventure_long.client.Adventure_longClient;
import com.adventure_long.client.BandolierHud;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class TalismanSelectionMixin {
	@Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
	private void adventureLong$selectWithScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (!Adventure_longClient.selecting() || vertical == 0 || !ClientPlayNetworking.canSend(BandolierSelectionNetworking.Move.TYPE)) return;
		int direction = vertical > 0 ? -1 : 1;
		BandolierHud.scroll(direction);
		ClientPlayNetworking.send(new BandolierSelectionNetworking.Move(direction));
		ci.cancel();
	}
}
