
package com.adventure_long.client.mixin;

import com.adventure_long.SnakeAbility;
import com.adventure_long.client.SnakeRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class SnakeRenderMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void adventureLong$extractHidden(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		((SnakeRenderState) state).adventureLong$setHidden(SnakeAbility.hidesEquipment(entity));
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("HEAD"), cancellable = true)
	private void adventureLong$skipModelAndLayers(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
		CameraRenderState camera, CallbackInfo ci) {
		if (((SnakeRenderState) state).adventureLong$isHidden()) ci.cancel();
	}

	@Mixin(ItemInHandRenderer.class)
	static abstract class Hands {
		@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
		private void adventureLong$skipFirstPerson(float partialTick, PoseStack pose, SubmitNodeCollector collector,
			LocalPlayer player, int light, CallbackInfo ci) {
			if (SnakeAbility.hidesEquipment(player)) ci.cancel();
		}
	}
}
