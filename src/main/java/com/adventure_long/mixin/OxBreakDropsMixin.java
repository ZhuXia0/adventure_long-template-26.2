
package com.adventure_long.mixin;

import com.adventure_long.OxAbility;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class OxBreakDropsMixin {
	@Shadow @Final protected ServerPlayer player;
	@Shadow protected ServerLevel level;

	@WrapMethod(method = "destroyBlock")
	private boolean adventureLong$scopeDrops(BlockPos pos, Operation<Boolean> original) {
		return OxAbility.duringBreak(player, level, pos, () -> original.call(pos));
	}

	@Mixin(Block.class)
	static abstract class Loot {
		@Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("HEAD"), cancellable = true)
		private static void adventureLong$skipLootAndXp(BlockState state, Level level, BlockPos pos, BlockEntity blockEntity,
			Entity breaker, ItemStack tool, CallbackInfo ci) {
			if (blockEntity == null && !state.hasBlockEntity() && level instanceof ServerLevel server
				&& OxAbility.suppressesLoot(server, pos)) ci.cancel();
		}
	}

	@Mixin(ServerLevel.class)
	static abstract class Spawn {
		@Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
		private void adventureLong$skipBreakOutput(Entity entity, CallbackInfoReturnable<Boolean> cir) {
			if ((entity instanceof ItemEntity || entity instanceof ExperienceOrb)
				&& OxAbility.suppressesSpawn((ServerLevel) (Object) this, entity.position())) cir.setReturnValue(false);
		}
	}
}
