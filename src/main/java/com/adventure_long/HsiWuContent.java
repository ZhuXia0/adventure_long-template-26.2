package com.adventure_long;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class HsiWuContent {
    public static final Item COLLECTION = material("hsi_wu_collection");
    public static final Item SKY_CORE = material("hsi_wu_sky_core");
    public static final Item QIAN_STONE_SHARD = material("qian_stone_shard");
    public static final Item SEVERED_TAIL = Registry.register(BuiltInRegistries.ITEM, Adventure_long.id("hsi_wu_severed_tail"),
            new HsiWuEquipmentItem(equipment("hsi_wu_severed_tail", EquipmentSlot.LEGS)
                    .durability(555).enchantable(15).component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .attributes(ItemAttributeModifiers.builder().add(Attributes.ARMOR,
                            new AttributeModifier(Adventure_long.id("hsi_wu_severed_tail"), 9,
                                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.LEGS).build())));
    public static final Item WINGS = Registry.register(BuiltInRegistries.ITEM, Adventure_long.id("hsi_wu_wings"),
            new HsiWuEquipmentItem(equipment("hsi_wu_wings", EquipmentSlot.CHEST)
                    .durability(432).enchantable(1).repairable(net.minecraft.world.item.Items.PHANTOM_MEMBRANE)
                    .component(DataComponents.GLIDER, Unit.INSTANCE)));
    public static final EntityType<HsiWuEntity> HSI_WU = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, Adventure_long.id("hsi_wu"),
            EntityType.Builder.of(HsiWuEntity::new, MobCategory.MONSTER)
                    .sized(1.15f, 2.45f).eyeHeight(2.1f).clientTrackingRange(16)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Adventure_long.id("hsi_wu"))));

    private HsiWuContent() {}

    private static Item.Properties equipment(String name, EquipmentSlot slot) {
        var id = Adventure_long.id(name);
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).fireResistant()
                .component(DataComponents.EQUIPPABLE, Equippable.builder(slot)
                        .setEquipSound(slot == EquipmentSlot.CHEST ? SoundEvents.ARMOR_EQUIP_ELYTRA : SoundEvents.ARMOR_EQUIP_DIAMOND)
                        .setDamageOnHurt(slot != EquipmentSlot.CHEST)
                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, id)).build());
    }

    private static Item material(String name) {
        var id = Adventure_long.id(name);
        return Registry.register(BuiltInRegistries.ITEM, id,
                new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(HSI_WU, HsiWuEntity.attributes());
        HsiWuSummoning.register();
        HsiWuWingBoost.register();
    }
}
