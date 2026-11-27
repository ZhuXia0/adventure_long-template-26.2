package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-authoritative shoulder-bag selection. */
public final class BandolierSelectionNetworking {
	private BandolierSelectionNetworking() { }
	public record Move(int direction) implements CustomPacketPayload {
		public static final Type<Move> TYPE = new Type<>(Adventure_long.id("bandolier_selection"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Move> CODEC =
			ByteBufCodecs.VAR_INT.map(Move::new, Move::direction).cast();
		@Override public Type<Move> type() { return TYPE; }
	}
	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Move.TYPE, Move.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Move.TYPE, (payload, context) -> {
			int step = Integer.signum(payload.direction());
			if (step != 0) TalismanContext.moveSelection(context.player(), step);
		});
	}
}
