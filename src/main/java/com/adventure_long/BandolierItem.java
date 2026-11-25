package com.adventure_long;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class BandolierItem {
	private BandolierItem() { }

	public static final TagKey<Item> TALISMANS = TagKey.create(Registries.ITEM, Adventure_long.id("talismans"));
	private static final Identifier ID = Adventure_long.id("talisman_bandolier");
	private static final ResourceKey<EquipmentAsset> ASSET = asset(0);
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ID,
		new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID))
			.stacksTo(1).durability(256)
			.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
			.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setAsset(ASSET).build())
			.attributes(ItemAttributeModifiers.builder().add(Attributes.ARMOR,
				new AttributeModifier(ID, 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST).build())));

	public static boolean isTalisman(ItemStack stack) {
		return stack.is(TALISMANS) || stack.is(TalismanItems.RAT_TALISMAN)
			|| stack.is(TalismanItems.OX_TALISMAN) || stack.is(TalismanItems.TIGER_TALISMAN)
			|| stack.is(TalismanItems.RABBIT_TALISMAN) || stack.is(TalismanItems.DRAGON_TALISMAN)
			|| stack.is(TalismanItems.SNAKE_TALISMAN) || stack.is(TalismanItems.HORSE_TALISMAN)
			|| stack.is(TalismanItems.GOAT_TALISMAN) || stack.is(TalismanItems.MONKEY_TALISMAN)
			|| stack.is(TalismanItems.ROOSTER_TALISMAN) || stack.is(TalismanItems.DOG_TALISMAN)
			|| stack.is(TalismanItems.PIG_TALISMAN);
	}

	public static NonNullList<ItemStack> contents(ItemStack bandolier) {
		NonNullList<ItemStack> result = NonNullList.withSize(12, ItemStack.EMPTY);
		bandolier.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(result);
		return result;
	}

	public static void save(ItemStack bandolier, List<ItemStack> contents) {
		bandolier.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
		int filled = (int) contents.stream().filter(stack -> !stack.isEmpty()).count();
		if (filled == 12) {
			// TODO: Phase 4 集齐事件钩子。
		}
		// TODO: 将按数量亮起的原生装备贴图升级为按槽位符咒颜色渲染。
		bandolier.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setAsset(asset(filled)).build());
	}

	public static boolean unlocked(List<ItemStack> contents) {
		for (int i = 0; i < 4; i++) if (contents.get(i).is(TalismanItems.TIGER_TALISMAN)) return true;
		return false;
	}

	/** The sole path for removing contents from slots which have become locked. */
	public static boolean relockIfNeeded(NonNullList<ItemStack> contents, Player player) {
		if (unlocked(contents)) return false;
		boolean returned = false;
		for (int i = 4; i < 12; i++) {
			ItemStack stack = contents.get(i);
			if (stack.isEmpty()) continue;
			contents.set(i, ItemStack.EMPTY);
			returned = true;
			if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
		}
		if (returned && player instanceof ServerPlayer serverPlayer)
			serverPlayer.sendSystemMessage(Component.translatable("message.adventure_long.relocked"), true);
		return returned;
	}

	private static ResourceKey<EquipmentAsset> asset(int filled) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, Adventure_long.id("talisman_bandolier_" + filled));
	}

	public static void register() { }
}
