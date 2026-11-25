package com.adventure_long.client;

import com.adventure_long.FormNetworking;
import com.adventure_long.TalismanItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class GoatCamera {
	private static final double RANGE = 96;
	private static LocalPlayer body;
	private static Vec3 previousPosition, position;
	private static float yaw, pitch;
	private static Vec2 movement = Vec2.ZERO;
	private static boolean useArmed;
	private static KeyMapping exit;

	private GoatCamera() { }

	public static void register(KeyMapping.Category category) {
		exit = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.adventure_long.return_to_body",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
		ClientPlayNetworking.registerGlobalReceiver(FormNetworking.View.TYPE, (view, context) ->
			context.client().execute(() -> {
				if (view.active()) start(context.client());
				else stop(context.client());
			}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stop(client));
		ClientTickEvents.END_CLIENT_TICK.register(GoatCamera::tick);
	}

	public static boolean active() { return body != null; }
	public static boolean controls(Object entity) { return active() && entity == body; }
	public static Vec3 position(float partialTick) { return previousPosition.lerp(position, partialTick); }
	public static float yaw() { return yaw; }
	public static float pitch() { return pitch; }
	public static void movement(Vec2 input) { movement = input; }

	private static boolean holds(LocalPlayer player) {
		return player != null && (player.getMainHandItem().is(TalismanItems.GOAT_TALISMAN)
			|| player.getOffhandItem().is(TalismanItems.GOAT_TALISMAN));
	}

	private static void start(Minecraft client) {
		if (active() || client.level == null || client.player == null) return;
		if (!holds(client.player)) {
			ClientPlayNetworking.send(new FormNetworking.Exit());
			return;
		}
		body = client.player;
		previousPosition = position = body.getEyePosition();
		yaw = body.getYRot();
		pitch = body.getXRot();
		movement = Vec2.ZERO;
		useArmed = !client.options.keyUse.isDown();
		while (client.options.keyUse.consumeClick()) { }
		client.gui.hud.setOverlayMessage(Component.translatable("message.adventure_long.goat_view",
			client.options.keyUse.getTranslatedKeyMessage(), exit.getTranslatedKeyMessage()), true);
	}

	private static void stop(Minecraft client) {
		if (!active()) return;
		body = null;
		movement = Vec2.ZERO;
	}

	public static void turn(double x, double y) {
		if (!active()) return;
		yaw = Mth.wrapDegrees(yaw + (float) (x * 0.15));
		pitch = Mth.clamp(pitch + (float) (y * 0.15), -90, 90);
	}

	public static void drainBodyKeys(Minecraft client) {
		if (!active()) return;
		for (var key : client.options.keyMappings)
			if (key != exit && key != client.options.keyUse) while (key.consumeClick()) { }
	}

	private static void tick(Minecraft client) {
		boolean leave = false;
		while (exit.consumeClick()) leave = true;
		if (!active()) return;
		if (client.player != body || !body.isAlive() || !holds(body) || client.level != body.level()
			|| client.getCameraEntity() != body) {
			stop(client);
			return;
		}
		var o = client.options;
		boolean use = false;
		while (o.keyUse.consumeClick()) use = true;
		if (leave || (useArmed && use)) {
			ClientPlayNetworking.send(new FormNetworking.Exit());
			// Let the return click finish before vanilla can use the item again.
			stop(client);
			o.keyUse.setDown(false);
			return;
		}
		if (!o.keyUse.isDown()) useArmed = true;
		previousPosition = position;
		if (client.gui.screen() != null) return;
		double vertical = (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
		var step = new Vec3(movement.x, vertical, movement.y).normalize()
			.yRot(-yaw * Mth.DEG_TO_RAD).scale(o.keySprint.isDown() ? 1.5 : 0.6);
		var next = position.add(step);
		double y = Mth.clamp(next.y, client.level.getMinY(), client.level.getMaxY() + 32);
		if (next.distanceToSqr(body.position()) <= RANGE * RANGE
			&& client.level.hasChunkAt(BlockPos.containing(next.x, y, next.z))) position = new Vec3(next.x, y, next.z);
	}
}
