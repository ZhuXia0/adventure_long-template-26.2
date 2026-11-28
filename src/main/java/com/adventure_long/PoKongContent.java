package com.adventure_long;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Separate Gen element IDs keep the future Eight Demons registry extensible. */
public final class PoKongContent {
    private PoKongContent() { }

    public static final ResourceKey<net.minecraft.world.level.block.Block> GEN_STONE_KEY =
        ResourceKey.create(Registries.BLOCK, Adventure_long.id("gen_stone"));
    public static final Block GEN_STONE = Registry.register(BuiltInRegistries.BLOCK, Adventure_long.id("gen_stone"),
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0f, 9.0f).setId(GEN_STONE_KEY)));
    public static final Item GEN_STONE_ITEM = Registry.register(BuiltInRegistries.ITEM, Adventure_long.id("gen_stone"),
        new BlockItem(GEN_STONE, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Adventure_long.id("gen_stone")))));
    public static final Block GEN_DOOR = Registry.register(BuiltInRegistries.BLOCK, Adventure_long.id("gen_door"),
        new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1, 3_600_000)
            .lightLevel(state -> 10).setId(ResourceKey.create(Registries.BLOCK, Adventure_long.id("gen_door")))));

    public static final EntityType<PoKongEntity> PO_KONG = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        Adventure_long.id("po_kong"), EntityType.Builder.of(PoKongEntity::new, MobCategory.MONSTER)
            .sized(5.8f, 7.875f).eyeHeight(6.95f).clientTrackingRange(16)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Adventure_long.id("po_kong"))));
    public static final Item MOUNTAIN_SHARD = Registry.register(BuiltInRegistries.ITEM,
        Adventure_long.id("po_kong_mountain_shard"), new Item(new Item.Properties().setId(
            ResourceKey.create(Registries.ITEM, Adventure_long.id("po_kong_mountain_shard"))).fireResistant()));
    public static final Item PO_KONG_CORE = Registry.register(BuiltInRegistries.ITEM,
        Adventure_long.id("po_kong_core"), new Item(new Item.Properties().setId(
            ResourceKey.create(Registries.ITEM, Adventure_long.id("po_kong_core"))).fireResistant()));
    public static final Item GEN_STONE_SHARD = Registry.register(BuiltInRegistries.ITEM,
        Adventure_long.id("gen_stone_shard"), new Item(new Item.Properties().setId(
            ResourceKey.create(Registries.ITEM, Adventure_long.id("gen_stone_shard"))).fireResistant()));

    public static void register() {
        PoKongSounds.register();
        FabricDefaultAttributeRegistry.register(PO_KONG, PoKongEntity.attributes());
        PoKongSummoning.register();
    }
}
