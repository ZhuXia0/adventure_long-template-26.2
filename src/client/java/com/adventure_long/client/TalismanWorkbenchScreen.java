package com.adventure_long.client;

import com.adventure_long.TalismanWorkbenchMenu;
import com.adventure_long.LudwigShieldItem;
import com.adventure_long.BandolierItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class TalismanWorkbenchScreen extends AbstractContainerScreen<TalismanWorkbenchMenu> {
	public TalismanWorkbenchScreen(TalismanWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
		inventoryLabelX = 8;
		inventoryLabelY = 72;
	}

	@Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(leftPos, topPos, leftPos + 176, topPos + 166, 0xFFBDAE89);
		g.fill(leftPos + 4, topPos + 17, leftPos + 172, topPos + 68, 0xFF514330);
		g.fill(leftPos + 4, topPos + 68, leftPos + 172, topPos + 163, 0xFF75644D);
		for (int i = 0; i < 3; i++) {
			var slot = menu.getSlot(i);
			g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFFD4AA49);
			g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF30303A);
		}
		g.fill(leftPos + 105, topPos + 39, leftPos + 124, topPos + 44, 0xFFE9BC4A);
		g.fill(leftPos + 17, topPos + 54, leftPos + 74, topPos + 67, 0xFFAA7E31);
	}

	@Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.text(font, title, 8, 6, 0xFF282014, false);
		g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFF3DBA0, false);
		g.text(font, Component.translatable("gui.adventure_long.workbench_disassemble"), 20, 56, 0xFFFFFFFF, false);
		int reason = menu.status();
		if (reason != 0) g.text(font, Component.translatable("gui.adventure_long.workbench_reject_" + reason), 8, 18, 0xFFFF7777, false);
	}

	@Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (event.x() >= leftPos + 17 && event.x() < leftPos + 74
			&& event.y() >= topPos + 54 && event.y() < topPos + 67) {
			if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		super.extractTooltip(g, mouseX, mouseY);
		var carried = menu.getCarried();
		if (carried.isEmpty()) return;
		for (int i = 0; i < 2; i++) {
			var slot = menu.getSlot(i);
			if (mouseX < leftPos + slot.x || mouseX >= leftPos + slot.x + 16
				|| mouseY < topPos + slot.y || mouseY >= topPos + slot.y + 16) continue;
			int reason = i == 0 && !carried.is(LudwigShieldItem.ITEM) ? 1
				: i == 1 && !carried.is(BandolierItem.TALISMANS) ? 2
				: i == 0 && carried.get(com.adventure_long.ShieldComponents.BOUND_TALISMAN) != null
					&& !menu.getSlot(1).getItem().isEmpty() ? 3
				: i == 1 && !LudwigShieldItem.ALLOWED_TALISMANS.contains(carried.getItem()) ? 4 : 0;
			if (reason != 0) g.setComponentTooltipForNextFrame(font,
				java.util.List.of(Component.translatable("gui.adventure_long.workbench_reject_" + reason)), mouseX, mouseY);
			return;
		}
	}
}
