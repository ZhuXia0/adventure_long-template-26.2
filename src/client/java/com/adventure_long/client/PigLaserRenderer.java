package com.adventure_long.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Continuous, full-bright eye beams. Only confirmed shots create or refresh a beam. */
final class PigLaserRenderer {
    private static final net.minecraft.client.renderer.rendertype.RenderType GLOW=layer(true);
    private static final net.minecraft.client.renderer.rendertype.RenderType CORE=layer(false);
    private static final Map<Integer,Beam> BEAMS=new HashMap<>();
    private static ClientLevel world;
    private record Beam(Vec3 start,Vec3 end,long expires) { }

    private static net.minecraft.client.renderer.rendertype.RenderType layer(boolean glow) {
        var base=RenderTypes.lightning().pipeline();
        var builder=com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(com.adventure_long.Adventure_long.id(glow ? "pipeline/pig_laser_glow" : "pipeline/pig_laser_core"))
            .withVertexShader(base.getVertexShader()).withFragmentShader(base.getFragmentShader())
            .withVertexBinding(0,base.getVertexFormatBinding(0)).withPrimitiveTopology(base.getPrimitiveTopology())
            .withCull(false)
            .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(glow
                ? com.mojang.blaze3d.pipeline.BlendFunction.LIGHTNING : com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT));
        for(var layout:base.getBindGroupLayouts()) builder.withBindGroupLayout(layout);
        return com.adventure_long.client.mixin.LaserRenderTypeInvoker.adventureLong$create(glow ? "pig_laser_glow" : "pig_laser_core",
            net.minecraft.client.renderer.rendertype.RenderSetup.builder(builder.build()).createRenderSetup());
    }

    static void receive(ClientLevel level,int source,Vec3 start,Vec3 end) {
        if(world!=level) { BEAMS.clear();world=level; }
        BEAMS.put(source,new Beam(start,end,level.getGameTime()+4));
        // A small, hot contact flare; the beam itself never consists of particles.
        for(int i=0;i<5;i++) {
            double a=i*2.399963;
            level.addParticle(ParticleTypes.FIREWORK,end.x,end.y,end.z,Math.cos(a)*0.06,0.025+i*0.012,Math.sin(a)*0.06);
        }
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.level!=world) { BEAMS.clear();world=client.level; }
            if(world!=null) BEAMS.values().removeIf(beam->beam.expires<=world.getGameTime());
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context->{
            var client=Minecraft.getInstance();
            if(client.level==null || client.level!=world || BEAMS.isEmpty()) return;
            float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 camera=context.levelState().cameraRenderState.pos;
            for(var entry:BEAMS.entrySet()) {
                Beam beam=entry.getValue();
                var source=client.level.getEntity(entry.getKey());
                if(source==null || !source.isAlive() || source.isInvisible() || beam.expires<=world.getGameTime()) continue;
                Vec3 start=source.getEyePosition(partial);
                Vec3 end=beam.end;
                Vec3 look=source.getViewVector(partial);
                // Local aim follows every rendered frame instead of waiting for the next server shot.
                if(source==client.player) {
                    double range=beam.start.distanceTo(beam.end);
                    Vec3 far=start.add(look.scale(range));
                    var block=world.clip(new ClipContext(start,far,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,source));
                    end=block.getType()==HitResult.Type.MISS ? far : block.getLocation();
                    double closest=start.distanceToSqr(end);
                    for(var candidate:world.getEntities(source,new AABB(start,end).inflate(1),e->e.isAlive()&&!e.isSpectator())) {
                        var point=candidate.getBoundingBox().inflate(0.2).clip(start,end);
                        if(point.isPresent() && start.distanceToSqr(point.get())<closest) {
                            end=point.get();closest=start.distanceToSqr(end);
                        }
                    }
                }
                double yaw=Math.toRadians(source.getYRot());
                Vec3 eyeSide=new Vec3(Math.cos(yaw),0,Math.sin(yaw)).scale(0.105);
                // First-person eyes are beside the camera, not half a block in front of it.
                // Moving the emitters forward makes their end caps visible as two clipped bars.
                boolean firstPerson=source==client.player && client.options.getCameraType().isFirstPerson();
                if(source==client.player && !firstPerson) {
                    start=start.add(look.scale(0.08));
                } else if(source==client.player) {
                    start=camera.add(look.scale(0.035));
                    eyeSide=eyeSide.normalize().scale(.18);
                }
                float fade=Math.min(1,(beam.expires-world.getGameTime()-partial)/1.5f);
                Vec3 target=end.subtract(camera);
                for(int eye:new int[]{-1,1}) {
                    Vec3 origin=start.add(eyeSide.scale(eye)).subtract(camera);
                    Vec3 direction=target.subtract(origin).normalize();
                    Vec3 facing=origin.scale(-1).cross(direction).normalize();
                    if(facing.lengthSqr()<1.0e-6) facing=eyeSide.normalize();
                    Vec3 width=facing;
                    double scale=firstPerson ? 0.5 : 1;
                    // Capture only immutable positions; the deferred draw never reads world state.
                    context.submitNodeCollector().submitCustomGeometry(context.poseStack(),GLOW,(pose,vertices)->{
                        ribbon(pose,vertices,origin,target,width,0.07*scale,0x45FFB000,fade);
                    });
                    context.submitNodeCollector().submitCustomGeometry(context.poseStack(),CORE,(pose,vertices)->{
                        ribbon(pose,vertices,origin,target,width,0.025*scale,0xFFFFDA00,fade);
                        ribbon(pose,vertices,origin,target,width,0.007*scale,0xFFFFF4A0,fade);
                    });
                }
            }
        });
    }

    private static void ribbon(PoseStack.Pose pose,VertexConsumer out,Vec3 from,Vec3 to,Vec3 side,double width,int color,float fade) {
        // Additive vertex gradients keep the halo soft without a rectangular translucent sheet.
        for(int strip=0;strip<12;strip++) {
            double a=strip/6.0-1,b=(strip+1)/6.0-1;
            Vec3 left=side.scale(a*width),right=side.scale(b*width);
            int ca=tint(color,fade*(float)Math.pow(1-Math.abs(a),2));
            int cb=tint(color,fade*(float)Math.pow(1-Math.abs(b),2));
            vertex(pose,out,from.add(left),ca);
            vertex(pose,out,to.add(left),ca);
            vertex(pose,out,to.add(right),cb);
            vertex(pose,out,from.add(right),cb);
        }
    }

    private static int tint(int color,float alpha) {
        return (Math.max(0,Math.min(255,(int)((color>>>24)*alpha)))<<24)|(color&0xFFFFFF);
    }

    private static void vertex(PoseStack.Pose pose,VertexConsumer out,Vec3 p,int color) {
        out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(color);
    }
}
