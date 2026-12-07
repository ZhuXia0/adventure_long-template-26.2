package com.adventure_long.client;

import com.adventure_long.XiaoFungEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class XiaoFungRenderer extends GeoEntityRenderer<XiaoFungEntity,LivingEntityRenderState>{
    public XiaoFungRenderer(EntityRendererProvider.Context context){super(context,new XiaoFungGeoModel());shadowRadius=1.8f;}
    @Override protected float getDeathMaxRotation(GeoRenderState state){return 0;}
}
