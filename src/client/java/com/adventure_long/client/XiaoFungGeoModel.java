package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.XiaoFungEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class XiaoFungGeoModel extends GeoModel<XiaoFungEntity>{
    @Override public Identifier getModelResource(GeoRenderState state){return Adventure_long.id("entity/xiao_fung");}
    @Override public Identifier getTextureResource(GeoRenderState state){return Adventure_long.id("textures/entity/xiao_fung.png");}
    @Override public Identifier getAnimationResource(XiaoFungEntity entity){return Adventure_long.id("entity/xiao_fung");}
}
