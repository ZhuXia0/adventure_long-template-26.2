package com.adventure_long;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class FlowerDemonChiTests {
    @GameTest(maxTicks=40, skyAccess=true)
    public void armorBothHandsAndRemoval(GameTestHelper test) {
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(test.absoluteVec(new Vec3(3, 3, 3)));
        player.setNoGravity(true);
        test.onEachTick(() -> {
            player.tick();
            FlowerDemonChiItem.reconcileArmor(player);
        });
        double base = player.getAttributeValue(Attributes.ARMOR);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        test.runAfterDelay(3, () -> {
            test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == base + 10, "Main hand gives 10 armor");
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        });
        test.runAfterDelay(6, () -> {
            test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == base + 10, "Two flowers must not stack");
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        });
        test.runAfterDelay(9, () -> {
            test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == base + 10, "Offhand still gives armor after main hand removal");
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        });
        test.runAfterDelay(12, () -> player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY));
        test.runAfterDelay(15, () -> {
            test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == base + 10, "Main hand survives offhand removal");
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        });
        test.runAfterDelay(18, () -> {
            test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == base, "Unequipping removes armor");
            test.succeed();
        });
    }

    @GameTest(structure="adventure_long_test:arena", maxTicks=20, skyAccess=true)
    public void shockwaveRangeDamageAndCooldown(GameTestHelper test) {
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(test.absoluteVec(new Vec3(20, 3, 20)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        var near = test.spawnWithNoFreeWill(EntityTypes.CREEPER, 4, 3, 3);
        var edge = test.spawnWithNoFreeWill(EntityTypes.CREEPER, 7, 3, 3);
        var far = test.spawnWithNoFreeWill(EntityTypes.CREEPER, 8, 3, 3);
        var passive = test.spawnWithNoFreeWill(EntityTypes.COW, 3, 3, 4);
        // Exact positions avoid the helper's block-centre offsets at the radius boundary.
        near.setPos(player.position().add(1,0,0));
        edge.setPos(player.position().add(10,0,0));
        far.setPos(player.position().add(10.05,0,0));
        passive.setPos(player.position().add(0,0,1));
        for (var target : List.of(near,edge,far)) {
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
        }
        float before = near.getHealth(), edgeBefore = edge.getHealth(), farBefore = far.getHealth();
        float playerBefore = player.getHealth(), passiveBefore = passive.getHealth();
        test.setBlock(20, 2, 20, Blocks.STONE);
        DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        test.assertTrue(near.getHealth() == before - 30, "Unarmored enemy takes 30 damage");
        test.assertTrue(edge.getHealth() == edgeBefore - 30, "10 block boundary is included");
        test.assertTrue(far.getHealth() == farBefore, "Beyond 10 blocks is excluded");
        test.assertTrue(player.getHealth() == playerBefore && passive.getHealth() == passiveBefore, "No self or passive damage");
        near.invulnerableTime = 0;
        DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        test.assertTrue(near.getHealth() == before - 30, "Cooldown prevents another hit");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(DaiGuiContent.FLOWER_DEMON_CHI));
        DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(), player, InteractionHand.OFF_HAND);
        test.assertTrue(near.getHealth() == before - 30, "Switching hands cannot bypass cooldown");
        for (int tick=0; tick<FlowerDemonChiItem.COOLDOWN_TICKS; tick++) player.getCooldowns().tick();
        test.assertTrue(!player.getCooldowns().isOnCooldown(player.getMainHandItem()), "Cooldown expires after 40 ticks");
        DaiGuiContent.FLOWER_DEMON_CHI.use(test.getLevel(), player, InteractionHand.OFF_HAND);
        test.assertTrue(near.getHealth() == before - 60, "Offhand can use the skill again after cooldown");
        test.assertTrue(player.getMainHandItem().getCount() == 1, "Flower is reusable");
        test.assertBlockPresent(Blocks.STONE, 20, 2, 20);
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void recipeTagsAndRemovedItems(GameTestHelper test) {
        var key = ResourceKey.create(Registries.RECIPE, Adventure_long.id("flower_demon_chi"));
        var holder = test.getLevel().getServer().getRecipeManager().byKey(key).orElseThrow();
        var recipe = (CraftingRecipe) holder.value();
        var input = CraftingInput.of(3,3,List.of(
            new ItemStack(DaiGuiContent.KUN_FRAGMENT), new ItemStack(Items.POPPY), new ItemStack(DaiGuiContent.KUN_FRAGMENT),
            new ItemStack(Items.DANDELION), new ItemStack(DaiGuiContent.CORE), new ItemStack(Items.SUNFLOWER),
            ItemStack.EMPTY, new ItemStack(Items.OAK_LOG), ItemStack.EMPTY));
        test.assertTrue(recipe.matches(input, test.getLevel()), "Mixed small and tall flowers match");
        test.assertTrue(recipe.assemble(input).is(DaiGuiContent.FLOWER_DEMON_CHI), "Recipe gives flower demon chi");
        var alternate = CraftingInput.of(3,3,List.of(
            new ItemStack(DaiGuiContent.KUN_FRAGMENT), new ItemStack(Items.BLUE_ORCHID), new ItemStack(DaiGuiContent.KUN_FRAGMENT),
            new ItemStack(Items.ALLIUM), new ItemStack(DaiGuiContent.CORE), new ItemStack(Items.LILAC),
            ItemStack.EMPTY, new ItemStack(Items.STRIPPED_BIRCH_LOG), ItemStack.EMPTY));
        test.assertTrue(recipe.matches(alternate, test.getLevel()), "Other flowers and stripped logs match");
        for (String removed : List.of("dai_gui_thick_hide", "dai_gui_skirt_fragment", "dai_gui_spawn_egg"))
            test.assertTrue(!BuiltInRegistries.ITEM.containsKey(Adventure_long.id(removed)), "Removed item is absent: " + removed);
        test.succeed();
    }
}
