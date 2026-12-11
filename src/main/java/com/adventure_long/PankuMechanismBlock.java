package com.adventure_long;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
    public static void register() {
        UseBlockCallback.EVENT.register(PankuMechanismBlock::onUseBlock);
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PankuMechanismEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()
                || !(level.getBlockEntity(hit.getBlockPos()) instanceof PankuMechanismEntity box)) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel server) {
            boolean down = player.isShiftKeyDown();
            if (box.isTurning()) return InteractionResult.CONSUME;
            if (!box.canTurn(down)) {
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.sendSystemMessage(Component.translatable(down
                            ? "message.adventure_long.panku.half_step"
                            : "message.adventure_long.panku.front_half_step"), true);
                }
                return InteractionResult.CONSUME;
            }
            box.turn(server, down, player);
        }
        return InteractionResult.SUCCESS;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        if (!(level instanceof ServerLevel) || type != TYPE) return null;
        return (world, pos, block, entity) -> ((PankuMechanismEntity) entity).tick((ServerLevel) world);
    }
}
