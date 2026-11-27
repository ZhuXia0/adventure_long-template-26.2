package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** Right-click activation for the server-authoritative shoulder selection. */
public final class BandolierUseNetworking {
	private BandolierUseNetworking() { }
	public record Use() implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(Adventure_long.id("bandolier_use"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.unit(new Use());
		@Override public Type<Use> type() { return TYPE; }
	}
	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Use.TYPE, Use.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Use.TYPE, (payload, context) -> activate(context.player()));
	}
	static void activate(ServerPlayer player) {
		if (!TalismanContext.wearingBandolier(player) || player.containerMenu != player.inventoryMenu) return;
		var item = TalismanContext.selected(player);
		if (item == null || item != TalismanContext.active(player) || !TalismanContext.bandolierHas(player, item)
			|| item == TalismanItems.TIGER_TALISMAN || item == TalismanItems.PIG_TALISMAN
			|| !TalismanAbilities.hasActive(TalismanContext.id(item))) return;
		String id = TalismanContext.id(item);
		var hit = AbilityRay.cast(player, 6, false).block();
		TalismanAbilities.use(id, new TalismanAbility.Context(player, InteractionHand.MAIN_HAND, hit));
	}
}
