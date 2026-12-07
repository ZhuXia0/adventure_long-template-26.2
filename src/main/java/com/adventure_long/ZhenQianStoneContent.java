package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Palace summoning cores; worldgen and boss activation are connected with their future arenas. */
public final class ZhenQianStoneContent {
    private ZhenQianStoneContent() { }
    public static final Block ZHEN_STONE=block("zhen_stone",BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft","copper_block")));
    public static final Block QIAN_STONE=block("qian_stone",Blocks.WOOL.white());
    public static final Item ZHEN_STONE_ITEM=item("zhen_stone",ZHEN_STONE);
    public static final Item QIAN_STONE_ITEM=item("qian_stone",QIAN_STONE);
    private static Block block(String name,Block material){
        return Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id(name),new Block(
            BlockBehaviour.Properties.ofFullCopy(material).strength(3,9)
                .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id(name)))));
    }
    private static Item item(String name,Block block){
        return Registry.register(BuiltInRegistries.ITEM,Adventure_long.id(name),new BlockItem(block,
            new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id(name)))));
    }
    public static void register() { }
}
