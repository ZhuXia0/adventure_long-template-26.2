package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.PoKongEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class PoKongGeoModel extends GeoModel<PoKongEntity> {
    @Override public Identifier getModelResource(GeoRenderState state) {
        return Adventure_long.id("entity/po_kong");
    }
    @Override public Identifier getTextureResource(GeoRenderState state) {
        return Adventure_long.id("textures/entity/po_kong.png");
    }
    @Override public Identifier getAnimationResource(PoKongEntity entity) {
        return Adventure_long.id("entity/po_kong");
    }
}
