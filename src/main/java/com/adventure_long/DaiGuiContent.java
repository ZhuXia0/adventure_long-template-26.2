package com.adventure_long;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class DaiGuiContent {
	private DaiGuiContent() { }
	private static final Identifier ENTITY_ID = Adventure_long.id("dai_gui");
	public static final EntityType<DaiGuiEntity> DAI_GUI = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENTITY_ID,
		EntityType.Builder.of(DaiGuiEntity::new, MobCategory.MONSTER).sized(2.5f, 5.0f)
			.clientTrackingRange(12).build(ResourceKey.create(Registries.ENTITY_TYPE, ENTITY_ID)));
	public static final Item SPAWN_EGG = item("dai_gui_spawn_egg", true);
	public static final Item HORN = item("dai_gui_horn", false);
	public static final Item KUN_FRAGMENT = item("kun_rune_fragment", false);
	public static final Item EARTH_CORE_CRYSTAL = item("earth_core_crystal", false);
	public static final Item THICK_HIDE = item("dai_gui_thick_hide", false);
	public static final Item SKIRT_FRAGMENT = item("dai_gui_skirt_fragment", false);
	public static final Item CORE = item("dai_gui_core", false);
	private static Item item(String name, boolean egg) {
		Identifier id = Adventure_long.id(name);
		Item.Properties properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
		return Registry.register(BuiltInRegistries.ITEM, id,
			egg ? new SpawnEggItem(properties.spawnEgg(DAI_GUI)) : new Item(properties));
	}
	public static void register() {
		FabricDefaultAttributeRegistry.register(DAI_GUI, DaiGuiEntity.attributes());
	}
}
