package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.HsiWuEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class HsiWuRenderer extends GeoEntityRenderer<HsiWuEntity, LivingEntityRenderState> {
    private static final DataTicket<Boolean> TAIL_SEVERED = DataTicket.create("hsi_wu_tail_severed", Boolean.class);

    @Override public void captureDefaultRenderState(HsiWuEntity entity, Void related, LivingEntityRenderState state, float partial) {
        super.captureDefaultRenderState(entity, related, state, partial);
        ((GeoRenderState) state).addGeckolibData(TAIL_SEVERED, entity.tailSevered());
    }

    @Override public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> pass) {
        super.adjustRenderPose(pass);
        if (Boolean.TRUE.equals(((GeoRenderState) pass.renderState()).getGeckolibData(TAIL_SEVERED)))
            pass.addBoneUpdater((info, snapshots) -> snapshots.ifPresent("tail_01", tail -> {
                tail.skipRender(true);
                tail.skipChildrenRender(true);
            }));
    }

    public HsiWuRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override public Identifier getModelResource(GeoRenderState state) {
                return Adventure_long.id("entity/hsi_wu");
            }

            @Override public Identifier getTextureResource(GeoRenderState state) {
                return Adventure_long.id("textures/entity/hsi_wu.png");
            }

            @Override public Identifier getAnimationResource(HsiWuEntity entity) {
                return Adventure_long.id("entity/hsi_wu");
            }
        });
        shadowRadius = .55f;
    }
}
