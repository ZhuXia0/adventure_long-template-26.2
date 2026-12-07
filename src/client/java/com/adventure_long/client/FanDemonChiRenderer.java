package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.FanDemonChiItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class FanDemonChiRenderer extends GeoItemRenderer<FanDemonChiItem>{
    public FanDemonChiRenderer(){super(new GeoModel<FanDemonChiItem>(){
        @Override public Identifier getModelResource(GeoRenderState s){return Adventure_long.id("item/fan_demon_chi");}
        @Override public Identifier getTextureResource(GeoRenderState s){return Adventure_long.id("textures/item/fan_demon_chi_model.png");}
        @Override public Identifier getAnimationResource(FanDemonChiItem i){return Adventure_long.id("item/fan_demon_chi");}
    });}
    @Override public void captureDefaultRenderState(FanDemonChiItem item,RenderData data,GeoRenderState state,float partialTick){
        super.captureDefaultRenderState(item,data,state,partialTick);
        state.addGeckolibData(FanDemonChiItem.OPEN_RENDER,data.itemStack().getOrDefault(FanDemonChiItem.OPEN,false));
    }
    public static void register(){
        GeoRenderProvider provider=new GeoRenderProvider(){
            private FanDemonChiRenderer renderer;
            @Override public GeoItemRenderer<?> getGeoItemRenderer(){if(renderer==null)renderer=new FanDemonChiRenderer();return renderer;}
        };
        FanDemonChiItem.RENDERER_PROVIDER=()->provider;
    }
}
