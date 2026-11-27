from pathlib import Path
R=Path.cwd();C=R/'src/client/java/com/adventure_long/client'
api=(R/'build/panku-model-api.txt').read_text(encoding='utf-8')
# Persist API probe for diagnostics. Use the exact standard render-state interfaces in 26.2.
(C/'PankuMechanismRenderer.java').write_text('''package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.PankuMechanismEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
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
        poses.scale(1,-1,-1);
        // Upper half moves smoothly between exact 45-degree trigram detents.
        root.getChild("upper_ring").yRot=(float)Math.toRadians(state.angle);
        collector.submitModelPart(root,poses,net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCull(TEXTURE),
                state.lightCoords,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,null);
        poses.popPose();
    }
}
''',encoding='utf-8')
p=C/'Adventure_longClient.java';s=p.read_text(encoding='utf-8');needle='AbilityEffectsClient.register();';assert needle in s
s=s.replace(needle,needle+'''
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
            com.adventure_long.PankuMechanismBlock.TYPE,PankuMechanismRenderer::new);''');p.write_text(s,encoding='utf-8')

