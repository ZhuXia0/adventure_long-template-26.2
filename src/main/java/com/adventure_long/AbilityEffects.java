package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class AbilityEffects {
	private AbilityEffects() { }
	public static final int LASER = 0, BLAST = 1, SNOW = 2, IRON = 3, SPRINT = 4, REWIND = 5, SNAKE_BREAK = 6, LIFT = 7;

	public record Effect(int kind, double sx, double sy, double sz, double ex, double ey, double ez)
		implements CustomPacketPayload {
		public static final Type<Effect> TYPE = new Type<>(Adventure_long.id("ability_effect"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.kind);
				buf.writeDouble(p.sx); buf.writeDouble(p.sy); buf.writeDouble(p.sz);
				buf.writeDouble(p.ex); buf.writeDouble(p.ey); buf.writeDouble(p.ez);
			},
			buf -> new Effect(buf.readUnsignedByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
				buf.readDouble(), buf.readDouble(), buf.readDouble()));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Effect.TYPE, Effect.CODEC);
	}

	public static void send(ServerLevel level, int kind, Vec3 start, Vec3 end) {
		Effect effect = new Effect(kind, start.x, start.y, start.z, end.x, end.y, end.z);
		for (var player : PlayerLookup.around(level, start, 80)) ServerPlayNetworking.send(player, effect);
	}
}
