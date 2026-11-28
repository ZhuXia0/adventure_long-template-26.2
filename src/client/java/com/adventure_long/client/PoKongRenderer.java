package com.adventure_long.client;

import com.adventure_long.PoKongEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class PoKongRenderer extends GeoEntityRenderer<PoKongEntity, LivingEntityRenderState> {
    public PoKongRenderer(EntityRendererProvider.Context context) {
        super(context, new PoKongGeoModel());
        shadowRadius = 2.8f;
    }
    @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0; }
}
