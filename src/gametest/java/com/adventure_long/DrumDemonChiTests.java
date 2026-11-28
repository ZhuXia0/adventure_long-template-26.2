package com.adventure_long;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;

public final class DrumDemonChiTests {
    @GameTest(maxTicks=10)
    public void exactDrumRecipe(GameTestHelper test){
        var recipe=(CraftingRecipe)test.getLevel().getServer().getRecipeManager().byKey(
            ResourceKey.create(Registries.RECIPE,Adventure_long.id("drum_demon_chi"))).orElseThrow().value();
        var s=PoKongContent.MOUNTAIN_SHARD;var r=PoKongContent.GEN_STONE_SHARD;
        var input=CraftingInput.of(3,3,List.of(new ItemStack(s),new ItemStack(Items.LEATHER),new ItemStack(s),
            new ItemStack(r),new ItemStack(PoKongContent.PO_KONG_CORE),new ItemStack(r),
            new ItemStack(s),new ItemStack(Items.LEATHER),new ItemStack(s)));
        test.assertTrue(recipe.matches(input,test.getLevel()),"Exact 4 shards, 2 leather, 2 runes and core recipe must match");
        test.assertTrue(recipe.assemble(input).is(DrumDemonChiItem.ITEM),"Recipe must make Drum Demon Chi");
        test.succeed();
    }

    @GameTest(structure="adventure_long_test:arena",maxTicks=40,skyAccess=true)
    public void beatBeforeWaveRangeAndSharedCooldown(GameTestHelper test){
        var player=test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(test.absoluteVec(new Vec3(30,5,30)));
        var stack=new ItemStack(DrumDemonChiItem.ITEM);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var near=test.spawnWithNoFreeWill(EntityTypes.ZOMBIE,30,5,31);
        var edge=test.spawnWithNoFreeWill(EntityTypes.ZOMBIE,30,5,32);
        var far=test.spawnWithNoFreeWill(EntityTypes.ZOMBIE,30,5,33);
        var passive=test.spawnWithNoFreeWill(EntityTypes.COW,30,5,34);
        near.setPos(player.position().add(2,0,0));edge.setPos(player.position().add(20,0,0));
        far.setPos(player.position().add(20.05,0,0));passive.setPos(player.position().add(3,0,0));
        for(var mob:List.of(near,edge,far,passive))mob.setNoGravity(true);
        DrumDemonChiItem.ITEM.use(test.getLevel(),player,InteractionHand.MAIN_HAND);
        test.assertTrue(player.getCooldowns().isOnCooldown(stack),"30 second cooldown starts at activation");
        test.assertFalse(near.hasEffect(ConfusionEffect.TYPE),"Effect must wait until the drum animation finishes");
        player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(DrumDemonChiItem.ITEM));
        test.assertTrue(player.getCooldowns().isOnCooldown(player.getOffhandItem()),"Both hands share the cooldown");
        for(int i=0;i<599;i++)player.getCooldowns().tick();
        test.assertTrue(player.getCooldowns().isOnCooldown(stack),"Cooldown must last 600 ticks");
        player.getCooldowns().tick();
        test.assertFalse(player.getCooldowns().isOnCooldown(stack),"Cooldown ends after 600 ticks");
        test.runAtTickTime(19,()->test.assertFalse(near.hasEffect(ConfusionEffect.TYPE),"No early pulse before tick 20"));
        test.runAtTickTime(22,()->{
            test.assertTrue(near.hasEffect(ConfusionEffect.TYPE)&&edge.hasEffect(ConfusionEffect.TYPE),"Near mobs and exact 20-block boundary must be affected");
            test.assertFalse(far.hasEffect(ConfusionEffect.TYPE)||passive.hasEffect(ConfusionEffect.TYPE),"Out-of-range and passive mobs must stay unaffected");
            test.assertTrue(near.getEffect(ConfusionEffect.TYPE).getDuration()>=396,"Confusion must last 400 ticks");
            test.assertTrue(stack.getCount()==1,"Drum must be reusable");
            for(var mob:List.of(near,edge,far,passive))mob.discard();test.succeed();
        });
    }

    @GameTest(structure="adventure_long_test:arena",maxTicks=15,skyAccess=true)
    public void confusionBuffsRetargetsProtectsPlayersAndExcludesBosses(GameTestHelper test){
        var player=test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(test.absoluteVec(new Vec3(50,10,50)));
        var zombie=test.spawnWithNoFreeWill(EntityTypes.ZOMBIE,50,10,51);
        var cow=test.spawnWithNoFreeWill(EntityTypes.COW,50,10,52);
        zombie.setPos(player.position().add(2,0,0));cow.setPos(player.position().add(3,0,0));
        double attack=zombie.getAttributeValue(Attributes.ATTACK_DAMAGE),speed=zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
        zombie.setTarget(player);
        zombie.addEffect(new MobEffectInstance(ConfusionEffect.TYPE,400));
        test.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE)-attack*1.5)<.0001,"Confusion gives 50% attack");
        test.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed*1.3)<.0001,"Confusion gives 30% speed");
        ConfusionEffect.enforceTarget(zombie);
        test.assertTrue(zombie.getTarget()==cow,"Confused mob must attack a nearby non-player target");
        zombie.setTarget(player);
        test.assertTrue(zombie.getTarget()==null&&!zombie.canAttack(player),"Revenge and targeting must not restore a player target");
        float health=player.getHealth();player.hurtServer(test.getLevel(),zombie.damageSources().mobAttack(zombie),4);
        test.assertTrue(player.getHealth()==health,"Confused mob damage must not harm players");
        var boss=PoKongContent.PO_KONG.create(test.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        var dai=DaiGuiContent.DAI_GUI.create(test.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        var wither=EntityTypes.WITHER.create(test.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        for(var immune:List.of(boss,dai,wither)){
            test.assertFalse(immune.addEffect(new MobEffectInstance(ConfusionEffect.TYPE,400)),"Bosses must reject confusion even through direct effect application");
            immune.discard();
        }
        zombie.removeEffect(ConfusionEffect.TYPE);
        test.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE)-attack)<.0001
            &&Math.abs(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed)<.0001,"Removing confusion restores original attributes");
        zombie.discard();cow.discard();test.succeed();
    }

    @GameTest(structure="adventure_long_test:arena",maxTicks=35,skyAccess=true)
    public void expiredConfusionReleasesForcedTarget(GameTestHelper test){
        var zombie=test.spawnWithNoFreeWill(EntityTypes.ZOMBIE,80,5,80);
        var cow=test.spawnWithNoFreeWill(EntityTypes.COW,82,5,80);
        zombie.setNoGravity(true);cow.setNoGravity(true);zombie.setNoAi(false);
        zombie.addEffect(new MobEffectInstance(ConfusionEffect.TYPE,12));
        test.runAtTickTime(4,()->test.assertTrue(zombie.getTarget()==cow,"Confusion must override normal AI target selection"));
        test.runAtTickTime(24,()->{
            test.assertFalse(zombie.hasEffect(ConfusionEffect.TYPE),"Effect must expire normally");
            test.assertTrue(zombie.getTarget()!=cow,"Expired confusion must release its forced target");
            zombie.discard();cow.discard();test.succeed();
        });
    }
}
