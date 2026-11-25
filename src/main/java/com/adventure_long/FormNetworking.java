package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class FormNetworking {
	private FormNetworking() { }

	public record View(boolean active) implements CustomPacketPayload {
		public static final Type<View> TYPE = new Type<>(Adventure_long.id("goat_view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC =
			ByteBufCodecs.BOOL.map(View::new, View::active).cast();
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
	public record Exit() implements CustomPacketPayload {
		public static final Type<Exit> TYPE = new Type<>(Adventure_long.id("goat_exit"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Exit> CODEC = StreamCodec.unit(new Exit());
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
	public record Open() implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(Adventure_long.id("monkey_open"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
	public record Choose(Identifier id) implements CustomPacketPayload {
		public static final Type<Choose> TYPE = new Type<>(Adventure_long.id("monkey_choose"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC =
			Identifier.STREAM_CODEC.map(Choose::new, Choose::id).cast();
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
	public record Cooldown(Identifier item, boolean alternate, int ticks) implements CustomPacketPayload {
		public static final Type<Cooldown> TYPE = new Type<>(Adventure_long.id("talisman_cooldown"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Cooldown> CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, Cooldown::item, ByteBufCodecs.BOOL, Cooldown::alternate,
			ByteBufCodecs.VAR_INT, Cooldown::ticks, Cooldown::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	static void showCooldown(net.minecraft.server.level.ServerPlayer player, String item, boolean alternate, int ticks) {
		if (ticks > 0 && ServerPlayNetworking.canSend(player, Cooldown.TYPE))
			ServerPlayNetworking.send(player, new Cooldown(Adventure_long.id(item), alternate, ticks));
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(View.TYPE, View.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Cooldown.TYPE, Cooldown.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Exit.TYPE, Exit.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Choose.TYPE, Choose.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Exit.TYPE, (p, ctx) ->
			HandAbilities.guard(HandAbilities.Held.GOAT, () -> GoatAbility.stop(ctx.player())));
		ServerPlayNetworking.registerGlobalReceiver(Choose.TYPE, (p, ctx) ->
			HandAbilities.guard(HandAbilities.Held.MONKEY, () -> MonkeyAbility.select(ctx.player(), p.id())));
	}
}
