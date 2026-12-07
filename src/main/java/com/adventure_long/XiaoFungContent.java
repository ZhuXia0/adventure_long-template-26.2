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

public final class XiaoFungContent {
    private XiaoFungContent() { }
    private static ResourceKey<Item> itemKey(String id){return ResourceKey.create(Registries.ITEM,Adventure_long.id(id));}
    private static ResourceKey<Block> blockKey(String id){return ResourceKey.create(Registries.BLOCK,Adventure_long.id(id));}

    public static final Block XUN_STONE=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("xun_stone"),
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3,9).setId(blockKey("xun_stone"))));
    public static final Item XUN_STONE_ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("xun_stone"),
        new BlockItem(XUN_STONE,new Item.Properties().setId(itemKey("xun_stone"))));
    public static final Block XUN_DOOR=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("xun_door"),
        new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1,3_600_000)
            .lightLevel(s->10).setId(blockKey("xun_door"))));
    public static final EntityType<XiaoFungEntity> XIAO_FUNG=Registry.register(BuiltInRegistries.ENTITY_TYPE,
        Adventure_long.id("xiao_fung"),EntityType.Builder.of(XiaoFungEntity::new,MobCategory.MONSTER)
            .sized(3.4f,3.0f).eyeHeight(2.55f).clientTrackingRange(16)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,Adventure_long.id("xiao_fung"))));
    public static final Item WIND_HIDE=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("xiao_fung_wind_hide"),
        new Item(new Item.Properties().setId(itemKey("xiao_fung_wind_hide")).fireResistant()));
    public static final Item XIAO_FUNG_CORE=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("xiao_fung_core"),
        new Item(new Item.Properties().setId(itemKey("xiao_fung_core")).fireResistant()));
    public static final Item XUN_STONE_SHARD=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("xun_stone_shard"),
        new Item(new Item.Properties().setId(itemKey("xun_stone_shard")).fireResistant()));

    public static void register(){
        XiaoFungSounds.register();
        FabricDefaultAttributeRegistry.register(XIAO_FUNG,XiaoFungEntity.attributes());
        XiaoFungSummoning.register();
    }
}
