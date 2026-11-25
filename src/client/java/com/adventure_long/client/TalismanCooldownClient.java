package com.adventure_long.client;

import com.adventure_long.FormNetworking;
import com.adventure_long.TalismanItems;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class TalismanCooldownClient {
	private record Key(Identifier item, boolean alternate) { }
	private record Timer(long end, int ticks) { }
	private static final Map<Key, Timer> TIMERS = new HashMap<>();
	private static long tick;

	private TalismanCooldownClient() { }

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(FormNetworking.Cooldown.TYPE, (data, ctx) ->
			TIMERS.put(new Key(data.item(), data.alternate()), new Timer(tick + data.ticks(), data.ticks())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TIMERS.clear());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.isPaused()) return;
			tick++;
			TIMERS.values().removeIf(timer -> timer.end() <= tick);
		});
	}

	public static float fraction(ItemStack item, float partialTick) {
		if (TIMERS.isEmpty()) return 0;
		var client = Minecraft.getInstance();
		boolean alternate = item.is(TalismanItems.RABBIT_TALISMAN) && client.options.keyShift.isDown();
		var timer = TIMERS.get(new Key(BuiltInRegistries.ITEM.getKey(item.getItem()), alternate));
		return timer == null ? 0 : Math.max(0, (timer.end() - tick - partialTick) / timer.ticks());
	}
}
