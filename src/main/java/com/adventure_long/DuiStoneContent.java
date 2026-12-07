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

/** Independent Dui decoration block; does not replace Gen or Kun summon stones. */
public final class DuiStoneContent {
    private DuiStoneContent() { }
    public static final Block DUI_STONE=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("dui_stone"),
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.PRISMARINE).strength(3,9)
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("dui_stone")))));
    public static final Item DUI_STONE_ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("dui_stone"),
        new BlockItem(DUI_STONE,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("dui_stone")))));
    public static void register() { }
}
