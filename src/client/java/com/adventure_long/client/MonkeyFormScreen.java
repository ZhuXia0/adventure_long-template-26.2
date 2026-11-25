package com.adventure_long.client;

import com.adventure_long.FormNetworking;
import com.adventure_long.Adventure_long;
import com.adventure_long.MonkeyAbility;
import com.adventure_long.MonkeyTraits;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;

final class MonkeyFormScreen extends Screen {
	private static final int TILE_H = 58;
	private final List<EntityType<?>> all = MonkeyAbility.forms();
	private final List<Card> visible = new ArrayList<>();
	private final Set<EntityType<?>> failedPreviews = new HashSet<>();
	private EditBox search;
	private Button previous, next;
	private int page, pages, columns, rows, tileWidth, x0, y0, panel;
	private String query = "";

	private record Card(EntityType<?> type, LivingEntity model, Button button, int x, int y) { }

	MonkeyFormScreen() { super(Component.translatable("screen.adventure_long.monkey")); }

	@Override protected void init() {
		panel = Math.min(420, width - 20);
		columns = Math.max(2, Math.min(5, panel / 72));
		tileWidth = panel / columns;
		x0 = (width - panel) / 2;
		rows = Math.max(1, Math.min(2, (height - 82) / TILE_H));
		y0 = Math.max(34, (height - rows * TILE_H - 85) / 2 + 34);
		search = addRenderableWidget(new EditBox(font, x0, y0 - 21, panel - 110, 17,
			Component.translatable("screen.adventure_long.monkey.search")));
		search.setHint(Component.translatable("screen.adventure_long.monkey.search"));
		search.setValue(query);
		search.setResponder(value -> { query = value; page = 0; refresh(); });
		addRenderableWidget(Button.builder(Component.translatable("screen.adventure_long.monkey.original"),
			button -> choose(MonkeyAbility.ORIGINAL)).bounds(x0 + panel - 102, y0 - 21, 102, 17).build());
		int controls = y0 + rows * TILE_H + 4;
		previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> { page--; refresh(); })
			.bounds(x0, controls, 36, 18).build());
		next = addRenderableWidget(Button.builder(Component.literal(">"), button -> { page++; refresh(); })
			.bounds(x0 + panel - 36, controls, 36, 18).build());
		refresh();
	}

	private void refresh() {
		for (var card : visible) removeWidget(card.button());
		visible.clear();
		String needle = query.strip().toLowerCase(Locale.ROOT);
		var filtered = all.stream().filter(type -> type.getDescription().getString().toLowerCase(Locale.ROOT).contains(needle)
			|| BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().contains(needle)).toList();
		int perPage = columns * rows;
		pages = Math.max(1, (filtered.size() + perPage - 1) / perPage);
		page = Math.max(0, Math.min(page, pages - 1));
		previous.active = page > 0;
		next.active = page + 1 < pages;
		for (int i = 0; i < perPage && page * perPage + i < filtered.size(); i++) {
			var type = filtered.get(page * perPage + i);
			int x = x0 + i % columns * tileWidth;
			int y = y0 + i / columns * TILE_H;
			Component label = Component.literal(font.plainSubstrByWidth(type.getDescription().getString(), tileWidth - 12));
			var button = addRenderableWidget(Button.builder(label,
				pressed -> choose(BuiltInRegistries.ENTITY_TYPE.getKey(type))).bounds(x + 2, y + 38, tileWidth - 4, 17).build());
			LivingEntity model = null;
			if (!failedPreviews.contains(type)) {
				try { model = MonkeyFormClient.createModel(type, 0); }
				catch (RuntimeException exception) { reportPreview(type, exception); }
			}
			visible.add(new Card(type, model, button, x, y));
		}
	}

	private void reportPreview(EntityType<?> type, RuntimeException exception) {
		if (failedPreviews.add(type)) Adventure_long.LOGGER.warn("Could not preview monkey form {}", type, exception);
	}

	private void choose(Identifier id) {
		ClientPlayNetworking.send(new FormNetworking.Choose(id));
		onClose();
	}

	@Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			for (var card : visible) {
				if (event.x() >= card.x() + 2 && event.x() < card.x() + tileWidth - 2
					&& event.y() >= card.y() && event.y() < card.y() + 38) {
					choose(BuiltInRegistries.ENTITY_TYPE.getKey(card.type()));
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override public void tick() {
		super.tick();
		for (var card : visible) {
			if (card.model() instanceof Bat bat) bat.tickCount++;
		}
	}

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0xCE17131B);
		g.centeredText(font, title, width / 2, Math.max(3, y0 - 33), 0xFFF6DE9E);
		EntityType<?> hovered = null;
		for (var card : visible) {
			int x = card.x(), y = card.y();
			boolean over = mouseX >= x && mouseX < x + tileWidth && mouseY >= y && mouseY < y + TILE_H;
			g.fill(x + 2, y, x + tileWidth - 2, y + 38, over ? 0xFF5C4355 : 0xFF302731);
			if (over) hovered = card.type();
			if (card.model() != null && !failedPreviews.contains(card.type())) {
				try {
					int scale = Math.min(34, Math.max(1, (int) (32 / Math.max(card.model().getBbWidth(), card.model().getBbHeight()))));
					InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 2, y, x + tileWidth - 2, y + 37,
						scale, 0.05f, mouseX, mouseY, card.model());
				} catch (RuntimeException exception) { reportPreview(card.type(), exception); }
			}
		}
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		g.centeredText(font, Component.literal((page + 1) + " / " + pages), width / 2, y0 + rows * TILE_H + 9, 0xFFF6DE9E);
		if (hovered != null) {
			var traits = new ArrayList<String>();
			if (MonkeyAbility.flies(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.fly").getString());
			if (MonkeyAbility.resistsFire(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.fire").getString());
			if (MonkeyAbility.burnsInSun(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.sun").getString());
			if (MonkeyTraits.breathesUnderwater(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.breathe").getString());
			if (MonkeyTraits.sensitiveToWater(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.water_hurt").getString());
			if (MonkeyTraits.swimsFast(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.water_speed").getString());
			if (MonkeyTraits.immuneToFalling(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.fall").getString());
			if (MonkeyTraits.immuneToFreezing(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.freeze").getString());
			if (MonkeyTraits.climbsWalls(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.climb").getString());
			if (MonkeyTraits.walksOnLava(hovered)) traits.add(Component.translatable("screen.adventure_long.monkey.lava").getString());
			if (traits.isEmpty()) traits.add(Component.translatable("screen.adventure_long.monkey.none").getString());
			g.centeredText(font, hovered.getDescription(), width / 2, y0 + rows * TILE_H + 27, 0xFFF6DE9E);
			for (int i = 0; i < traits.size(); i += 3)
				g.centeredText(font, String.join("  /  ", traits.subList(i, Math.min(i + 3, traits.size()))),
					width / 2, y0 + rows * TILE_H + 39 + i / 3 * 10, 0xFFDED0DC);
		}
	}
}
