package com.adventure_long.client.mixin;

import com.adventure_long.client.TalismanCooldownClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
abstract class TalismanCooldownMixin {
	@WrapOperation(method = "itemCooldown", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/ItemCooldowns;getCooldownPercent(Lnet/minecraft/world/item/ItemStack;F)F"))
	private float adventureLong$showAbilityCooldown(ItemCooldowns cooldowns, ItemStack item, float partialTick, Operation<Float> original) {
		return Math.max(original.call(cooldowns, item, partialTick), TalismanCooldownClient.fraction(item, partialTick));
	}
}
