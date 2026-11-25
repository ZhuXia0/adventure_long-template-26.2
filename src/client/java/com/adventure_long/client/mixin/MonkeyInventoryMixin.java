package com.adventure_long.client.mixin;

import com.adventure_long.client.MonkeyFormClient;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(InventoryScreen.class)
abstract class MonkeyInventoryMixin {
	@WrapMethod(method = "extractEntityInInventoryFollowsMouse")
	private static void adventureLong$previewForm(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1,
		int scale, float offset, float mouseX, float mouseY, LivingEntity player, Operation<Void> original) {
		var model = MonkeyFormClient.inventoryModel(player);
		int adjusted = model == player ? scale : Math.max(1, Math.min(scale * 2,
			Math.round(scale * 1.8f / Math.max(model.getBbWidth(), model.getBbHeight()))));
		original.call(graphics, x0, y0, x1, y1, adjusted, offset, mouseX, mouseY, model);
	}
}
