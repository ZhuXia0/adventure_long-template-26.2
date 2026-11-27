package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.BandolierItem;
import com.adventure_long.TalismanContext;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BandolierHud {
	private static final int SLOT_SIZE = 22;
	private static final int RIGHT_MARGIN = 4;
	private static final float NEIGHBOR_SPACING = 27;
	private static final float NEIGHBOR_SCALE = 0.68f;
	private static final float ANIMATION_TICKS = 4.5f;
	private static final Identifier SLOT_TEXTURE = Adventure_long.id("textures/gui/bandolier_selector_slot.png");
	private static Player lastPlayer;
	private static List<Integer> lastSlots = List.of();
	private static int selectedSlot = -1;
	private static int scrollDirection;
	private static float position;
	private static float startPosition;
	private static float targetPosition;
	private static float elapsed = ANIMATION_TICKS;

	private BandolierHud() { }

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
			Adventure_long.id("bandolier_selector"), BandolierHud::draw);
	}

	/** Records the intended direction so a two-item or wrap-around selection moves the right way. */
	public static void scroll(int direction) {
		scrollDirection = Integer.signum(direction);
	}

	private static void draw(GuiGraphicsExtractor g, DeltaTracker tracker) {
		Minecraft minecraft = Minecraft.getInstance();
		Player player = minecraft.player;
		if (player == null || !TalismanContext.wearingBandolier(player)) {
			lastPlayer = null;
			lastSlots = List.of();
			selectedSlot = -1;
			return;
		}
		if (minecraft.gui.screen() != null) return;
		var contents = BandolierItem.contents(player.getItemBySlot(EquipmentSlot.CHEST));
		boolean extended = BandolierItem.unlocked(contents);
		List<Integer> slots = new ArrayList<>();
		for (int i = 0; i < contents.size(); i++)
			if ((i < 4 || extended) && BandolierItem.isTalisman(contents.get(i))) slots.add(i);
		if (slots.isEmpty()) {
			lastSlots = List.of();
			selectedSlot = -1;
			return;
		}
		int currentSlot = TalismanContext.selectedSlot(player);
		int ordinal = slots.indexOf(currentSlot);
		if (ordinal < 0) return;
		if (player != lastPlayer || !slots.equals(lastSlots) || selectedSlot < 0) {
			lastPlayer = player;
			lastSlots = List.copyOf(slots);
			selectedSlot = currentSlot;
			position = startPosition = targetPosition = ordinal;
			elapsed = ANIMATION_TICKS;
		} else {
			advance(tracker);
			if (selectedSlot != currentSlot) {
				int oldOrdinal = slots.indexOf(selectedSlot);
				int step = ordinal - oldOrdinal;
				int count = slots.size();
				if (scrollDirection > 0) step = Math.floorMod(step, count);
				else if (scrollDirection < 0) step = -Math.floorMod(-step, count);
				else if (step > count / 2) step -= count;
				else if (step < -count / 2) step += count;
				startPosition = position;
				targetPosition += step;
				elapsed = 0;
				selectedSlot = currentSlot;
				scrollDirection = 0;
			}
		}

		float centerX = g.guiWidth() - RIGHT_MARGIN - SLOT_SIZE / 2f;
		float centerY = g.guiHeight() / 2f;
		for (int i = 0; i < slots.size(); i++) {
			float distance = i - position;
			int count = slots.size();
			while (distance > count / 2f) distance -= count;
			while (distance < -count / 2f) distance += count;
			// The fourth icon only appears briefly at an edge as it enters the three-icon carousel.
			if (Math.abs(distance) > 1.45f) continue;
			float scale = Math.max(0.15f, 1f - (1f - NEIGHBOR_SCALE) * Math.abs(distance));
			float y = centerY + distance * NEIGHBOR_SPACING;
			drawIcon(g, contents.get(slots.get(i)), centerX, y, scale, i == ordinal);
		}
	}

	private static void advance(DeltaTracker tracker) {
		if (elapsed >= ANIMATION_TICKS) return;
		elapsed = Math.min(ANIMATION_TICKS, elapsed + Math.max(0, tracker.getRealtimeDeltaTicks()));
		float t = elapsed / ANIMATION_TICKS;
		t = t * t * (3 - 2 * t);
		position = startPosition + (targetPosition - startPosition) * t;
		if (elapsed >= ANIMATION_TICKS) {
			int count = lastSlots.size();
			position = Math.floorMod(Math.round(targetPosition), count);
			startPosition = targetPosition = position;
		}
	}

	private static void drawIcon(GuiGraphicsExtractor g, ItemStack stack, float centerX, float centerY,
		float scale, boolean selected) {
		g.pose().pushMatrix();
		g.pose().translate(centerX, centerY);
		g.pose().scale(scale, scale);
		int x = -SLOT_SIZE / 2;
		int y = -SLOT_SIZE / 2;
		g.blit(RenderPipelines.GUI_TEXTURED, SLOT_TEXTURE, x, y, 0, 0, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
		if (selected) {
			g.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + 3, 0xFFFFE38A);
			g.fill(x + 1, y + SLOT_SIZE - 3, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, 0xFFFFE38A);
			g.fill(x + 1, y + 3, x + 3, y + SLOT_SIZE - 3, 0xFFFFE38A);
			g.fill(x + SLOT_SIZE - 3, y + 3, x + SLOT_SIZE - 1, y + SLOT_SIZE - 3, 0xFFFFE38A);
		}
		g.item(stack, x + 3, y + 3);
		g.pose().popMatrix();
	}
}
