package com.adventure_long;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EquipmentSlot;

public final class BandolierNetworking {
	private BandolierNetworking() { }

	public record OpenRequest() implements CustomPacketPayload {
		public static final Type<OpenRequest> TYPE = new Type<>(Adventure_long.id("open_bandolier"));
		public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, OpenRequest> CODEC = StreamCodec.unit(new OpenRequest());
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(OpenRequest.TYPE, OpenRequest.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenRequest.TYPE, (payload, context) -> {
			var player = context.player();
			if (!GoatAbility.active(player) && player.getItemBySlot(EquipmentSlot.CHEST).is(BandolierItem.ITEM)) {
				player.openMenu(BandolierMenu.provider(player));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (var player : server.getPlayerList().getPlayers()) {
				for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
					var stack = player.getInventory().getItem(slot);
					if (!stack.is(BandolierItem.ITEM)) continue;
					var contents = BandolierItem.contents(stack);
					if (BandolierItem.relockIfNeeded(contents, player)) {
						BandolierItem.save(stack, contents);
						player.getInventory().setChanged();
						if (player.containerMenu instanceof BandolierMenu) player.closeContainer();
					}
				}
				if (player.containerMenu instanceof BandolierMenu menu && !menu.stillValid(player)) player.closeContainer();
			}
		});
	}
}
