package com.adventure_long.client;

import net.fabricmc.api.ClientModInitializer;
import com.adventure_long.Adventure_long;
import com.adventure_long.BandolierMenu;
import com.adventure_long.BandolierNetworking;
import com.adventure_long.BandolierSelectionNetworking;
import com.adventure_long.TalismanContext;
import com.adventure_long.TalismanWorkbenchMenu;
import com.adventure_long.DaiGuiContent;
import net.minecraft.client.renderer.entity.EntityRenderers;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import org.lwjgl.glfw.GLFW;

public class Adventure_longClient implements ClientModInitializer {
	public static KeyMapping selectTalismanKey;
	private boolean checkedKeyConflicts;
	@Override
	public void onInitializeClient() {
		AbilityEffectsClient.register();
		GourdMiningClient.register();
		DrumDemonChiRenderer.register();
		FanDemonChiRenderer.register();
		HsiWuEquipmentRenderer.register();
		HsiWuWingInput.register();
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
            com.adventure_long.PankuMechanismBlock.TYPE,PankuMechanismRenderer::new);
		KeyMapping.Category talismanKeys = KeyMapping.Category.register(Adventure_long.id("adventure_long"));
		GoatCamera.register(talismanKeys);
		MonkeyFormClient.register();
		TalismanCooldownClient.register();
		PigFiringClient.register();
		BandolierHud.register();
		MenuScreens.register(BandolierMenu.TYPE, BandolierScreen::new);
		MenuScreens.register(TalismanWorkbenchMenu.TYPE, TalismanWorkbenchScreen::new);
		EntityRenderers.register(DaiGuiContent.DAI_GUI, DaiGuiRenderer::new);
		EntityRenderers.register(com.adventure_long.PoKongContent.PO_KONG, PoKongRenderer::new);
		EntityRenderers.register(com.adventure_long.XiaoFungContent.XIAO_FUNG, XiaoFungRenderer::new);
		EntityRenderers.register(com.adventure_long.BaiTzaContent.BAI_TZA, BaiTzaRenderer::new);
		EntityRenderers.register(com.adventure_long.ZhongSuContent.ZHONG_SU, ZhongSuRenderer::new);
		EntityRenderers.register(com.adventure_long.HsiWuContent.HSI_WU, HsiWuRenderer::new);
		EntityRenderers.register(com.adventure_long.ShadowNinjaContent.NINJA, ShadowNinjaRenderer::new);
		EntityRenderers.register(com.adventure_long.ShadowNinjaContent.SHURIKEN_ENTITY, net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.adventure_long.open_bandolier", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B,
			talismanKeys));
		selectTalismanKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.adventure_long.select_talisman", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, talismanKeys));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!checkedKeyConflicts && client.options != null) {
				checkedKeyConflicts = true;
				for (KeyMapping other : client.options.keyMappings) {
					if (other != key && (other.same(key) || other.getDefaultKey().equals(key.getDefaultKey())))
						Adventure_long.LOGGER.warn("Bandolier key conflicts with {}", other.getName());
				}
				for (KeyMapping other : client.options.keyMappings) {
					if (other != selectTalismanKey && (other.same(selectTalismanKey)
						|| other.getDefaultKey().equals(selectTalismanKey.getDefaultKey())))
						Adventure_long.LOGGER.warn("Talisman selection key conflicts with {}", other.getName());
				}
			}
			while (key.consumeClick()) {
				if (client.player != null) ClientPlayNetworking.send(new BandolierNetworking.OpenRequest());
			}
		});
	}

	public static boolean selecting() {
		Minecraft client = Minecraft.getInstance();
		return selectTalismanKey != null && selectTalismanKey.isDown() && client.player != null
			&& client.gui.screen() == null && client.player.isAlive() && !client.player.isSpectator()
			&& TalismanContext.wearingBandolier(client.player);
	}
}
