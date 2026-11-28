package com.adventure_long;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class TalismanCreativeTab {
	private TalismanCreativeTab() { }

	public static final CreativeModeTab TALISMANS = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
		Adventure_long.id("talismans"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.adventure_long.talismans"))
			.icon(() -> new ItemStack(TalismanItems.DRAGON_TALISMAN))
			.displayItems((parameters, output) -> {
				output.accept(TalismanItems.RAT_TALISMAN);
				output.accept(TalismanItems.OX_TALISMAN);
				output.accept(TalismanItems.TIGER_TALISMAN);
				output.accept(TalismanItems.RABBIT_TALISMAN);
				output.accept(TalismanItems.DRAGON_TALISMAN);
				output.accept(TalismanItems.SNAKE_TALISMAN);
				output.accept(TalismanItems.HORSE_TALISMAN);
				output.accept(TalismanItems.GOAT_TALISMAN);
				output.accept(TalismanItems.MONKEY_TALISMAN);
				output.accept(TalismanItems.ROOSTER_TALISMAN);
				output.accept(TalismanItems.DOG_TALISMAN);
				output.accept(TalismanItems.PIG_TALISMAN);
				output.accept(LudwigShieldItem.ITEM);
				output.accept(TalismanWorkbenchBlock.ITEM);
				output.accept(BandolierItem.ITEM);
				output.accept(PankuBoxItem.ITEM);
				output.accept(KunSummoningBlocks.KUN_STONE_ITEM);
				output.accept(PoKongContent.GEN_STONE_ITEM);
				output.accept(PoKongContent.MOUNTAIN_SHARD);
				output.accept(PoKongContent.PO_KONG_CORE);
				output.accept(PoKongContent.GEN_STONE_SHARD);
				output.accept(DaiGuiContent.HORN);
				output.accept(DaiGuiContent.KUN_FRAGMENT);
				output.accept(DaiGuiContent.EARTH_CORE_CRYSTAL);
				output.accept(DaiGuiContent.CORE);
				output.accept(DaiGuiContent.FLOWER_DEMON_CHI);
				output.accept(DrumDemonChiItem.ITEM);
				output.accept(ImmortalArmor.HELMET);
				output.accept(ImmortalArmor.CHESTPLATE);
				output.accept(ImmortalArmor.LEGGINGS);
				output.accept(ImmortalArmor.BOOTS);
			})
			.build());

	public static void register() { }
}
