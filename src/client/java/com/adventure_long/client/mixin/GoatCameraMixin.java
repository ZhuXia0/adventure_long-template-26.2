package com.adventure_long.client.mixin;

import com.adventure_long.client.GoatCamera;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class GoatCameraMixin {
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void adventureLong$turnCamera(LocalPlayer player, double x, double y, Operation<Void> original) {
		if (GoatCamera.active()) GoatCamera.turn(x, y);
		else original.call(player, x, y);
	}

	@Mixin(KeyboardInput.class)
	static abstract class Keyboard extends ClientInput {
		@Inject(method = "tick", at = @At("TAIL"))
		private void adventureLong$noBodyInput(CallbackInfo ci) {
			if (GoatCamera.active()) {
				GoatCamera.movement(moveVector);
				keyPresses = Input.EMPTY;
				moveVector = Vec2.ZERO;
			}
		}
	}

	@Mixin(Camera.class)
	static abstract class View {
		@Shadow private Entity entity;
		@Shadow private boolean detached;
		@Shadow protected abstract void setRotation(float yaw, float pitch);
		@Shadow protected abstract void setPosition(Vec3 position);

		@Inject(method = "alignWithEntity", at = @At("HEAD"), cancellable = true)
		private void adventureLong$alignSpirit(float partialTick, CallbackInfo ci) {
			if (!GoatCamera.controls(entity)) return;
			setRotation(GoatCamera.yaw(), GoatCamera.pitch());
			setPosition(GoatCamera.position(partialTick));
			detached = true;
			ci.cancel();
		}

		@Inject(method = "extractRenderState", at = @At("RETURN"))
		private void adventureLong$noBodyBobbing(CameraRenderState state, float partialTick, CallbackInfo ci) {
			if (GoatCamera.controls(entity)) state.entityRenderState.isPlayer = false;
		}
	}

	@Mixin(Minecraft.class)
	static abstract class Game {
		@Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
		private void adventureLong$noWorldInput(CallbackInfo ci) {
			if (GoatCamera.active()) {
				GoatCamera.drainBodyKeys((Minecraft) (Object) this);
				ci.cancel();
			}
		}
	}

	@Mixin(ItemInHandRenderer.class)
	static abstract class Hands {
		@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
		private void adventureLong$noCameraHands(float partialTick, PoseStack pose, SubmitNodeCollector collector,
			LocalPlayer player, int light, CallbackInfo ci) {
			if (GoatCamera.active()) ci.cancel();
		}
	}
}
