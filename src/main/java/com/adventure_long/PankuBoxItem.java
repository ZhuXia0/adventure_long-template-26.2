package com.adventure_long;

import com.adventure_long.arena.KunArenaManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

public final class PankuBoxItem extends Item {
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("panku_box"),
            new PankuBoxItem(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("panku_box"))).stacksTo(1).fireResistant()));
    private PankuBoxItem(Properties p) { super(p); }
    public static void register() {
        UseBlockCallback.EVENT.register(PankuBoxItem::onUseBlock);
    }
    private static boolean isCore(Level level,BlockPos pos) {
        return level.getBlockState(pos).is(KunSummoningBlocks.KUN_STONE) || level.getBlockState(pos).is(Blocks.LODESTONE);
    }
    private static InteractionResult onUseBlock(Player player,Level level,InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND || !player.getItemInHand(hand).is(ITEM))
            return InteractionResult.PASS;
        if (level.getBlockState(hit.getBlockPos()).is(PoKongContent.GEN_STONE)) {
            if (level instanceof ServerLevel server) return PoKongSummoning.activate(server, hit.getBlockPos(), player)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockState(hit.getBlockPos()).is(XiaoFungContent.XUN_STONE)) {
            if (level instanceof ServerLevel server) return XiaoFungSummoning.activate(server, hit.getBlockPos(), player)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockState(hit.getBlockPos()).is(DuiStoneContent.DUI_STONE)) {
            if (level instanceof ServerLevel server) return BaiTzaSummoning.activate(server,hit.getBlockPos(),player)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockState(hit.getBlockPos()).is(ZhenQianStoneContent.ZHEN_STONE)) {
            if (level instanceof ServerLevel server) return ZhongSuSummoning.activate(server,hit.getBlockPos(),player)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockState(hit.getBlockPos()).is(ZhenQianStoneContent.QIAN_STONE)) {
            if (level instanceof ServerLevel server) return HsiWuSummoning.activate(server, hit.getBlockPos(), player)
                    ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        if(!isCore(level,hit.getBlockPos())) return InteractionResult.PASS;
        if(level instanceof ServerLevel server)
            return KunArenaManager.activate(server,hit.getBlockPos(),player)?InteractionResult.SUCCESS:InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if(context.getPlayer()==null)return InteractionResult.PASS;
        if(context.getHand()==InteractionHand.MAIN_HAND && context.getPlayer().isShiftKeyDown()
                && !isCore(context.getLevel(),context.getClickedPos())
                && !context.getLevel().getBlockState(context.getClickedPos()).is(ZhenQianStoneContent.QIAN_STONE)){
            var pos=context.getClickedPos().relative(context.getClickedFace());
            if(context.getLevel().getBlockState(pos).canBeReplaced()){
                if(context.getLevel() instanceof ServerLevel server){
                    if(server.setBlock(pos,PankuMechanismBlock.BLOCK.defaultBlockState(),3)
                            && !context.getPlayer().isCreative())context.getItemInHand().shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        }

        return onUseBlock(context.getPlayer(),context.getLevel(),context.getHand(),
                new net.minecraft.world.phys.BlockHitResult(context.getClickLocation(),context.getClickedFace(),context.getClickedPos(),false));
    }
}
