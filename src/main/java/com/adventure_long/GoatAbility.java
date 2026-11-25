package com.adventure_long;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public final class GoatAbility implements TalismanAbility {
	private static final Set<ServerPlayer> ACTIVE = Collections.newSetFromMap(new IdentityHashMap<>());
	@Override public Mode mode() { return Mode.ACTIVE; }

	public static boolean active(ServerPlayer player) { return ACTIVE.contains(player); }

	@Override public InteractionResult onUse(Context context) {
		var player = context.player();
		if (!HandAbilities.Held.GOAT.heldBy(player)) return InteractionResult.PASS;
		if (active(player)) {
			stop(player);
		} else {
			if (!player.onGround() || player.isPassenger() || player.isVehicle() || player.getAbilities().flying
				|| player.isSleeping() || player.isInWater() || player.containerMenu != player.inventoryMenu) {
				HandAbilities.message(player, "goat_ground");
				return InteractionResult.FAIL;
			}
			player.stopUsingItem();
			player.setSprinting(false);
			ACTIVE.add(player);
			ServerPlayNetworking.send(player, new FormNetworking.View(true));
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override public void onLose(ServerPlayer player) { stop(player); }

	static void tick(ServerPlayer player) {
		if (active(player) && (!HandAbilities.Held.GOAT.heldBy(player) || !player.onGround()
			|| player.isPassenger() || player.isSleeping() || player.isInWater()
			|| player.level().noBlockCollision(player, player.getBoundingBox().move(0, -0.08, 0)))) stop(player);
	}

	public static void stop(ServerPlayer player) {
		if (ACTIVE.remove(player) && !player.hasDisconnected())
			ServerPlayNetworking.send(player, new FormNetworking.View(false));
	}
}
