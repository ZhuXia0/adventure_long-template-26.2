package com.adventure_long.client;

import com.adventure_long.TalismanWorkbenchMenu;
import com.adventure_long.LudwigShieldItem;
import com.adventure_long.BandolierItem;
import com.adventure_long.Adventure_long;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class TalismanWorkbenchScreen extends AbstractContainerScreen<TalismanWorkbenchMenu> {
	private static final Identifier BACKGROUND = Adventure_long.id("textures/gui/talisman_workbench.png");
	private static final int BUTTON_Y = 54;
	private static final int BUTTON_HEIGHT = 13;
	private static final int BUTTON_WIDTH = 68;
	private static final int[] BUTTON_X = {17, 91};

	public TalismanWorkbenchScreen(TalismanWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
		inventoryLabelX = 8;
		inventoryLabelY = 72;
		titleLabelX = 8;
		titleLabelY = 6;
	}

	@Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, 176, 166, 176, 166);
		if (menu.mode() == 1) {
			// Erase the assembly-only input slot and right arrow baked into the background.
			g.fill(leftPos + 62, topPos + 24, leftPos + 133, topPos + 54, 0xFFAAA9A8);
			// The inactive talisman input is replaced by the second output slot.
			g.fill(leftPos + 97, topPos + 34, leftPos + 115, topPos + 52, 0xFF373737);
			g.fill(leftPos + 98, topPos + 35, leftPos + 114, topPos + 51, 0xFF8B8B8B);
			g.fill(leftPos + 99, topPos + 36, leftPos + 113, topPos + 37, 0xFFFFFFFF);
			g.fill(leftPos + 99, topPos + 36, leftPos + 100, topPos + 50, 0xFFFFFFFF);
			g.fill(leftPos + 100, topPos + 50, leftPos + 114, topPos + 51, 0xFF555555);
			g.fill(leftPos + 113, topPos + 37, leftPos + 114, topPos + 51, 0xFF555555);

			// One input branches to the nearby talisman slot and around it to the shield slot.
			int ink = 0xFF555555;
			g.fill(leftPos + 61, topPos + 42, leftPos + 96, topPos + 44, ink);
			g.fill(leftPos + 92, topPos + 39, leftPos + 97, topPos + 47, ink);
			g.fill(leftPos + 69, topPos + 26, leftPos + 71, topPos + 43, ink);
			g.fill(leftPos + 70, topPos + 26, leftPos + 126, topPos + 28, ink);
			g.fill(leftPos + 125, topPos + 27, leftPos + 127, topPos + 43, ink);
			g.fill(leftPos + 126, topPos + 42, leftPos + 132, topPos + 44, ink);
			g.fill(leftPos + 129, topPos + 39, leftPos + 134, topPos + 47, ink);
		}
		for (int mode = 0; mode < 2; mode++) {
			int x = BUTTON_X[mode];
			boolean selected = menu.mode() == mode;
			boolean hovered = mouseX >= leftPos + x && mouseX < leftPos + x + BUTTON_WIDTH
				&& mouseY >= topPos + BUTTON_Y && mouseY < topPos + BUTTON_Y + BUTTON_HEIGHT;
			int face = selected ? 0xFFB5A477 : (hovered ? 0xFFB0B0B0 : 0xFF969696);
			int edge = selected ? 0xFFFFFFFF : 0xFF555555;
			g.fill(leftPos + x, topPos + BUTTON_Y, leftPos + x + BUTTON_WIDTH, topPos + BUTTON_Y + BUTTON_HEIGHT, 0xFF555555);
			g.fill(leftPos + x + 1, topPos + BUTTON_Y + 1, leftPos + x + BUTTON_WIDTH - 1, topPos + BUTTON_Y + BUTTON_HEIGHT - 1, face);
			g.fill(leftPos + x + 1, topPos + BUTTON_Y + 1, leftPos + x + BUTTON_WIDTH - 1, topPos + BUTTON_Y + 2, edge);
			g.fill(leftPos + x + 1, topPos + BUTTON_Y + 1, leftPos + x + 2, topPos + BUTTON_Y + BUTTON_HEIGHT - 1, edge);
		}
		if (menu.mode() == 0) {
			g.fill(leftPos + 105, topPos + 41, leftPos + 120, topPos + 43, 0xFF555555);
			g.fill(leftPos + 116, topPos + 38, leftPos + 121, topPos + 46, 0xFF555555);
			g.fill(leftPos + 120, topPos + 39, leftPos + 124, topPos + 45, 0xFF555555);
		}
	}

	@Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
		g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
		for (int mode = 0; mode < 2; mode++) {
			var label = Component.translatable(mode == 0
				? "gui.adventure_long.workbench_assemble" : "gui.adventure_long.workbench_disassemble");
			int x = BUTTON_X[mode];
			g.text(font, label, x + (BUTTON_WIDTH - font.width(label)) / 2, 57, 0xFF404040, false);
		}
		int reason = menu.status();
		if (reason != 0) g.text(font, Component.translatable("gui.adventure_long.workbench_reject_" + reason), 8, 18, 0xFFFF7777, false);
	}

	@Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (event.y() >= topPos + BUTTON_Y && event.y() < topPos + BUTTON_Y + BUTTON_HEIGHT) {
			for (int mode = 0; mode < 2; mode++) {
				int x = BUTTON_X[mode];
				if (event.x() >= leftPos + x && event.x() < leftPos + x + BUTTON_WIDTH) {
					if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode);
					return true;
				}
			}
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
				: i == 0 && menu.mode() == 0 && carried.get(com.adventure_long.ShieldComponents.BOUND_TALISMAN) != null
					&& !menu.getSlot(1).getItem().isEmpty() ? 3
			: i == 1 && menu.mode() == 0 && !LudwigShieldItem.ALLOWED_TALISMANS.contains(carried.getItem()) ? 4
			: i == 0 && menu.mode() == 1 && carried.get(com.adventure_long.ShieldComponents.BOUND_TALISMAN) == null ? 5 : 0;
			if (reason != 0) g.setComponentTooltipForNextFrame(font,
				java.util.List.of(Component.translatable("gui.adventure_long.workbench_reject_" + reason)), mouseX, mouseY);
			return;
		}
	}
}
