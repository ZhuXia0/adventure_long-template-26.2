package com.adventure_long.client;
import com.adventure_long.*;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
public final class ZhongSuGeoModel extends GeoModel<ZhongSuEntity>{
 @Override public Identifier getModelResource(GeoRenderState state){return Adventure_long.id("entity/zhong_su");}
 @Override public Identifier getTextureResource(GeoRenderState state){int skin=state.getOrDefaultGeckolibData(ZhongSuRenderer.CHARGE_SKIN,0);return Adventure_long.id("textures/entity/zhong_su"+(skin==0?"":"_charge_"+skin)+".png");}
 @Override public Identifier getAnimationResource(ZhongSuEntity entity){return Adventure_long.id("entity/zhong_su");}
}
