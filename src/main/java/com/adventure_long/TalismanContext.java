package com.adventure_long;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The single resolver for held, bandolier, and legacy shield talisman sources. */
public final class TalismanContext {
	public static final List<Item> PRIORITY = List.of(TalismanItems.RAT_TALISMAN, TalismanItems.OX_TALISMAN,
		TalismanItems.TIGER_TALISMAN, TalismanItems.RABBIT_TALISMAN, TalismanItems.DRAGON_TALISMAN,
		TalismanItems.SNAKE_TALISMAN, TalismanItems.HORSE_TALISMAN, TalismanItems.GOAT_TALISMAN,
		TalismanItems.MONKEY_TALISMAN, TalismanItems.ROOSTER_TALISMAN, TalismanItems.DOG_TALISMAN,
		TalismanItems.PIG_TALISMAN);
	private TalismanContext() { }

	public static boolean wearingBandolier(Player player) {
		return player.isAlive() && !player.isSpectator()
			&& player.getItemBySlot(EquipmentSlot.CHEST).is(BandolierItem.ITEM);
	}

	public static List<ItemStack> unlockedTalismans(Player player) {
		ItemStack bandolier = player.getItemBySlot(EquipmentSlot.CHEST);
		if (!wearingBandolier(player)) return List.of();
		var contents = BandolierItem.contents(bandolier);
		boolean extended = BandolierItem.unlocked(contents);
		List<ItemStack> found = new ArrayList<>();
		for (int slot = 0; slot < contents.size(); slot++) {
			if (slot >= 4 && !extended) continue;
			ItemStack stack = contents.get(slot);
			if (BandolierItem.isTalisman(stack) && stack.getCount() == 1) found.add(stack);
		}
		return List.copyOf(found);
	}

	public static boolean bandolierHas(Player player, Item item) {
		for (ItemStack stack : unlockedTalismans(player)) if (stack.is(item)) return true;
		return false;
	}

	public static Set<Item> passiveAndAvailable(Player player) {
		Set<Item> active = new LinkedHashSet<>();
		for (Item talisman : PRIORITY) {
			if (player.getMainHandItem().is(talisman) || player.getOffhandItem().is(talisman)
				|| bandolierHas(player, talisman)) active.add(talisman);
		}
		if (LudwigShieldItem.holdsRooster(player.getMainHandItem())
			|| LudwigShieldItem.holdsRooster(player.getOffhandItem())) active.add(TalismanItems.ROOSTER_TALISMAN);
		return active;
	}

	/** Returns a slot index only if it still names an unlocked, installed, selectable talisman. */
	public static int selectedSlot(Player player) {
		if (!wearingBandolier(player)) return -1;
		ItemStack bandolier = player.getItemBySlot(EquipmentSlot.CHEST);
		int selected = bandolier.getOrDefault(BandolierComponents.SELECTED_SLOT, -1);
		var contents = BandolierItem.contents(bandolier);
		boolean extended = BandolierItem.unlocked(contents);
		if (validSlot(contents, selected, extended)) return selected;
		for (int i = 0; i < contents.size(); i++) if (validSlot(contents, i, extended)) return i;
		return -1;
	}

	private static boolean validSlot(List<ItemStack> contents, int slot, boolean extended) {
		if (slot < 0 || slot >= contents.size() || (slot >= 4 && !extended)) return false;
		ItemStack stack = contents.get(slot);
		return BandolierItem.isTalisman(stack) && stack.getCount() == 1;
	}

	public static Item selected(Player player) {
		int slot = selectedSlot(player);
		if (slot < 0) return null;
		return BandolierItem.contents(player.getItemBySlot(EquipmentSlot.CHEST)).get(slot).getItem();
	}

	/** Main hand then offhand direct active items outrank selected bandolier content. */
	public static Item active(Player player) {
		for (ItemStack hand : List.of(player.getMainHandItem(), player.getOffhandItem())) {
			if (BandolierItem.isTalisman(hand) && TalismanAbilities.hasActive(id(hand.getItem()))) return hand.getItem();
		}
		Item selected = selected(player);
		if (selected != null && TalismanAbilities.hasActive(id(selected))) return selected;
		if (shieldBound(player)) return TalismanItems.ROOSTER_TALISMAN;
		return null;
	}

	public static boolean shieldBound(Player player) {
		return LudwigShieldItem.holdsRooster(player.getMainHandItem())
			|| LudwigShieldItem.holdsRooster(player.getOffhandItem());
	}

	public static boolean activeIs(Player player, Item item) { return active(player) == item; }
	/** Active talismans reserve right-click even while cooling down or without a valid target. */
	public static boolean hasPriorityRightClick(Player player) {
		Item item = active(player);
		if (item == null) return false;
		return availableInHand(player, item) || item == selected(player)
			|| item == TalismanItems.ROOSTER_TALISMAN && shieldBound(player) && player.isShiftKeyDown();
	}

	/** Shoulder skills must never apply their item cooldown to an unrelated held item. */
	static ItemStack cooldownStack(Player player, Item item, net.minecraft.world.InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.is(item) || item == TalismanItems.ROOSTER_TALISMAN && LudwigShieldItem.holdsRooster(held)) return held;
		for (ItemStack stack : unlockedTalismans(player)) if (stack.is(item)) return stack;
		return new ItemStack(item);
	}
	public static boolean availableInHand(Player player, Item item) {
		return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
	}
	public static boolean isItemActive(Player player, Item item) {
		return PRIORITY.contains(item) && passiveAndAvailable(player).contains(item);
	}
	public static boolean available(Player player, Item item) {
		return player.isAlive() && !player.isSpectator() && (player.getMainHandItem().is(item)
			|| player.getOffhandItem().is(item) || bandolierHas(player, item)
			|| item == TalismanItems.ROOSTER_TALISMAN && shieldBound(player));
	}
	public static String id(Item item) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath(); }

	/** Revalidates a client selection delta against server inventory and current unlock state. */
	public static boolean moveSelection(ServerPlayer player, int direction) {
		if (!wearingBandolier(player) || direction == 0) return false;
		ItemStack bandolier = player.getItemBySlot(EquipmentSlot.CHEST);
		var contents = BandolierItem.contents(bandolier);
		boolean extended = BandolierItem.unlocked(contents);
		List<Integer> selectable = new ArrayList<>();
		for (int i = 0; i < contents.size(); i++) if (validSlot(contents, i, extended)) selectable.add(i);
		if (selectable.isEmpty()) return false;
		int current = selectedSlot(player);
		int position = selectable.indexOf(current);
		int next = Math.floorMod((position < 0 ? (direction > 0 ? -1 : 0) : position) + Integer.signum(direction), selectable.size());
		bandolier.set(BandolierComponents.SELECTED_SLOT, selectable.get(next));
		return true;
	}
	// TODO: 后续接入集齐 12 符咒事件。
}
