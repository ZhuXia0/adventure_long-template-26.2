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
				// Utility and crafting
				output.accept(BandolierItem.ITEM);
				output.accept(LudwigShieldItem.ITEM);
				output.accept(PankuBoxItem.ITEM);
				output.accept(TalismanWorkbenchBlock.ITEM);
				output.accept(DriedPufferfishItem.ITEM);
				output.accept(HsiWuContent.COLLECTION);
				output.accept(HsiWuContent.SEVERED_TAIL);
				output.accept(HsiWuContent.WINGS);
				output.accept(HsiWuContent.SKY_CORE);
				output.accept(HsiWuContent.QIAN_STONE_SHARD);
				output.accept(FluteDemonChiItem.ITEM);
				// Demon chi: earth, mountain, wind, water, thunder
				output.accept(DaiGuiContent.FLOWER_DEMON_CHI);
				output.accept(DrumDemonChiItem.ITEM);
				output.accept(FanDemonChiItem.ITEM);
				output.accept(GourdDemonChiItem.ITEM);
				output.accept(ClapperDemonChiItem.ITEM);
				// Immortal armor
				output.accept(ImmortalArmor.HELMET);
				output.accept(ImmortalArmor.CHESTPLATE);
				output.accept(ImmortalArmor.LEGGINGS);
				output.accept(ImmortalArmor.BOOTS);
				// Summoning stones in matching boss order
				output.accept(KunSummoningBlocks.KUN_STONE_ITEM);
				output.accept(PoKongContent.GEN_STONE_ITEM);
				output.accept(XiaoFungContent.XUN_STONE_ITEM);
				output.accept(DuiStoneContent.DUI_STONE_ITEM);
				output.accept(ZhenQianStoneContent.ZHEN_STONE_ITEM);
				output.accept(ZhenQianStoneContent.QIAN_STONE_ITEM);
				// Boss materials: core, body materials, trigram fragment
				output.accept(DaiGuiContent.CORE);
				output.accept(DaiGuiContent.HORN);
				output.accept(DaiGuiContent.EARTH_CORE_CRYSTAL);
				output.accept(DaiGuiContent.KUN_FRAGMENT);
				output.accept(PoKongContent.PO_KONG_CORE);
				output.accept(PoKongContent.MOUNTAIN_SHARD);
				output.accept(PoKongContent.GEN_STONE_SHARD);
				output.accept(XiaoFungContent.XIAO_FUNG_CORE);
				output.accept(XiaoFungContent.WIND_HIDE);
				output.accept(XiaoFungContent.XUN_STONE_SHARD);
				output.accept(BaiTzaContent.BAI_TZA_CORE);
				output.accept(BaiTzaContent.WATER_MEMBRANE);
				output.accept(BaiTzaContent.DUI_STONE_SHARD);
				output.accept(ZhongSuContent.CORE);
				output.accept(ZhongSuContent.CONDUCTIVE_ARMOR);
				output.accept(ZhongSuContent.ZHEN_SHARD);
				// Shadow ninja items
				output.accept(DriedPufferfishItem.MAGIC_DUST);
				output.accept(ShadowNinjaContent.SHURIKEN);
				output.accept(DemonTattoo.ITEM);
				output.accept(ShadowNinjaContent.SPAWN_EGG);
			})
			.build());

	public static void register() { }
}
