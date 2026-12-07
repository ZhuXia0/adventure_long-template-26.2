package com.adventure_long;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class BaiTzaContent {
    private BaiTzaContent() { }
    public static final Block DUI_STONE=DuiStoneContent.DUI_STONE;
    public static final Block DUI_DOOR=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("dui_door"),
        new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1,3600000).lightLevel(s->12)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("dui_door")))));
    public static final EntityType<BaiTzaEntity> BAI_TZA=Registry.register(BuiltInRegistries.ENTITY_TYPE,Adventure_long.id("bai_tza"),
        EntityType.Builder.of(BaiTzaEntity::new,MobCategory.MONSTER).sized(2.4f,3.5f).eyeHeight(3.0f).clientTrackingRange(16)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Adventure_long.id("bai_tza"))));
    private static Item material(String id){return Registry.register(BuiltInRegistries.ITEM,Adventure_long.id(id),
        new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id(id))).fireResistant()));}
    public static final Item WATER_MEMBRANE=material("bai_tza_water_membrane");
    public static final Item BAI_TZA_CORE=material("bai_tza_core");
    public static final Item DUI_STONE_SHARD=material("dui_stone_shard");
    public static void register(){FabricDefaultAttributeRegistry.register(BAI_TZA,BaiTzaEntity.attributes());BaiTzaSounds.register();BaiTzaSummoning.register();}
}
