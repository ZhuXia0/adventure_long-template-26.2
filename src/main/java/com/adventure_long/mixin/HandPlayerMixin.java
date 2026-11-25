
package com.adventure_long.mixin;

import com.adventure_long.HandAbilities;
import com.adventure_long.RoosterAbility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class HandPlayerMixin {
	@Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"))
	private void adventureLong$beforeDimensionChange(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
		ServerPlayer player = (ServerPlayer) (Object) this;
		if (!player.isRemoved() && transition.newLevel() != player.level()) HandAbilities.beforeDimensionChange(player);
	}

	@Inject(method = "setGameMode", at = @At("RETURN"))
	private void adventureLong$afterModeChange(GameType mode, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) HandAbilities.afterModeChange((ServerPlayer) (Object) this);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	private void adventureLong$saveOriginalFlight(ValueOutput out, CallbackInfo ci) {
		ServerPlayer player = (ServerPlayer) (Object) this;
		if (!RoosterAbility.ownsFlight(player)) return;
		var a = player.getAbilities().pack();
		out.discard("abilities");
		out.store("abilities", Abilities.Packed.CODEC,
			new Abilities.Packed(a.invulnerable(), false, false, a.instabuild(), a.mayBuild(), a.flyingSpeed(), a.walkingSpeed()));
	}
}
