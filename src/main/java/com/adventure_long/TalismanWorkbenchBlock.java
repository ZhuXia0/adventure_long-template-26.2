package com.adventure_long;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class TalismanWorkbenchBlock extends Block {
	private static final Identifier ID = Adventure_long.id("talisman_workbench");
	private static final float HARDNESS = 2.5f;
	private static final float RESISTANCE = 3.5f;
	public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID,
		new TalismanWorkbenchBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ID))
			.strength(HARDNESS, RESISTANCE).sound(SoundType.WOOD)));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ID,
		new BlockItem(BLOCK, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix()));
	private static final MapCodec<TalismanWorkbenchBlock> CODEC = simpleCodec(TalismanWorkbenchBlock::new);
	private TalismanWorkbenchBlock(Properties properties) { super(properties); }
	@Override protected MapCodec<? extends Block> codec() { return CODEC; }
	@Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
		Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer server) server.openMenu(TalismanWorkbenchMenu.provider(pos));
		return InteractionResult.SUCCESS;
	}
	public static void register() { }
}
