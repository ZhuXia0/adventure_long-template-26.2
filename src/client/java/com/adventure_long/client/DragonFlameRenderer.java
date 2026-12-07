package com.adventure_long.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Short server-confirmed palm blast: layered flame volume instead of a wall of near-camera dust. */
public final class DragonFlameRenderer {
    private record Blast(int source,Vec3 start,Vec3 end,double radius,long born) { }
    private static final List<Blast> BLASTS=new ArrayList<>();
    private static ClientLevel world;
    private static double localStart=-100;
    private static final int LIFE=18;
    private static final net.minecraft.client.renderer.rendertype.RenderType FLAME=flameLayer();
    private static net.minecraft.client.renderer.rendertype.RenderType flameLayer(){
        var base=RenderTypes.lightning().pipeline();
        var builder=com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(com.adventure_long.Adventure_long.id("pipeline/dragon_flame"))
            .withVertexShader(base.getVertexShader()).withFragmentShader(base.getFragmentShader())
            .withVertexBinding(0,base.getVertexFormatBinding(0)).withPrimitiveTopology(base.getPrimitiveTopology())
            .withCull(false)
            .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT));
        for(var layout:base.getBindGroupLayouts())builder.withBindGroupLayout(layout);
        return com.adventure_long.client.mixin.LaserRenderTypeInvoker.adventureLong$create("dragon_flame",
            net.minecraft.client.renderer.rendertype.RenderSetup.builder(builder.build()).createRenderSetup());
    }
    public static float handAge(float partial){
        var c=Minecraft.getInstance();
        return c.level==world?(float)(c.level.getGameTime()+partial-localStart):100;
    }
    static void receive(ClientLevel level,int source,Vec3 start,Vec3 end,double radius){
        if(world!=level){BLASTS.clear();world=level;localStart=-100;}
        if(BLASTS.size()>=32)BLASTS.removeFirst();
        BLASTS.add(new Blast(source,start,end,radius,level.getGameTime()));
        var client=Minecraft.getInstance();
        if(client.player!=null&&source==client.player.getId())localStart=level.getGameTime();
        Vec3 axis=end.subtract(start).normalize();
        // Impact sparks and block dust stay at the actual hit, never on the caster's face.
        var hit=level.getBlockState(net.minecraft.core.BlockPos.containing(end.add(axis.scale(.1))));
        for(int i=0;i<24;i++){
            double a=i*2.39996;
            Vec3 v=new Vec3(Math.cos(a)*.17,(i%5)*.045,Math.sin(a)*.17).subtract(axis.scale(.1));
            level.addParticle(i%3==0?ParticleTypes.FLAME:ParticleTypes.FIREWORK,end.x,end.y,end.z,v.x,v.y,v.z);
            if(i%4==0&&!hit.isAir())level.addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,hit),
                end.x,end.y,end.z,v.x,v.y,v.z);
        }
    }
    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.level!=world){BLASTS.clear();world=client.level;localStart=-100;}
            if(world!=null){
                BLASTS.removeIf(b->world.getGameTime()-b.born>=LIFE);
                for(var blast:BLASTS){
                    long age=world.getGameTime()-blast.born;
                    if(age>12)continue;
                    Vec3 axis=blast.end.subtract(blast.start),dir=axis.normalize();
                    Vec3 u=dir.cross(Math.abs(dir.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),v=dir.cross(u);
                    for(int i=0;i<18;i++){
                        double t=.13+world.getRandom().nextDouble()*.87,a=world.getRandom().nextDouble()*Math.PI*2;
                        double r=blast.radius*t*Math.sqrt(world.getRandom().nextDouble());
                        Vec3 p=blast.start.add(axis.scale(t)).add(u.scale(Math.cos(a)*r)).add(v.scale(Math.sin(a)*r));
                        Vec3 velocity=dir.scale(.16+world.getRandom().nextDouble()*.18);
                        world.addParticle(i%4==0?ParticleTypes.SMALL_FLAME:ParticleTypes.FLAME,p.x,p.y,p.z,velocity.x,velocity.y,velocity.z);
                    }
                }
            }
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context->{
            var client=Minecraft.getInstance();
            if(world==null||client.level!=world||BLASTS.isEmpty())return;
            float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 camera=context.levelState().cameraRenderState.pos;
            for(var b:BLASTS){
                double age=world.getGameTime()+partial-b.born;
                if(age<0||age>=LIFE)continue;
                var actor=world.getEntity(b.source);
                boolean local=actor==client.player&&client.options.getCameraType().isFirstPerson();
                Vec3 start=b.start;
                if(actor!=null){
                    Vec3 look=actor.getViewVector(partial);
                    Vec3 side=new Vec3(-Math.cos(Math.toRadians(actor.getYRot())),0,-Math.sin(Math.toRadians(actor.getYRot())));
                    int sign=actor instanceof net.minecraft.world.entity.LivingEntity living&&living.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
                    start=actor.getEyePosition(partial).add(look.scale(local?.65:.4)).add(side.scale(sign*(local?.40:.4))).add(0,local?-.36:-.42,0);
                }
                Vec3 from=start.subtract(camera),to=b.end.subtract(camera);
                double fade=Math.min(1,(LIFE-age)/6);
                double clock=age;
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(),FLAME,(pose,out)->{
                    flame(pose,out,from,to,b.radius,clock,fade);
                });
            }
        });
    }
    private static void flame(PoseStack.Pose pose,VertexConsumer out,Vec3 from,Vec3 to,double radius,double age,double fade){
        Vec3 axis=to.subtract(from),dir=axis.normalize();
        if(axis.lengthSqr()<.01)return;
        Vec3 u=dir.cross(Math.abs(dir.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),v=dir.cross(u).normalize();
        double charge=Math.min(1,age/2);
        // Nested conical shells: radius grows toward the hit, with turbulent flame edges.
        for(int layer=0;layer<3;layer++){
            double scale=layer==0?1:layer==1?.64:.27;
            int color=layer==0?0x24C72212:layer==1?0x3EFF6217:0x65FFD575;
            for(int i=0;i<24;i++)for(int k=0;k<20;k++){
                double t=i/24.,nt=(i+1)/24.;
                double angle=k*Math.PI/10,na=(k+1)*Math.PI/10;
                Vec3 ca=from.add(axis.scale(t*charge)),cb=from.add(axis.scale(nt*charge));
                double ra=(.025+radius*t)*scale,rb=(.025+radius*nt)*scale;
                double wave=1+.12*Math.sin(k*2.7+i*1.4-age*1.8);
                Vec3 x=u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
                Vec3 y=u.scale(Math.cos(na)).add(v.scale(Math.sin(na)));
                quad(pose,out,ca.add(x.scale(ra*wave)),cb.add(x.scale(rb*wave)),
                    cb.add(y.scale(rb)),ca.add(y.scale(ra)),color,fade);
            }
        }
        // Tapered, moving flame tongues follow the cone instead of forming straight laser ribbons.
        for(int tongue=0;tongue<36;tongue++){
            double t=.12+((tongue*.173+age*.045)% .78),nt=Math.min(1,t+.09);
            double angle=tongue*2.39996+age*.10;
            Vec3 radial=u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
            Vec3 center=from.add(axis.scale(t*charge)).add(radial.scale(radius*t*(.35+(tongue%4)*.15)));
            Vec3 tip=from.add(axis.scale(nt*charge)).add(radial.scale(radius*nt*.8));
            Vec3 width=radial.cross(dir).normalize().scale(.035+radius*t*.055);
            quad(pose,out,center.subtract(width),tip,tip,center.add(width),0xA0FF6A18,fade);
            quad(pose,out,center.subtract(width.scale(.4)),center.lerp(tip,.65),center.lerp(tip,.65),center.add(width.scale(.4)),0xC0FFD98A,fade);
        }
        ring(pose,out,to,u,v,Math.min(radius,age*.24)+.1,.07,0xB0FF571C,fade);
        ring(pose,out,to,u,v,Math.min(radius*.65,age*.15)+.1,.035,0xB0FFD470,fade);
        Vec3 palm=from.subtract(dir.scale(.035));
        // Soft radial falloff and irregular petal-shaped flame corona, no hard circular outline.
        for(int band=7;band>=0;band--){
            double inner=band*.017,outer=(band+1)*.017;
            for(int k=0;k<48;k++){
                double a=k*Math.PI/24,b=(k+1)*Math.PI/24;
                double ripple=1+.13*Math.sin(k*1.8-age*.9)+.08*Math.cos(k*.8+age);
                Vec3 x=u.scale(Math.cos(a)).add(v.scale(Math.sin(a))),y=u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
                int color=band>4?0x40E9320C:band>2?0x90FF7518:0xD0FFE7A2;
                quad(pose,out,palm.add(x.scale(inner*ripple)),palm.add(y.scale(inner*ripple)),
                    palm.add(y.scale(outer*ripple)),palm.add(x.scale(outer*ripple)),color,fade*(1-band/9.));
            }
        }
        for(int k=0;k<13;k++){
            double a=k*2.39996+age*.07;
            Vec3 radial=u.scale(Math.cos(a)).add(v.scale(Math.sin(a))),side=radial.cross(dir).normalize();
            Vec3 root=palm.add(radial.scale(.09));
            Vec3 tip=palm.add(radial.scale(.15+.045*Math.sin(age*.8+k))).add(v.scale(.025));
            quad(pose,out,root.subtract(side.scale(.025)),tip,tip,root.add(side.scale(.025)),0xA0FF691A,fade);
        }

    }
    private static void ring(PoseStack.Pose p,VertexConsumer out,Vec3 center,Vec3 u,Vec3 v,double radius,double width,int color,double fade){
        for(int i=0;i<40;i++){
            double a=i*Math.PI/20,b=(i+1)*Math.PI/20;
            Vec3 x=u.scale(Math.cos(a)).add(v.scale(Math.sin(a))),y=u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            quad(p,out,center.add(x.scale(radius-width)),center.add(y.scale(radius-width)),center.add(y.scale(radius+width)),center.add(x.scale(radius+width)),color,fade);
        }
    }
    private static void quad(PoseStack.Pose p,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double fade){
        int tint=((int)((color>>>24)*fade)<<24)|(color&0xFFFFFF);
        for(Vec3 point:new Vec3[]{a,b,c,d})out.addVertex(p,(float)point.x,(float)point.y,(float)point.z).setColor(tint);
    }
}

