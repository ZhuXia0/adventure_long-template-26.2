package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.DaiGuiEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class DaiGuiGeoModel extends GeoModel<DaiGuiEntity> {
    @Override public Identifier getModelResource(GeoRenderState state) {
        return Adventure_long.id("entity/dai_gui");
    }
    @Override public Identifier getTextureResource(GeoRenderState state) {
        return Adventure_long.id("textures/entity/dai_gui.png");
    }
    @Override public Identifier getAnimationResource(DaiGuiEntity entity) {
        return Adventure_long.id("entity/dai_gui");
    }
}
