package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.adventure_long.PankuMechanismEntity;
import com.mojang.math.OctahedralGroup;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class PankuMechanismRenderer implements BlockEntityRenderer<PankuMechanismEntity,PankuMechanismRenderer.State> {
    private static final Identifier TEXTURE = Adventure_long.id("textures/block/panku_box.png");
    private static final Identifier ARROW_TEXTURE = Adventure_long.id("textures/misc/panku_direction_arrow.png");
    private static final int FULL_LIGHT = 0xF000F0;
    private final PankuBoxShell splitShell;

    public static final class State extends BlockEntityRenderState {
        OctahedralGroup[] orientations;
        int turningCornerMask;
        boolean turningDown;
        boolean halfHorizontalTurn;
        float progress;
        int facing;
        Identifier titleTexture;
        Component status;
        boolean hasDirection;
        float bearing;
        float arrowBob;
        float arrowScale;
    }

    public PankuMechanismRenderer(BlockEntityRendererProvider.Context context) {
        splitShell = new PankuBoxShell(PankuBoxModel.createLayer().bakeRoot());
    }

    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(PankuMechanismEntity entity,State state,float partialTick,Vec3 cameraPosition,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderer.super.extractRenderState(entity,state,partialTick,cameraPosition,overlay);
        state.orientations = entity.cornerOrientations();
        state.turningCornerMask = entity.turningCornerMask();
        state.turningDown = entity.isTurningDown();
        state.halfHorizontalTurn = entity.isHalfHorizontalTurn();
        state.progress = entity.animationProgress(partialTick);
        state.facing = entity.facingStep();
        state.titleTexture = null;
        state.status = null;
        state.hasDirection = false;

        var target = entity.target();
        if (target == null || entity.isTurning()) return;
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        String suffix = language.startsWith("zh") ? "zh" : "en";
        state.titleTexture = Adventure_long.id("textures/gui/panku_titles/"
                + target.titleTextureKey() + "_" + suffix + ".png");

        var location = entity.location();
        if (target.isReserved()) {
            return;
        } else if (location != null) {
            double dx = (double) location.getX() - entity.getBlockPos().getX();
            double dz = (double) location.getZ() - entity.getBlockPos().getZ();
            state.hasDirection = dx != 0 || dz != 0;
            state.bearing = (float) Math.atan2(dx, dz);
            float phase = (entity.getLevel().getGameTime() + partialTick) * 0.12F;
            state.arrowBob = (float) Math.sin(phase) * 0.055F;
            state.arrowScale = 1.0F + (float) Math.sin(phase) * 0.08F;
        } else if (entity.isSearching()) {
            state.status = Component.translatable("message.adventure_long.panku.searching");
        } else {
            state.status = Component.translatable("message.adventure_long.panku.not_found");
        }
    }
    @Override public void submit(State state,PoseStack poses,SubmitNodeCollector collector,CameraRenderState camera){
        poses.pushPose();
        poses.translate(0.5, 0, 0.5);
        collector.submitCustomGeometry(poses, RenderTypes.entityCutoutCull(TEXTURE),
                (pose, out) -> splitShell.render(pose, out, state.orientations, state.turningCornerMask,
                        state.turningDown, state.halfHorizontalTurn, state.progress, state.facing,
                        state.lightCoords));
        poses.popPose();

        if (state.titleTexture != null) {
            poses.pushPose();
            poses.translate(0.5, 1.63, 0.5);
            poses.mulPose(camera.orientation);
            poses.scale(0.0013F, 0.0013F, 0.0013F);
            collector.submitCustomGeometry(poses, RenderTypes.entityTranslucent(state.titleTexture),
                    (pose, out) -> titleQuad(pose, out, FULL_LIGHT));
            poses.popPose();
        }
        if (state.status != null) {
            collector.submitNameTag(poses, new Vec3(0.5, 0.6, 0.5), 0, state.status, true, FULL_LIGHT, camera);
        }
        if (state.hasDirection) {
            poses.pushPose();
            poses.translate(0.5, 1.12 + state.arrowBob, 0.5);
            poses.scale(state.arrowScale, state.arrowScale, state.arrowScale);
            poses.mulPose(Axis.YP.rotation(state.bearing));
            collector.submitCustomGeometry(poses, RenderTypes.entityCutout(ARROW_TEXTURE),
                    (pose, out) -> directionQuad(pose, out, FULL_LIGHT));
            poses.popPose();
        }
    }

    private static void titleQuad(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out,
                                  int light) {
        titleVertex(pose, out, -256, 64, 0, 0, light);
        titleVertex(pose, out, -256, -64, 0, 1, light);
        titleVertex(pose, out, 256, -64, 1, 1, light);
        titleVertex(pose, out, 256, 64, 1, 0, light);
    }

    private static void titleVertex(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out,
                                    float x, float y, float u, float v, int light) {
        out.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }

    private static void directionQuad(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out,
                                      int light) {
        directionVertex(pose, out, -0.22F, -0.28F, 0, 1, light);
        directionVertex(pose, out, -0.22F, 0.28F, 0, 0, light);
        directionVertex(pose, out, 0.22F, 0.28F, 1, 0, light);
        directionVertex(pose, out, 0.22F, -0.28F, 1, 1, light);
    }

    private static void directionVertex(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out,
                                        float x, float z, float u, float v, int light) {
        out.addVertex(pose, 0, x, z).setColor(-1)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 1, 0, 0);
    }
}
