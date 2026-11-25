package com.adventure_long;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

public final class TalismanItems {
	private TalismanItems() { }

	public static final Item RAT_TALISMAN = register("rat_talisman");
	public static final Item OX_TALISMAN = register("ox_talisman");
	public static final Item TIGER_TALISMAN = register("tiger_talisman");
	public static final Item RABBIT_TALISMAN = register("rabbit_talisman");
	public static final Item DRAGON_TALISMAN = register("dragon_talisman");
	public static final Item SNAKE_TALISMAN = register("snake_talisman");
	public static final Item HORSE_TALISMAN = register("horse_talisman");
	public static final Item GOAT_TALISMAN = register("goat_talisman");
	public static final Item MONKEY_TALISMAN = register("monkey_talisman");
	public static final Item ROOSTER_TALISMAN = register("rooster_talisman");
	public static final Item DOG_TALISMAN = register("dog_talisman");
	public static final Item PIG_TALISMAN = register("pig_talisman");

	private static Item register(String path) {
		Identifier id = Adventure_long.id(path);
		var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)
			.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.adventure_long." + path))));
		return Registry.register(BuiltInRegistries.ITEM, id,
			TalismanAbilities.hasActive(path)
				? new ActiveTalismanItem(path, properties) : new Item(properties));
	}

	public static void bootstrap() { }

	// TODO: 符咒能力后续实现
}
