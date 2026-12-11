package com.adventure_long.client.mixin;

import com.adventure_long.Adventure_long;
import com.adventure_long.BaiTzaEntity;
import com.adventure_long.DaiGuiEntity;
import com.adventure_long.HsiWuEntity;
import com.adventure_long.PankuTarget;
import com.adventure_long.PoKongEntity;
import com.adventure_long.XiaoFungEntity;
import com.adventure_long.ZhongSuEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

@Mixin(BossHealthOverlay.class)
abstract class PankuBossTitleMixin {
    @Shadow @Final private Map<UUID, LerpingBossEvent> events;
    @Shadow @Final private Minecraft minecraft;
    @Shadow private void extractBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event) {}

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void adventureLong$drawArtTitles(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (events.isEmpty() || minecraft.level == null) return;

        Map<UUID, PankuTarget> targets = new HashMap<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            PankuTarget target = targetFor(entity);
            if (target != null) targets.put(entity.getUUID(), target);
        }
        if (targets.isEmpty() || events.keySet().stream().noneMatch(targets::containsKey)) return;

        callback.cancel();
        graphics.nextStratum();
        int centerX = graphics.guiWidth() / 2;
        int y = 4;
        String language = minecraft.getLanguageManager().getSelected();
        String suffix = language.startsWith("zh") ? "zh" : "en";

        for (LerpingBossEvent event : events.values()) {
            PankuTarget target = targets.get(event.getId());
            if (target == null) {
                graphics.centeredText(minecraft.font, event.getName(), centerX, y + 4, -1);
                extractBar(graphics, centerX - 91, y + 17, event);
            } else {
                Identifier texture = Adventure_long.id("textures/gui/panku_titles/"
                        + target.titleTextureKey() + "_" + suffix + ".png");
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, centerX - 52, y,
                        0, 0, 104, 26, 512, 128, 512, 128);
                extractBar(graphics, centerX - 91, y + 28, event);
            }
            y += 36;
            if (y >= graphics.guiHeight() / 3) break;
        }
    }

    private static PankuTarget targetFor(Entity entity) {
        if (entity instanceof DaiGuiEntity) return PankuTarget.DAI_GUI;
        if (entity instanceof PoKongEntity) return PankuTarget.PO_KONG;
        if (entity instanceof XiaoFungEntity) return PankuTarget.XIAO_FUNG;
        if (entity instanceof BaiTzaEntity) return PankuTarget.BAI_TZA;
        if (entity instanceof ZhongSuEntity) return PankuTarget.ZHONG_SU;
        if (entity instanceof HsiWuEntity) return PankuTarget.HSI_WU;
        return null;
    }
}
