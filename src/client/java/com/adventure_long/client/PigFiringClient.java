package com.adventure_long.client;

import com.adventure_long.PigFiring;
import com.adventure_long.TalismanItems;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.EntityHitResult;

public final class PigFiringClient {
	private static LocalPlayer lastPlayer;
	private static int lastRequest;

	private PigFiringClient() { }

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) lastPlayer = null;
			if (client.options.keyUse.isDown()) request(client);
		});
	}

	/** Handles a tap even when the key press and release fall within one client tick. */
	public static boolean request(Minecraft client) {
		var player = client.player;
		if (player == null || client.gui.screen() != null || client.isPaused() || !client.isWindowActive()
			|| !player.isAlive() || player.isSpectator() || player.isUsingItem() || GoatCamera.active()
			|| !ClientPlayNetworking.canSend(PigFiring.Shot.TYPE)) return false;
		// Let vanilla put the talisman into a regular or glowing item frame.
		if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof ItemFrame) return false;
		boolean main = player.getMainHandItem().is(TalismanItems.PIG_TALISMAN);
		boolean off = player.getMainHandItem().isEmpty() && player.getOffhandItem().is(TalismanItems.PIG_TALISMAN);
		if (!main && !off) return false;
		// Repeat at a steady input rate; the Pig Talisman has no cooldown.
		if (lastPlayer != player || player.tickCount - lastRequest >= 2) {
			lastPlayer = player;
			lastRequest = player.tickCount;
			ClientPlayNetworking.send(new PigFiring.Shot(off));
		}
		return true;
	}
}
