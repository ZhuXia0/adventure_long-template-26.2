package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.BaiTzaEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class BaiTzaGeoModel extends GeoModel<BaiTzaEntity>{
    @Override public Identifier getModelResource(GeoRenderState state){return Adventure_long.id(
        state.getOrDefaultGeckolibData(BaiTzaRenderer.DEMONIC_FACE,false)?"entity/bai_tza_demonic":
        state.getOrDefaultGeckolibData(BaiTzaRenderer.COMBAT_FACE,false)?"entity/bai_tza_fury":"entity/bai_tza");}
    @Override public Identifier getTextureResource(GeoRenderState state){return Adventure_long.id(
        state.getOrDefaultGeckolibData(BaiTzaRenderer.DEMONIC_FACE,false)?"textures/entity/bai_tza_demonic.png":
        state.getOrDefaultGeckolibData(BaiTzaRenderer.COMBAT_FACE,false)?"textures/entity/bai_tza_combat.png":"textures/entity/bai_tza.png");}
    @Override public Identifier getAnimationResource(BaiTzaEntity entity){return Adventure_long.id("entity/bai_tza");}
}

