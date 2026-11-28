package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.DrumDemonChiItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class DrumDemonChiRenderer extends GeoItemRenderer<DrumDemonChiItem> {
    public DrumDemonChiRenderer(){super(new GeoModel<DrumDemonChiItem>(){
        @Override public Identifier getModelResource(GeoRenderState state){return Adventure_long.id("item/drum_demon_chi");}
        @Override public Identifier getTextureResource(GeoRenderState state){return Adventure_long.id("textures/item/drum_demon_chi_model.png");}
        @Override public Identifier getAnimationResource(DrumDemonChiItem item){return Adventure_long.id("item/drum_demon_chi");}
    });}
    public static void register(){
        GeoRenderProvider provider=new GeoRenderProvider(){
            private DrumDemonChiRenderer renderer;
            @Override public GeoItemRenderer<?> getGeoItemRenderer(){
                // Fabric's client entrypoint runs before Minecraft constructs
                // ModelManager. GeoItemRenderer must be made on first render.
                if(renderer==null)renderer=new DrumDemonChiRenderer();
                return renderer;
            }
        };
        DrumDemonChiItem.RENDERER_PROVIDER=()->provider;
    }
}
