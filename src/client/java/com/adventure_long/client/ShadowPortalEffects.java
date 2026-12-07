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

/** A horizontal dark disk rather than a portal particle cloud. */
final class ShadowPortalEffects {
    private record Portal(Vec3 at,long born){}
    private static ClientLevel world;
    private static final ArrayList<Portal> portals=new ArrayList<>();
    private static final RenderType LAYER=layer();
    private static RenderType layer(){
        var base=RenderTypes.lightning().pipeline();var b=com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(Adventure_long.id("pipeline/shadow_portal")).withVertexShader(base.getVertexShader()).withFragmentShader(base.getFragmentShader())
            .withVertexBinding(0,base.getVertexFormatBinding(0)).withPrimitiveTopology(base.getPrimitiveTopology()).withCull(false)
            .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT));
        for(var l:base.getBindGroupLayouts())b.withBindGroupLayout(l);
        return com.adventure_long.client.mixin.LaserRenderTypeInvoker.adventureLong$create("shadow_portal",RenderSetup.builder(b.build()).createRenderSetup());
    }
    static void receive(ClientLevel level,Vec3 at){if(world!=level){portals.clear();world=level;}if(portals.size()>=128)portals.removeFirst();portals.add(new Portal(at,level.getGameTime()));}
    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.level!=world){world=c.level;portals.clear();}if(world!=null)portals.removeIf(p->world.getGameTime()-p.born>18);});
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            if(world==null||Minecraft.getInstance().level!=world)return;
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            for(var p:portals){
                float age=world.getGameTime()-p.born;double radius=.95*Math.min(1,(age+1)/3)*Math.min(1,(19-age)/5);
                Vec3 at=p.at.subtract(camera).add(0,.025,0);
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),LAYER,(pose,out)->{
                    disk(pose,out,at,radius,0xE50B0812);
                    ring(pose,out,at.add(0,.002,0),radius*.92,.04,0xB13A253D);
                    ring(pose,out,at.add(0,.004,0),radius*.64,.018,0xA2231A2A);
                });
            }
        });
    }
    private static void disk(PoseStack.Pose pose,VertexConsumer out,Vec3 at,double r,int color){
        for(int i=0;i<48;i++){double a=i*Math.PI/24,b=(i+1)*Math.PI/24;
            for(var p:new Vec3[]{at,at.add(Math.cos(a)*r,0,Math.sin(a)*r),at.add(Math.cos(b)*r,0,Math.sin(b)*r),at})vertex(pose,out,p,color);}
    }
    private static void ring(PoseStack.Pose pose,VertexConsumer out,Vec3 at,double r,double w,int color){
        for(int i=0;i<48;i++){double a=i*Math.PI/24,b=(i+1)*Math.PI/24;
            for(var p:new Vec3[]{at.add(Math.cos(a)*r,0,Math.sin(a)*r),at.add(Math.cos(b)*r,0,Math.sin(b)*r),at.add(Math.cos(b)*(r-w),0,Math.sin(b)*(r-w)),at.add(Math.cos(a)*(r-w),0,Math.sin(a)*(r-w))})vertex(pose,out,p,color);}
    }
    private static void vertex(PoseStack.Pose pose,VertexConsumer out,Vec3 p,int c){out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(c);}
}
