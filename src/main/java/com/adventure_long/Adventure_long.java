package com.adventure_long;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Adventure_long implements ModInitializer {
	public static final String MOD_ID = "adventure_long";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Both sides need the same range for real health and synchronized attributes.
		var health = (net.minecraft.world.entity.ai.attributes.RangedAttribute)
			net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH.value();
		((com.adventure_long.mixin.MaxHealthAttributeAccessor) health)
			.adventureLong$setMaxValue(Math.max(health.getMaxValue(), PoKongEntity.MAX_HEALTH));
		KunSummoningBlocks.register();
		DuiStoneContent.register();
		ZhenQianStoneContent.register();
		PoKongContent.register();
		XiaoFungContent.register();
		BaiTzaContent.register();
		ZhongSuContent.register();
		HsiWuContent.register();
		FluteDemonChiItem.register();
		GourdDemonChiItem.register();
		PankuBoxItem.register();
		FlowerDemonChiItem.register();
		DrumDemonChiItem.register();
		FanDemonChiItem.register();
		ClapperDemonChiItem.register();
		ImmortalArmor.register();
		PankuMechanismBlock.register();
		TalismanConfig.load();
		AbilityEffects.register();
		TalismanItems.bootstrap();
		BandolierComponents.register();
		ShieldComponents.register();
		LudwigShieldItem.register();
		TalismanWorkbenchBlock.register();
		DriedPufferfishItem.register();
		ShadowNinjaContent.register();
		DemonTattoo.register();
		TalismanWorkbenchMenu.register();
		HandAbilities.register();
		FormNetworking.register();
		PigFiring.register();
		BandolierItem.register();
		BandolierMenu.register();
		BandolierNetworking.register();
		BandolierSelectionNetworking.register();
		BandolierUseNetworking.register();
		TalismanCreativeTab.register();
		TalismanHunt.register();
		TalismanAdvancements.register();
		DaiGuiContent.register();
		com.adventure_long.worldgen.KunPalaceStructure.register();
		com.adventure_long.worldgen.GenShrineStructure.register();
		com.adventure_long.worldgen.XunCastleStructure.register();
		com.adventure_long.worldgen.DuiPalaceStructure.register();
		com.adventure_long.worldgen.ZhenCitadelStructure.register();
		com.adventure_long.worldgen.QianHouseStructure.register();
		com.adventure_long.arena.KunArenaManager.register();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
