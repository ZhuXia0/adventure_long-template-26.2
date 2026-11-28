package com.adventure_long;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.advancements.triggers.CriteriaTriggers;

public final class DemonAdvancementTests {
    @GameTest(structure="adventure_long_test:arena",maxTicks=20)
    public void drumResistanceDoesNotStackAndIsRemoved(GameTestHelper t) {
        var p=t.makeMockPlayer(GameType.SURVIVAL);
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(DrumDemonChiItem.ITEM));
        DrumDemonChiItem.reconcileKnockback(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0.5,"Main hand must grant 0.5 resistance");
        p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(DrumDemonChiItem.ITEM));
        DrumDemonChiItem.reconcileKnockback(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0.5,"Two drums must not stack");
        p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        DrumDemonChiItem.reconcileKnockback(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0.5,"Offhand must retain resistance");
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        DrumDemonChiItem.reconcileKnockback(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0,"Removing drum must remove resistance");
        t.succeed();
    }
    private static boolean done(GameTestHelper t,ServerPlayer p,String name) {
        var advancement=t.getLevel().getServer().getAdvancements().get(Adventure_long.id("demons/"+name));
        t.assertTrue(advancement!=null,"Missing demon advancement: "+name);
        return p.getAdvancements().getOrStartProgress(advancement).isDone();
    }
    private static void craft(ServerPlayer p,String recipe) {
        CriteriaTriggers.RECIPE_CRAFTED.trigger(p,net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.RECIPE,Adventure_long.id(recipe)),java.util.List.of());
    }
    @GameTest(structure="adventure_long_test:arena",maxTicks=20)
    public void demonCraftingAndKillCriteriaAreIndependent(GameTestHelper t) {
        var p=(ServerPlayer)t.makeMockServerPlayer(GameType.SURVIVAL);
        t.assertTrue(!done(t,p,"root"),"Root must require crafting");
        craft(p,"panku_box");
        t.assertTrue(done(t,p,"root"),"Pan Ku Box crafting must unlock the tab");
        for(String part:new String[]{"immortal_helmet","immortal_chestplate","immortal_leggings"})craft(p,part);
        t.assertTrue(!done(t,p,"immortal_armor"),"Three armor pieces must not complete the set");
        craft(p,"immortal_boots");
        t.assertTrue(done(t,p,"immortal_armor"),"All four crafted pieces must complete the armor branch");
        var boss=PoKongContent.PO_KONG.create(t.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(p,boss,p.damageSources().playerAttack(p));
        t.assertTrue(done(t,p,"defeat_po_kong")&&!done(t,p,"defeat_dai_gui"),"Po Kong kill must only credit Po Kong");
        var dai=DaiGuiContent.DAI_GUI.create(t.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(p,dai,p.damageSources().playerAttack(p));
        t.assertTrue(done(t,p,"defeat_dai_gui"),"Dai Gui kill must credit Dai Gui");
        for(String name:new String[]{"dai_gui","po_kong"}){
            t.assertTrue(!done(t,p,"summon_"+name),"Killing alone must not grant summon credit");
            DemonAdvancements.summoned(p,name);
            t.assertTrue(done(t,p,"summon_"+name),"Summon criterion must be awardable");
        }
        t.succeed();
    }
}
