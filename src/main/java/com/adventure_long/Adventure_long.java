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
		TalismanConfig.load();
		AbilityEffects.register();
		TalismanItems.bootstrap();
		ShieldComponents.register();
		LudwigShieldItem.register();
		TalismanWorkbenchBlock.register();
		TalismanWorkbenchMenu.register();
		HandAbilities.register();
		FormNetworking.register();
		PigFiring.register();
		BandolierItem.register();
		BandolierMenu.register();
		BandolierNetworking.register();
		TalismanCreativeTab.register();
		TalismanHunt.register();
		TalismanAdvancements.register();
		DaiGuiContent.register();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
