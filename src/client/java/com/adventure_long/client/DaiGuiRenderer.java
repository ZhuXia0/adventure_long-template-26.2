package com.adventure_long.client;

import com.adventure_long.DaiGuiEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class DaiGuiRenderer extends GeoEntityRenderer<DaiGuiEntity, LivingEntityRenderState> {
	public DaiGuiRenderer(EntityRendererProvider.Context context) {
		super(context, new DaiGuiGeoModel());
		shadowRadius = 1.25f;
	}
	// The authored collapse animation already rotates and lowers the body.
	@Override protected float getDeathMaxRotation(GeoRenderState state) { return 0; }
}
