package com.adventure_long.mixin;

import com.adventure_long.TalismanConfig;
import com.adventure_long.TalismanHunt;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.block.entity.vault.VaultSharedData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

final class TalismanHuntMixins {
	private TalismanHuntMixins() { }

	@Mixin(LootTable.class)
	static abstract class Chest {
		@Inject(method = "fill", at = @At("RETURN"))
		private void adventureLong$chest(Container container, LootParams params, long seed, CallbackInfo ci) {
			TalismanHunt.chest((LootTable) (Object) this, container, params);
		}
	}

	@Mixin(targets = "net.minecraft.world.level.block.entity.vault.VaultBlockEntity$Server")
	static abstract class Vault {
		@Inject(method = "tryInsertKey", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/vault/VaultServerData;addToRewardedPlayers(Lnet/minecraft/world/entity/player/Player;)V",
			shift = At.Shift.AFTER))
		private static void adventureLong$vault(ServerLevel level, BlockPos pos, BlockState state, VaultConfig config,
			VaultServerData data, VaultSharedData shared, Player player, ItemStack key, CallbackInfo ci) {
			if (player instanceof ServerPlayer server) TalismanHunt.vault(level, pos, config.lootTable(), server);
		}
	}

	@Mixin(EnderDragonFight.class)
	static abstract class Dragon {
		@Shadow @Final private ServerLevel level;
		@Shadow @Final private BlockPos origin;
		@Shadow public abstract java.util.UUID dragonUUID();
		@Shadow public abstract boolean hasPreviouslyKilledDragon();

		@WrapMethod(method = "setDragonKilled")
		private void adventureLong$firstDragon(EnderDragon dragon, Operation<Void> original) {
			boolean tracked = dragon.getUUID().equals(dragonUUID());
			boolean first = !hasPreviouslyKilledDragon();
			original.call(dragon);
			if (!tracked) return;
			// Drop outside the exit portal so the item cannot immediately enter it.
			var pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, EndPodiumFeature.getLocation(origin).east(5));
			TalismanHunt.dragon(level, first, Vec3.atBottomCenterOf(pos));
		}
	}

	@Mixin(ItemEntity.class)
	static abstract class DropProtection {
		@Shadow public abstract ItemStack getItem();
		@Shadow private int age;

		@Inject(method = "playerTouch", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;onItemPickup(Lnet/minecraft/world/entity/item/ItemEntity;)V",
			shift = At.Shift.AFTER))
		private void adventureLong$found(Player player, CallbackInfo ci) {
			if (player instanceof ServerPlayer server) TalismanHunt.pickedUp(server, (ItemEntity) (Object) this);
		}

		private boolean adventureLong$protected() {
			return TalismanConfig.talismanItemImmune && TalismanHunt.isTalisman(getItem());
		}

		@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V", ordinal = 1))
		private void adventureLong$lifetime(ItemEntity item, Operation<Void> original) {
			if (adventureLong$protected()) age = 0;
			else original.call(item);
		}

		@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
		private void adventureLong$fire(CallbackInfoReturnable<Boolean> cir) {
			if (adventureLong$protected()) cir.setReturnValue(true);
		}

		@Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
		private void adventureLong$explosion(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
			if (adventureLong$protected()) cir.setReturnValue(true);
		}

		@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
		private void adventureLong$hazards(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
			if (adventureLong$protected() && (source.is(DamageTypeTags.IS_FIRE)
				|| source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.CACTUS))) cir.setReturnValue(false);
		}
	}
}
