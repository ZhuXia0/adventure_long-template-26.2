package com.adventure_long;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import java.util.Set;

public final class PankuMechanismBlock extends BaseEntityBlock {
    public static final PankuMechanismBlock BLOCK=Registry.register(BuiltInRegistries.BLOCK,Adventure_long.id("panku_mechanism"),
        new PankuMechanismBlock(BlockBehaviour.Properties.of().strength(2.0F).noOcclusion()
            .setId(ResourceKey.create(Registries.BLOCK,Adventure_long.id("panku_mechanism")))));
    public static final BlockEntityType<PankuMechanismEntity> TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Adventure_long.id("panku_mechanism"),new BlockEntityType<>(PankuMechanismEntity::new,Set.of(BLOCK)));
    private static final MapCodec<PankuMechanismBlock> CODEC=simpleCodec(PankuMechanismBlock::new);
    private PankuMechanismBlock(Properties p){super(p);}
    public static void register(){}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PankuMechanismEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof PankuMechanismEntity box){
            if(!level.isClientSide())box.turn(player.isShiftKeyDown()?-1:1);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return type==TYPE?(world,pos,block,entity)->((PankuMechanismEntity)entity).tick():null;
    }
}
