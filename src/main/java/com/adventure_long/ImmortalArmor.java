package com.adventure_long;

import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Native, damageable, enchantable armor with separate attributes per equipment slot. */
public final class ImmortalArmor {
    private ImmortalArmor() { }
    public static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(
        EquipmentAssets.ROOT_ID, Adventure_long.id("immortal"));
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(30,
        Map.of(ArmorType.HELMET,2, ArmorType.CHESTPLATE,6, ArmorType.LEGGINGS,5, ArmorType.BOOTS,3),
        10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0f, 0.0f,
        TagKey.create(Registries.ITEM, Adventure_long.id("repairs_immortal_armor")), ASSET);
    public static final Item HELMET = create("immortal_helmet", ArmorType.HELMET, 2, 0.10, 0.10);
    public static final Item CHESTPLATE = create("immortal_chestplate", ArmorType.CHESTPLATE, 6, 0.20, 0.20);
    public static final Item LEGGINGS = create("immortal_leggings", ArmorType.LEGGINGS, 5, 0.15, 0.10);
    public static final Item BOOTS = create("immortal_boots", ArmorType.BOOTS, 3, 0.15, 0.10);

    private static Item create(String name, ArmorType type, int defense, double knockback, double explosion) {
        var id = Adventure_long.id(name);
        var group = EquipmentSlotGroup.bySlot(type.getSlot());
        var attributes = ItemAttributeModifiers.builder()
            .add(Attributes.ARMOR, new AttributeModifier(id, defense, AttributeModifier.Operation.ADD_VALUE), group)
            .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, 2, AttributeModifier.Operation.ADD_VALUE), group)
            .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, knockback, AttributeModifier.Operation.ADD_VALUE), group)
            .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, new AttributeModifier(id, explosion, AttributeModifier.Operation.ADD_VALUE), group)
            .build();
        return Registry.register(BuiltInRegistries.ITEM, id, new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id)).humanoidArmor(MATERIAL, type).attributes(attributes)) {
                @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                    Consumer<Component> output, TooltipFlag flag) {
                    super.appendHoverText(stack, context, display, output, flag);
                    output.accept(Component.translatable("tooltip.adventure_long.immortal_set"));
                }
            });
    }

    public static boolean wearingFullSet(Player player) {
        return player.isAlive() && !player.isSpectator()
            && player.getItemBySlot(ArmorType.HELMET.getSlot()).is(HELMET)
            && player.getItemBySlot(ArmorType.CHESTPLATE.getSlot()).is(CHESTPLATE)
            && player.getItemBySlot(ArmorType.LEGGINGS.getSlot()).is(LEGGINGS)
            && player.getItemBySlot(ArmorType.BOOTS.getSlot()).is(BOOTS);
    }

    public static void register() { ImmortalArmorEffects.register(); }
}
