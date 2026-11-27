package com.adventure_long;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;

/** Exercise real loaded loot tables rather than checking only the JSON shape. */
public final class KunPalaceLootTests {
    private static final Set<Item> GEAR = Set.of(Items.DIAMOND_HELMET,Items.DIAMOND_CHESTPLATE,
        Items.DIAMOND_LEGGINGS,Items.DIAMOND_BOOTS,Items.DIAMOND_SWORD,Items.DIAMOND_AXE,
        Items.DIAMOND_PICKAXE,Items.DIAMOND_SHOVEL,Items.DIAMOND_HOE);

    @GameTest(maxTicks=40)
    public void premiumRewardsAreScarceButCommonAcrossEveryTheme(GameTestHelper test) {
        var params = new LootParams.Builder(test.getLevel())
            .withParameter(LootContextParams.ORIGIN,test.absoluteVec(new Vec3(3,2,3)))
            .create(LootContextParamSets.CHEST);
        Set<Object> seenEnchantments = new HashSet<>();
        Set<Item> seenGear = new HashSet<>();
        for (String theme : new String[]{"zombie","husk","skeleton","stray","bogged","parched","wither_skeleton"}) {
            var key = ResourceKey.create(Registries.LOOT_TABLE,Adventure_long.id("chests/kun_palace/"+theme));
            var table = test.getLevel().getServer().reloadableRegistries().getLootTable(key);
            int rewarded=0,books=0,equipment=0;
            for (int seed=1;seed<=400;seed++) {
                var items = table.getRandomItems(params, 9137L*seed+theme.hashCode());
                int premium=0;
                for (var stack : items) {
                    if (GEAR.contains(stack.getItem())) {
                        premium+=stack.getCount();equipment+=stack.getCount();seenGear.add(stack.getItem());
                    } else if (stack.is(Items.ENCHANTED_BOOK)) {
                        premium+=stack.getCount();books+=stack.getCount();
                        var enchantments=stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS,ItemEnchantments.EMPTY);
                        test.assertTrue(!enchantments.isEmpty(),"Reward book has a real enchantment: "+theme);
                        for (var entry : enchantments.entrySet()) {
                            int level=entry.getIntValue();
                            test.assertTrue(level>=entry.getKey().value().getMinLevel()
                                && level<=entry.getKey().value().getMaxLevel(),"Random book level is legal");
                            seenEnchantments.add(entry.getKey());
                        }
                    }
                }
                test.assertTrue(premium<=1,"At most one extra premium reward per chest: "+theme);
                test.assertTrue(!items.isEmpty(),"Original theme supplies still generate: "+theme);
                if(premium==1)rewarded++;
            }
            test.assertTrue(rewarded>=280 && rewarded<=360,"Premium reward rate remains near 80%: "+theme+" "+rewarded+"/400");
            test.assertTrue(books>0 && equipment>0,"Both books and equipment appear: "+theme);
        }
        test.assertTrue(seenGear.size()==GEAR.size(),"Every diamond equipment type is reachable");
        test.assertTrue(seenEnchantments.size()>=8,"Books have varied random enchantments");
        test.succeed();
    }
}
