package com.adventure_long;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.adventure_long.mixin.ImmortalEffectAccessor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

public final class ImmortalArmorTests {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final Item[] ITEMS = {ImmortalArmor.HELMET,ImmortalArmor.CHESTPLATE,ImmortalArmor.LEGGINGS,ImmortalArmor.BOOTS};
    private static void equip(Player player) {
        for (int n=0;n<4;n++) player.setItemSlot(SLOTS[n],new ItemStack(ITEMS[n]));
    }
    private static void value(GameTestHelper test,double actual,double expected,String message) {
        test.assertTrue(Math.abs(actual-expected)<0.00001,message+": "+actual+" expected "+expected);
    }

    @GameTest(maxTicks=20)
    public void attributesDurabilityAndEnchantments(GameTestHelper test) {
        int[] defense={2,6,5,3},durability={330,480,450,390};
        double[] knockback={0.10,0.20,0.15,0.15},explosion={0.10,0.20,0.10,0.10};
        var registry=test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var protection=registry.getOrThrow(Enchantments.PROTECTION);
        var unbreaking=registry.getOrThrow(Enchantments.UNBREAKING);
        var mending=registry.getOrThrow(Enchantments.MENDING);
        for (int n=0;n<4;n++) {
            var player=test.makeMockPlayer(GameType.SURVIVAL);
            var stack=new ItemStack(ITEMS[n]);
            test.assertTrue(stack.getMaxDamage()==durability[n],"Exact durability for "+SLOTS[n]);
            test.assertTrue(stack.get(DataComponents.EQUIPPABLE).slot()==SLOTS[n],"Correct native armor slot");
            test.assertTrue(stack.isEnchantable(),"Native enchanting table eligibility");
            test.assertTrue(protection.value().canEnchant(stack) && unbreaking.value().canEnchant(stack)
                && mending.value().canEnchant(stack),"Protection, Unbreaking and Mending supported");
            test.assertTrue(stack.isValidRepairItem(new ItemStack(Items.LAPIS_LAZULI)),"Lapis repairs the equipment");
            stack.enchant(protection,4);
            test.assertTrue(stack.isEnchanted(),"Native stored enchantment data");
            player.setItemSlot(SLOTS[n],stack);
            player.tick();
            value(test,player.getAttributeValue(Attributes.ARMOR),defense[n],"Piece armor");
            value(test,player.getAttributeValue(Attributes.ARMOR_TOUGHNESS),2,"Piece toughness");
            value(test,player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),knockback[n],"Piece knockback resistance");
            value(test,player.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE),explosion[n],"Piece explosion knockback resistance");
        }
        var player=test.makeMockPlayer(GameType.SURVIVAL);
        equip(player);player.tick();
        value(test,player.getAttributeValue(Attributes.ARMOR),16,"Set armor");
        value(test,player.getAttributeValue(Attributes.ARMOR_TOUGHNESS),8,"Set toughness");
        value(test,player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),0.60,"Set knockback resistance");
        value(test,player.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE),0.50,"Set explosion knockback resistance");
        test.assertTrue(registry.getOrThrow(Enchantments.RESPIRATION).value().canEnchant(new ItemStack(ImmortalArmor.HELMET)),"Helmet-specific enchantment");
        test.assertTrue(registry.getOrThrow(Enchantments.FEATHER_FALLING).value().canEnchant(new ItemStack(ImmortalArmor.BOOTS)),"Boot-specific enchantment");
        test.assertTrue(!registry.getOrThrow(Enchantments.RESPIRATION).value().canEnchant(new ItemStack(ImmortalArmor.BOOTS)),"Armor slot enchantment restriction");
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void recipesAllowVerticalMovement(GameTestHelper test) {
        var recipes=test.getLevel().getServer().getRecipeManager();
        Item h=DaiGuiContent.HORN,c=DaiGuiContent.EARTH_CORE_CRYSTAL,l=Items.LAPIS_LAZULI,b=Items.LAPIS_BLOCK,g=Items.GOLD_BLOCK;
        Item[][] patterns={
            {b,h,b,l,Items.AIR,l},
            {g,Items.AIR,g,l,c,l,l,b,l},
            {Items.GOLD_INGOT,g,Items.GOLD_INGOT,l,Items.AIR,l,l,Items.AIR,l},
            {l,Items.AIR,l,Items.OBSIDIAN,Items.AIR,Items.OBSIDIAN}};
        String[] names={"helmet","chestplate","leggings","boots"};
        for(int n=0;n<4;n++) {
            var key=ResourceKey.create(Registries.RECIPE,Adventure_long.id("immortal_"+names[n]));
            var recipe=(CraftingRecipe)recipes.byKey(key).orElseThrow().value();
            for(int offset=0;offset<=(patterns[n].length==6?1:0);offset++) {
                List<ItemStack> grid=new ArrayList<>();
                for(int j=0;j<9;j++)grid.add(ItemStack.EMPTY);
                for(int j=0;j<patterns[n].length;j++)grid.set(offset*3+j,new ItemStack(patterns[n][j]));
                var input=CraftingInput.of(3,3,grid);
                test.assertTrue(recipe.matches(input,test.getLevel()),"Recipe shape / vertical shift "+names[n]+" "+offset);
                test.assertTrue(recipe.assemble(input).is(ITEMS[n]),"Correct armor recipe output");
                var wrong=new ArrayList<>(grid);
                wrong.set(offset*3,new ItemStack(Items.DIRT));
                test.assertTrue(!recipe.matches(CraftingInput.of(3,3,wrong),test.getLevel()),"Wrong material rejected");
            }
        }
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void fullSetEffectsAndEveryMissingPiece(GameTestHelper test) {
        var player=test.makeMockPlayer(GameType.SURVIVAL);
        equip(player);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED,600,0));
        for(int n=0;n<4;n++) {
            ImmortalArmorEffects.tick(player);
            var resistance=player.getEffect(MobEffects.RESISTANCE);
            var jump=player.getEffect(MobEffects.JUMP_BOOST);
            test.assertTrue(resistance!=null && resistance.getAmplifier()==2 && resistance.isInfiniteDuration(),"Resistance III is infinite with full set");
            test.assertTrue(jump!=null && jump.getAmplifier()==1 && jump.isInfiniteDuration(),"Jump Boost II is infinite with full set");
            player.setItemSlot(SLOTS[n],ItemStack.EMPTY);
            ImmortalArmorEffects.tick(player);
            test.assertTrue(!player.hasEffect(MobEffects.RESISTANCE) && !player.hasEffect(MobEffects.JUMP_BOOST),"Removing "+SLOTS[n]+" clears both set effects");
            test.assertTrue(player.hasEffect(MobEffects.SPEED),"Unrelated potion retained");
            player.setItemSlot(SLOTS[n],new ItemStack(ITEMS[n]));
        }
        ImmortalArmorEffects.tick(player);
        player.removeAllEffects(); // Drinking milk, then retaining the complete set.
        ImmortalArmorEffects.tick(player);
        test.assertTrue(player.hasEffect(MobEffects.RESISTANCE) && player.hasEffect(MobEffects.JUMP_BOOST),"Milk does not disable a worn full set");
        player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.DIAMOND_HELMET));
        ImmortalArmorEffects.tick(player);
        test.assertTrue(!player.hasEffect(MobEffects.RESISTANCE) && !player.hasEffect(MobEffects.JUMP_BOOST),"Mixed armor cannot activate bonus");
        test.succeed();
    }

    @GameTest(maxTicks=20)
    public void potionEffectsAndPersistence(GameTestHelper test) {
        var player=test.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,600,0));
        equip(player);ImmortalArmorEffects.tick(player);
        // A weaker potion may mutate ambient and particle flags on the set effect.
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,800,1));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST,300,4));
        player.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
        ImmortalArmorEffects.tick(player);
        var resistance=player.getEffect(MobEffects.RESISTANCE);
        test.assertTrue(resistance!=null && !resistance.isInfiniteDuration(),"External resistance remains without infinite set effect");
        var jump=player.getEffect(MobEffects.JUMP_BOOST);
        test.assertTrue(jump!=null && jump.getAmplifier()==4 && !jump.isInfiniteDuration(),"Stronger Jump Boost potion retained");
        for(var effect=jump;effect!=null;effect=((ImmortalEffectAccessor)(Object)effect).adventureLong$getHiddenEffect())
            test.assertTrue(!(effect.isInfiniteDuration() && effect.getAmplifier()==1),"No hidden infinite set effect after unequip");
        var previous=new ImmortalArmorEffects.Previous(Optional.of(new MobEffectInstance(MobEffects.RESISTANCE,300,0)),123L);
        var ops=test.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var saved=ImmortalArmorEffects.Previous.CODEC.encodeStart(ops,previous).getOrThrow();
        var loaded=ImmortalArmorEffects.Previous.CODEC.parse(ops,saved).getOrThrow();
        test.assertTrue(loaded.since()==123 && loaded.effect().orElseThrow().getDuration()==300,"Ownership snapshot survives save/load codec");
        test.succeed();
    }
}
