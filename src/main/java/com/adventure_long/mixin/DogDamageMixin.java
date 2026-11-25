package com.adventure_long.mixin;

import com.adventure_long.DogAbility;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class DogDamageMixin {
	@WrapOperation(method = "actuallyHurt",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setHealth(F)V"))
	private void adventureLong$preserveHalfHeart(Player player, float health, Operation<Void> original,
		ServerLevel level, DamageSource source, float amount) {
		original.call(player, player instanceof ServerPlayer server ? DogAbility.limit(server, source, health) : health);
	}
}
