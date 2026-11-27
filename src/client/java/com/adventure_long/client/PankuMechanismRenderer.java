package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.PankuMechanismEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class PankuMechanismRenderer implements BlockEntityRenderer<PankuMechanismEntity,PankuMechanismRenderer.State> {
    private static final Identifier TEXTURE=Adventure_long.id("textures/block/panku_box.png");
    private final ModelPart root;
    public static final class State extends BlockEntityRenderState { public float angle; }
    public PankuMechanismRenderer(BlockEntityRendererProvider.Context context){root=PankuBoxModel.createLayer().bakeRoot();}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(PankuMechanismEntity entity,State state,float partialTick,Vec3 cameraPosition,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderer.super.extractRenderState(entity,state,partialTick,cameraPosition,overlay);
        state.angle=entity.previousAngle+(entity.angle-entity.previousAngle)*partialTick;
    }
    @Override public void submit(State state,PoseStack poses,SubmitNodeCollector collector,CameraRenderState camera){
        poses.pushPose();
        poses.translate(0.5,0,0.5);
        poses.scale(1.0F/16,-1.0F/16,-1.0F/16);
        // Upper half moves smoothly between exact 45-degree trigram detents.
        root.getChild("upper_ring").yRot=(float)Math.toRadians(state.angle);
        collector.submitModelPart(root,poses,net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutCull(TEXTURE),
                state.lightCoords,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,null);
        poses.popPose();
    }
}
