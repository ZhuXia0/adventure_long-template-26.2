package com.adventure_long.mixin;

import com.adventure_long.GoatAbility;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class GoatInteractionMixin {
	@Shadow public ServerPlayer player;
	@Shadow private Vec3 awaitingPositionFromClient;
	@Shadow public abstract void ackBlockChangesUpTo(int sequence);

	private static final String ON_SERVER =
		"Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

	@Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$keepBodyStill(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
		if (awaitingPositionFromClient == null && GoatAbility.active(player)) ci.cancel();
	}

	@Inject(method = "handleUseItem", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$noItemUse(ServerboundUseItemPacket packet, CallbackInfo ci) {
		if (GoatAbility.active(player)) { ackBlockChangesUpTo(packet.getSequence()); ci.cancel(); }
	}

	@Inject(method = "handleUseItemOn", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$noBlockUse(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
		if (GoatAbility.active(player)) { ackBlockChangesUpTo(packet.getSequence()); ci.cancel(); }
	}

	@Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$noBlockActions(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
		if (GoatAbility.active(player) && packet.getSequence() >= 0) {
			ackBlockChangesUpTo(packet.getSequence());
			ci.cancel();
		}
	}

	@Inject(method = "handleAttack", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$noAttack(ServerboundAttackPacket packet, CallbackInfo ci) {
		if (GoatAbility.active(player)) ci.cancel();
	}

	@Inject(method = "handleInteract", at = @At(value = "INVOKE", target = ON_SERVER, shift = At.Shift.AFTER), cancellable = true)
	private void adventureLong$noEntityUse(ServerboundInteractPacket packet, CallbackInfo ci) {
		if (GoatAbility.active(player)) ci.cancel();
	}
}
