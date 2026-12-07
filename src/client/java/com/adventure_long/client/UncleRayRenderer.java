package com.adventure_long.client;

import com.adventure_long.Adventure_long;
import com.mojang.blaze3d.vertex.*;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.world.phys.Vec3;

/** Brief straight green spell beam, independent of pig eye-beam animation. */
public final class UncleRayRenderer {
    private record Ray(int source,int hand,Vec3 from,Vec3 to,long born){}
    private static int renderingHand=-1;
    private static ClientLevel world;
    private static final ArrayList<Ray> rays=new ArrayList<>();
    private static final RenderType LAYER=layer();
    private static RenderType layer(){
        var base=RenderTypes.lightning().pipeline();var b=com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(Adventure_long.id("pipeline/uncle_ray")).withVertexShader(base.getVertexShader()).withFragmentShader(base.getFragmentShader())
            .withVertexBinding(0,base.getVertexFormatBinding(0)).withPrimitiveTopology(base.getPrimitiveTopology()).withCull(false)
            .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.LIGHTNING));
        for(var layout:base.getBindGroupLayouts())b.withBindGroupLayout(layout);
        return com.adventure_long.client.mixin.LaserRenderTypeInvoker.adventureLong$create("uncle_ray",RenderSetup.builder(b.build()).createRenderSetup());
    }
    static void receive(ClientLevel level,Vec3 from,Vec3 to){
        var player=Minecraft.getInstance().player;
        receive(level,player==null?-1:player.getId(),0,from,to);
    }
    static void receive(ClientLevel level,int source,int hand,Vec3 from,Vec3 to){
        if(world!=level){world=level;rays.clear();}
        if(rays.size()>=64)rays.removeFirst();rays.add(new Ray(source,hand,from,to,level.getGameTime()));
        level.addParticle(new net.minecraft.core.particles.DustParticleOptions(0x8DFF68,1.2f),to.x,to.y,to.z,0,0,0);
    }
    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.level!=world){world=c.level;rays.clear();}
            if(world!=null)rays.removeIf(r->world.getGameTime()-r.born>6);});
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            if(world==null||Minecraft.getInstance().level!=world)return;
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            for(var ray:rays){
                var client=Minecraft.getInstance();
                if(client.player!=null&&ray.source==client.player.getId()&&client.options.getCameraType().isFirstPerson())continue;
                Vec3 from=ray.from.subtract(camera),to=ray.to.subtract(camera),direction=to.subtract(from).normalize();
                Vec3 side=from.scale(-1).cross(direction).normalize();if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
                Vec3 width=side;float fade=(float)Math.max(0,1-(world.getGameTime()-ray.born)/7.0);
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),LAYER,(pose,out)->{
                    strip(pose,out,from,to,width,.045,0x354EFF5A,fade);
                    strip(pose,out,from,to,width,.016,0xCA77FF67,fade);
                    strip(pose,out,from,to,width,.006,0xFFF1FFCB,fade);
                });
            }
        });
    }
    public static void beginItem(net.minecraft.world.entity.LivingEntity entity,net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext context){
        var client=Minecraft.getInstance();renderingHand=-1;
        if(entity==client.player&&stack.is(com.adventure_long.DriedPufferfishItem.ITEM)&&client.options.getCameraType().isFirstPerson()){
            boolean left=context==net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            if(left||context==net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                renderingHand=(left==(client.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT))?0:1;
        }
    }
    public static void endItem(){renderingHand=-1;}
    /** Called after the actual baked item transform: coordinates are the mouth pixel in its sprite. */
    public static void submitFromMouth(PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector collector){
        var client=Minecraft.getInstance();
        if(renderingHand<0||world==null||client.player==null)return;
        for(var ray:rays){
            if(ray.source!=client.player.getId()||ray.hand!=renderingHand)continue;
            var camera=client.gameRenderer.mainCamera();
            Vec3 relative=ray.to.subtract(camera.position());
            var target=new org.joml.Vector3f((float)relative.x,(float)relative.y,(float)relative.z)
                .rotate(new org.joml.Quaternionf(camera.rotation()).conjugate());
            // Keep the world impact at the same screen coordinate in the hand's70-degree projection.
            double worldFov=client.options.fov().get();
            float ratio=(float)(Math.tan(Math.toRadians(70)/2)/Math.tan(Math.toRadians(worldFov)/2));
            target.x*=ratio;target.y*=ratio;
            // The hand PoseStack already contains the inverse world-view rotation.
            // SubmitNodeCollector still applies world-view, so its endpoint stays camera-relative world space.
            target.rotate(camera.rotation());
            var local=new org.joml.Matrix4f(pose.last().pose()).invert().transformPosition(target);
            Vec3 mouth=new Vec3(6.5/32.0,14.5/32.0,.535),to=new Vec3(local.x,local.y,local.z);
            Vec3 side=new Vec3(0,1,0);float fade=(float)Math.max(0,1-(world.getGameTime()-ray.born)/7.0);
            collector.submitCustomGeometry(pose,LAYER,(p,out)->{
                strip(p,out,mouth,to,side,.045,0x354EFF5A,fade);
                strip(p,out,mouth,to,side,.016,0xCA77FF67,fade);
                strip(p,out,mouth,to,side,.006,0xFFF1FFCB,fade);
            });
        }
    }
    private static void strip(PoseStack.Pose pose,VertexConsumer out,Vec3 from,Vec3 to,Vec3 side,double width,int color,float fade){
        int tint=((int)((color>>>24)*fade)<<24)|(color&0xffffff);
        for(var p:new Vec3[]{from.add(side.scale(width)),to.add(side.scale(width)),to.subtract(side.scale(width)),from.subtract(side.scale(width))})
            out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(tint);
    }
}

