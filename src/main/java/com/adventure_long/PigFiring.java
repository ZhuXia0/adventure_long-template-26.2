package com.adventure_long;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class PigFiring {
	private PigFiring() { }

	public record Shot(boolean offHand) implements CustomPacketPayload {
		public static final Type<Shot> TYPE = new Type<>(Adventure_long.id("pig_shot"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Shot> CODEC =
			ByteBufCodecs.BOOL.map(Shot::new, Shot::offHand).cast();
		@Override public Type<Shot> type() { return TYPE; }
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Shot.TYPE, Shot.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Shot.TYPE, (shot, context) ->
			tryFire(context.player(), shot.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
	}

	static void tryFire(ServerPlayer player, InteractionHand hand) {
		if (!player.isAlive() || player.isSpectator() || GoatAbility.active(player)
			|| player.containerMenu != player.inventoryMenu || !TalismanConfig.pig.enabled()
			|| !TalismanContext.activeIs(player, TalismanItems.PIG_TALISMAN)) return;
		if (!player.getMainHandItem().is(TalismanItems.PIG_TALISMAN)
			&& !TalismanContext.bandolierHas(player, TalismanItems.PIG_TALISMAN)) return;
		TalismanAbilities.use("pig_talisman", new TalismanAbility.Context(player, hand, null));
	}
}
