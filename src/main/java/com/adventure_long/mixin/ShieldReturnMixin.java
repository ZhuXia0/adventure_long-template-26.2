package com.adventure_long.mixin;

import com.adventure_long.LudwigShieldItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

public final class ShieldReturnMixin {
	private ShieldReturnMixin() { }

	@Mixin(ItemStack.class)
	public static abstract class Break {
		@WrapOperation(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;applyDamage(ILnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"))
		private void adventureLong$returnOnBreak(ItemStack stack, int nextDamage, ServerPlayer player,
			Consumer<Item> broken, Operation<Void> original, int amount, ServerLevel level,
			ServerPlayer owner, Consumer<Item> callback) {
			if (nextDamage >= stack.getMaxDamage())
				LudwigShieldItem.release(stack, level, owner == null
					? net.minecraft.world.phys.Vec3.atCenterOf(level.getRespawnData().pos()) : owner.position());
			original.call(stack, nextDamage, player, broken);
		}
	}

	@Mixin(ItemEntity.class)
	public static abstract class Expire {
		@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V", ordinal = 1))
		private void adventureLong$returnOnExpire(ItemEntity entity, Operation<Void> original) {
			if (entity.level() instanceof ServerLevel level)
				LudwigShieldItem.release(entity.getItem(), level, entity.position());
			original.call(entity);
		}
	}
}
