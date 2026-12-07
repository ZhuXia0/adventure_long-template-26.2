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

public final class DaiGuiContent {
	private DaiGuiContent() { }
	private static final Identifier ENTITY_ID = Adventure_long.id("dai_gui");
	public static final EntityType<DaiGuiEntity> DAI_GUI = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENTITY_ID,
		EntityType.Builder.of(DaiGuiEntity::new, MobCategory.MONSTER).sized(2.5f, 5.0f)
			.clientTrackingRange(12).build(ResourceKey.create(Registries.ENTITY_TYPE, ENTITY_ID)));
	public static final Item HORN = item("dai_gui_horn");
	public static final Item KUN_FRAGMENT = item("kun_rune_fragment");
	public static final Item EARTH_CORE_CRYSTAL = item("earth_core_crystal");
	public static final Item CORE = item("dai_gui_core");
	public static final Item FLOWER_DEMON_CHI = Registry.register(BuiltInRegistries.ITEM,
		Adventure_long.id("flower_demon_chi"), new FlowerDemonChiItem(new Item.Properties()
			.setId(ResourceKey.create(Registries.ITEM, Adventure_long.id("flower_demon_chi")))));
	private static Item item(String name) {
		Identifier id = Adventure_long.id(name);
		Item.Properties properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
		return Registry.register(BuiltInRegistries.ITEM, id, new Item(properties));
	}
	public static void register() {
		DaiGuiSounds.register();
		FabricDefaultAttributeRegistry.register(DAI_GUI, DaiGuiEntity.attributes());
	}
}
