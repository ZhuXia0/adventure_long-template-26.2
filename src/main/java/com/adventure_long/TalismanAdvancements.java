package com.adventure_long;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

/** Awards each discovery when a talisman first appears in a player's inventory. */
final class TalismanAdvancements {
	private TalismanAdvancements() { }

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			var advancements = server.getAdvancements();
			var root = advancements.get(Adventure_long.id("talismans/root"));
			if (root == null) return;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				var inventory = player.getInventory();
				for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
					var stack = inventory.getItem(slot);
					if (stack.isEmpty() || !TalismanHunt.isTalisman(stack)) continue;
					var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
					var child = advancements.get(Adventure_long.id("talismans/" + id.getPath()));
					if (child == null || player.getAdvancements().getOrStartProgress(child).isDone()) continue;
					player.getAdvancements().award(root, "found");
					player.getAdvancements().award(child, "found");
				}
			}
		});
	}
}
