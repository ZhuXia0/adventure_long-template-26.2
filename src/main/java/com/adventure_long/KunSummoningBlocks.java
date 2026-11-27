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

/** Element-specific summon stone and non-colliding visual-only door model. */
public final class KunSummoningBlocks {
    private KunSummoningBlocks() {}
    public static final Block KUN_STONE=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("kun_stone"),
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("kun_stone")))));
    public static final Item KUN_STONE_ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("kun_stone"),
        new BlockItem(KUN_STONE,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("kun_stone"))).overrideDescription("block.adventure_long.kun_stone").overrideDescription("block.adventure_long.kun_stone")));
    public static final Block KUN_DOOR=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("kun_door"),
        new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion().strength(-1,3600000).lightLevel(s->15)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("kun_door")))));
    public static void register() {}
}
