package com.adventure_long;

import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class RightClickPriorityTests {
    private static void shoulder(Player player, Item selected, Item... others) {
        var stack = new ItemStack(BandolierItem.ITEM);
        var contents = NonNullList.withSize(12, ItemStack.EMPTY);
        contents.set(0, new ItemStack(selected));
        for (int i=0;i<others.length;i++) contents.set(i+1,new ItemStack(others[i]));
        BandolierItem.save(stack, contents);
        stack.set(BandolierComponents.SELECTED_SLOT,0);
        player.setItemSlot(EquipmentSlot.CHEST,stack);
    }
    private static Player flowerPlayer(GameTestHelper test) {
        var player=test.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(test.absoluteVec(new Vec3(3,3,3)));
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        return player;
    }

    @GameTest(maxTicks=20)
    public void activeSelectionAlwaysReservesClick(GameTestHelper test) {
        var passive=Set.of(TalismanItems.TIGER_TALISMAN,TalismanItems.DOG_TALISMAN,
            TalismanItems.SNAKE_TALISMAN,TalismanItems.HORSE_TALISMAN);
        for(Item item:TalismanContext.PRIORITY) {
            var player=flowerPlayer(test);
            shoulder(player,item);
            boolean active=!passive.contains(item);
            test.assertTrue(TalismanContext.hasPriorityRightClick(player)==active,"Correct priority for "+TalismanContext.id(item));
            if(!active) continue;
            // The flower cannot fire while an active skill is cooling down or has no valid target.
            player.getCooldowns().addCooldown(new ItemStack(item),100);
            var result=DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(),player,InteractionHand.MAIN_HAND);
            test.assertTrue(result==InteractionResult.PASS,"Flower yields to "+TalismanContext.id(item));
            var hit=new BlockHitResult(player.position(),Direction.UP,test.absolutePos(new BlockPos(3,2,3)),false);
            test.assertTrue(DaiGuiContent.FLOWER_DEMON_CHI.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit))==InteractionResult.PASS,
                "Block-targeted flower also yields to "+TalismanContext.id(item));
            test.assertTrue(!player.getCooldowns().isOnCooldown(player.getMainHandItem()),"No accidental flower cooldown");
        }
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void passiveSelectionAllowsFlowerDespiteOtherInstalledActives(GameTestHelper test) {
        for(Item selected:List.of(TalismanItems.DOG_TALISMAN,TalismanItems.TIGER_TALISMAN,
            TalismanItems.SNAKE_TALISMAN,TalismanItems.HORSE_TALISMAN)) {
            var player=flowerPlayer(test);
            shoulder(player,selected,TalismanItems.DRAGON_TALISMAN,TalismanItems.PIG_TALISMAN,TalismanItems.MONKEY_TALISMAN);
            test.assertTrue(!TalismanContext.hasPriorityRightClick(player),"Only selected active skill takes priority");
            test.assertTrue(DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(),player,InteractionHand.MAIN_HAND).consumesAction(),
                "Passive selection allows flower: "+TalismanContext.id(selected));
            test.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()),"Flower owns its cooldown after valid use");
        }
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void flowerUsesVanillaBlockAndEntityPriority(GameTestHelper test) {
        var player=flowerPlayer(test);
        shoulder(player,TalismanItems.DOG_TALISMAN);
        var pos=test.absolutePos(new BlockPos(3,2,3));
        test.setBlock(3,2,3,Blocks.CHEST);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos).add(0,0.5,0),Direction.UP,pos,false);
        test.assertTrue(UseBlockCallback.EVENT.invoker().interact(player,test.getLevel(),InteractionHand.MAIN_HAND,hit)==InteractionResult.PASS,
            "Flower must not intercept normal block interactions");
        test.assertTrue(test.getLevel().getBlockState(pos).useWithoutItem(test.getLevel(),player,hit).consumesAction(),
            "Chest interaction takes normal priority");
        var cow=test.spawnWithNoFreeWill(EntityTypes.COW,2,3,3);
        test.assertTrue(UseEntityCallback.EVENT.invoker().interact(player,test.getLevel(),InteractionHand.MAIN_HAND,cow,null)==InteractionResult.PASS,
            "Flower must not intercept normal entity interactions");
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STONE,2));
        player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        test.setBlock(3,2,3,Blocks.STONE);
        test.setBlock(3,3,3,Blocks.AIR);
        player.setPos(test.absoluteVec(new Vec3(1,3,1)));
        test.assertTrue(player.getMainHandItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),
            "Vanilla main-hand block placement succeeds with offhand flower");
        test.assertBlockPresent(Blocks.STONE,3,3,3);
        test.assertTrue(!player.getCooldowns().isOnCooldown(player.getOffhandItem()),"Block placement does not fire flower");
        test.succeed();
    }

    @GameTest(structure="adventure_long_test:arena",maxTicks=20)
    public void shoulderDragonWorksWhileHoldingFlowerAndKeepsSeparateCooldown(GameTestHelper test) {
        for (boolean heldDuplicate : new boolean[]{false,true}) {
        // Keep this input test out of the global player list: adding a networked
        // player changes entity ticking in the concurrently running boss tests.
        var player=new net.minecraft.server.level.ServerPlayer(test.getLevel().getServer(),test.getLevel(),
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"priority-test"),
            net.minecraft.server.level.ClientInformation.createDefault()) {
                @Override public GameType gameMode() { return GameType.SURVIVAL; }
                @Override protected net.minecraft.world.item.ItemCooldowns createItemCooldowns() {
                    return new net.minecraft.world.item.ItemCooldowns();
                }
                @Override public void sendSystemMessage(net.minecraft.network.chat.Component message,boolean overlay) { }
                @Override public void sendSystemMessage(net.minecraft.network.chat.Component message) { }
            };
        player.setPos(test.absoluteVec(new Vec3(50,3,50)));
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        if (heldDuplicate) player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(TalismanItems.DRAGON_TALISMAN));
        shoulder(player,TalismanItems.DRAGON_TALISMAN);
        BandolierUseNetworking.activate(player);
        test.assertTrue(player.getCooldowns().isOnCooldown(new ItemStack(TalismanItems.DRAGON_TALISMAN)),
            "Shoulder dragon activated despite held flower");
        test.assertTrue(!player.getCooldowns().isOnCooldown(player.getMainHandItem()),"Dragon cooldown does not leak to flower");
        test.assertTrue(DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(),player,InteractionHand.MAIN_HAND)==InteractionResult.PASS,
            "Cooling-down active dragon still reserves right-click");
        player.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        shoulder(player,TalismanItems.DOG_TALISMAN,TalismanItems.DRAGON_TALISMAN);
        test.assertTrue(DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(),player,InteractionHand.MAIN_HAND).consumesAction(),
            "Selecting dog makes flower available immediately");
        }
        test.succeed();
    }
}
