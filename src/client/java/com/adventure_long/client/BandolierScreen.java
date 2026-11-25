package com.adventure_long.client;

import com.adventure_long.BandolierMenu;
import com.adventure_long.Adventure_long;
import com.adventure_long.TalismanHunt;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public final class BandolierScreen extends AbstractContainerScreen<BandolierMenu> {
	private static final Identifier[] SLOT_FRAMES = {
		Adventure_long.id("textures/gui/bandolier_slot_0.png"),
		Adventure_long.id("textures/gui/bandolier_slot_1.png"),
		Adventure_long.id("textures/gui/bandolier_slot_2.png"),
		Adventure_long.id("textures/gui/bandolier_slot_3.png")
	};
	private boolean previousUnlock;
	private int animationTick = 24;

	public BandolierScreen(BandolierMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 187);
		inventoryLabelX = 8;
		inventoryLabelY = 93;
		titleLabelX = 8;
		titleLabelY = 6;
		previousUnlock = menu.unlocked();
	}

	@Override protected void containerTick() {
		super.containerTick();
		if (menu.unlocked() != previousUnlock) {
			previousUnlock = menu.unlocked();
			animationTick = 0;
		}
		if (animationTick < 24) animationTick++;
		menu.setClientAnimationComplete(animationTick >= 24);
	}

	@Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(leftPos, topPos, leftPos + 176, topPos + 187, 0xFFBDAE89);
		g.fill(leftPos + 4, topPos + 18, leftPos + 172, topPos + 84, 0xFF665437);
		g.fill(leftPos + 4, topPos + 89, leftPos + 172, topPos + 184, 0xFF74644E);
		for (int i = 0; i < 48; i++) {
			int x = i < 12 ? menu.getSlot(i).x : 8 + ((i - 12) % 9) * 18;
			int y = i < 12 ? menu.getSlot(i).y : (i < 39 ? 105 + ((i - 12) / 9) * 18 : 163);
			int color = 0xFF252934;
			if (i >= 4 && i < 12) {
				int step = menu.unlocked() ? i - 4 : 11 - i;
				boolean visuallyOpen = animationTick >= (step + 1) * 3;
				color = menu.unlocked() && visuallyOpen ? 0xFFD6A949 : 0xFF555762;
			}
			g.fill(leftPos + x - 1, topPos + y - 1, leftPos + x + 17, topPos + y + 17, color);
			g.fill(leftPos + x + 1, topPos + y + 1, leftPos + x + 15, topPos + y + 15, 0xFF303845);
			if (i >= 4 && i < 12) {
				int step = menu.unlocked() ? i - 4 : 11 - i;
				int phase = Math.max(0, Math.min(3, animationTick - step * 3));
				int frame = menu.unlocked() ? phase : 3 - phase;
				g.blit(RenderPipelines.GUI_TEXTURED, SLOT_FRAMES[frame], leftPos + x, topPos + y,
					0, 0, 16, 16, 16, 16);
			}
		}
	}

	@Override protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.text(font, title, titleLabelX, titleLabelY, 0xFF281A0C, false);
		g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFF3DBA0, false);
		for (int i = 0; i < 12; i++) {
			if (menu.getSlot(i).hasItem()) continue;
			g.text(font, String.format("%02d", i + 1), menu.getSlot(i).x + 2, menu.getSlot(i).y + 4, 0xFF8994A6, false);
		}
		if (!menu.unlocked() && mouseX >= leftPos + 25 && mouseX <= leftPos + 168
			&& mouseY >= topPos + 56 && mouseY <= topPos + 74) {
			g.text(font, Component.translatable("tooltip.adventure_long.locked_slot"), 8, 78, 0xFFF7D684, false);
		}
	}

	@Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		super.extractTooltip(g, mouseX, mouseY);
		if (!menu.showsClues() || !menu.getCarried().isEmpty()) return;
		var nodes = TalismanHunt.Node.values();
		for (int i = 0; i < nodes.length; i++) {
			var slot = menu.getSlot(i);
			int dx = mouseX - leftPos - slot.x, dy = mouseY - topPos - slot.y;
			if (slot.hasItem() || dx < 0 || dx >= 16 || dy < 0 || dy >= 16) continue;
			var node = nodes[i];
			g.setComponentTooltipForNextFrame(font, java.util.List.of(
				Component.translatable("item.adventure_long." + node.itemId()),
				Component.translatable(menu.talismanClaimed(i) ? "clue.adventure_long.found" : "clue.adventure_long." + node.id())),
				mouseX, mouseY);
			return;
		}
	}
}
