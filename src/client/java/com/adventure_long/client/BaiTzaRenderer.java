package com.adventure_long.client;

import com.adventure_long.BaiTzaEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class BaiTzaRenderer extends GeoEntityRenderer<BaiTzaEntity,LivingEntityRenderState>{
    public static final com.geckolib.constant.dataticket.DataTicket<Boolean> COMBAT_FACE=
        com.geckolib.constant.dataticket.DataTicket.create("bai_tza_combat_face",Boolean.class);
    public static final com.geckolib.constant.dataticket.DataTicket<Boolean> DEMONIC_FACE=
        com.geckolib.constant.dataticket.DataTicket.create("bai_tza_demonic_face",Boolean.class);
    @Override public void captureDefaultRenderState(BaiTzaEntity entity,Void related,LivingEntityRenderState state,float partialTick){
        ((GeoRenderState)state).addGeckolibData(COMBAT_FACE,entity.combatActive());
        ((GeoRenderState)state).addGeckolibData(DEMONIC_FACE,entity.getHealth()<=entity.getMaxHealth()*.5f);
        super.captureDefaultRenderState(entity,related,state,partialTick);
    }
    @Override public net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state,net.minecraft.resources.Identifier texture){
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
    }
    public BaiTzaRenderer(EntityRendererProvider.Context context){super(context,new BaiTzaGeoModel());shadowRadius=1.8f;}
    @Override protected float getDeathMaxRotation(GeoRenderState state){return 0;}
}

