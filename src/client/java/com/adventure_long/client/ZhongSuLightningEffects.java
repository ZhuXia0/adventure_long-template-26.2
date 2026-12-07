package com.adventure_long.client;
import com.adventure_long.*;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Fullbright blue-white arcs and yellow-green cores, bounded lifetime and world reset. */
final class ZhongSuLightningEffects {
 private record Arc(int kind,int source,Vec3 from,Vec3 to,double strength,long born){}
 private static final List<Arc> arcs=new ArrayList<>();private static ClientLevel world;
 private static final RenderType LAYER=layer();
 private static RenderType layer(){var base=RenderTypes.lightning().pipeline();var b=com.mojang.blaze3d.pipeline.RenderPipeline.builder()
  .withLocation(Adventure_long.id("pipeline/zhong_su_lightning")).withVertexShader(base.getVertexShader()).withFragmentShader(base.getFragmentShader())
  .withVertexBinding(0,base.getVertexFormatBinding(0)).withPrimitiveTopology(base.getPrimitiveTopology()).withCull(false)
  .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
  .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.LIGHTNING));
  for(var layout:base.getBindGroupLayouts())b.withBindGroupLayout(layout);
  return com.adventure_long.client.mixin.LaserRenderTypeInvoker.adventureLong$create("zhong_su_lightning",RenderSetup.builder(b.build()).createRenderSetup());}
 static void receive(ClientLevel level,AbilityEffects.Effect p){if(world!=level){arcs.clear();world=level;}
  Vec3 from=new Vec3(p.sx(),p.sy(),p.sz()),to=new Vec3(p.ex(),p.ey(),p.ez());
  if(arcs.size()>256)arcs.removeFirst();arcs.add(new Arc(p.kind(),p.sourceId(),from,to,p.radius(),level.getGameTime()));
  if(p.kind()==AbilityEffects.ZHONG_IMPACT)for(int i=0;i<16;i++)level.addParticle(ParticleTypes.ELECTRIC_SPARK,to.x,to.y,to.z,
   Math.cos(i*2.4)*.3,.04+(i%4)*.04,Math.sin(i*2.4)*.3);
 }
 static void register(){ClientTickEvents.END_CLIENT_TICK.register(client->{if(client.level!=world){arcs.clear();world=client.level;}
  if(world!=null)arcs.removeIf(a->world.getGameTime()-a.born>5);});
  LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{var client=Minecraft.getInstance();if(world==null||client.level!=world)return;
   Vec3 camera=ctx.levelState().cameraRenderState.pos;float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
   for(var arc:arcs){double age=world.getGameTime()+partial-arc.born,fade=Math.max(0,1-age/6);
    Vec3 from=arc.from.subtract(camera),to=arc.to.subtract(camera);
    var actor=world.getEntity(arc.source);boolean overload=actor instanceof ZhongSuEntity boss&&boss.charge()==ZhongSuEntity.Charge.OVERLOAD;
    var held=actor instanceof ZhongSuEntity boss?boss.skill():ZhongSuEntity.Skill.NONE;
    Vec3 forward=actor==null?new Vec3(0,0,1):actor.getLookAngle().multiply(1,0,1).normalize();
    ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),LAYER,(pose,out)->{
     if(arc.kind==AbilityEffects.ZHONG_CHARGE){
      double power=arc.strength;
      for(int i=0;i<(int)(4+power*14);i++){
       double a=i*2.399+age*.3,r=.7+power*.5;
       Vec3 p=from.add(Math.cos(a)*r,(i%5)*.4-.4,Math.sin(a)*r),q=p.add(Math.cos(a+.8)*.3,.6,Math.sin(a+.8)*.3);
       bolt(pose,out,p,q,.014+power*.03,arc.born+i,fade*power);
      }
      if(overload)for(int ring=0;ring<3;ring++)ring(pose,out,from.add(0,ring*.35,0),.8-ring*.15,fade);
      Vec3 grip=from.add(forward.scale(1.1));
      if(held==ZhongSuEntity.Skill.STAFF){
       bolt(pose,out,grip.add(0,-1,0),grip.add(0,4,0),.18,arc.born,fade);
       for(int i=0;i<5;i++)ring(pose,out,grip.add(0,i*.7,0),.3,fade);
      }else if(held==ZhongSuEntity.Skill.JAVELIN){
       Vec3 tip=grip.add(forward.scale(2));bolt(pose,out,grip.subtract(forward.scale(2)),tip,.09,arc.born,fade);
       bolt(pose,out,tip,tip.subtract(forward.scale(.6)).add(.3,.3,0),.09,arc.born,fade);
      }else if(held==ZhongSuEntity.Skill.ORB){
       for(int i=0;i<8;i++){double angle=i*Math.PI/4;bolt(pose,out,grip.add(Math.cos(angle)*(.9-power*.4),Math.sin(angle)*(.9-power*.4),0),grip,.08,arc.born+i,fade);}
      }
     }else if(arc.kind==AbilityEffects.ZHONG_ORB){
      for(int axis=0;axis<3;axis++)for(int i=0;i<18;i++){
       double a=i*Math.PI/9,b=(i+1)*Math.PI/9,r=.8;
       Vec3 p=axis==0?new Vec3(Math.cos(a)*r,Math.sin(a)*r,0):axis==1?new Vec3(0,Math.cos(a)*r,Math.sin(a)*r):new Vec3(Math.sin(a)*r,0,Math.cos(a)*r);
       Vec3 q=axis==0?new Vec3(Math.cos(b)*r,Math.sin(b)*r,0):axis==1?new Vec3(0,Math.cos(b)*r,Math.sin(b)*r):new Vec3(Math.sin(b)*r,0,Math.cos(b)*r);
       bolt(pose,out,to.add(p),to.add(q),.07,arc.born+i,fade);
      }bolt(pose,out,from,to,.1,arc.born,fade);
     }else if(arc.kind==AbilityEffects.ZHONG_IMPACT){
      for(int i=0;i<5;i++){double a=i*Math.PI*2/5;bolt(pose,out,to,to.add(Math.cos(a)*arc.strength,.4,Math.sin(a)*arc.strength),.055,arc.born+i,fade);}ring(pose,out,to,arc.strength*(.3+age*.12),fade);
     }else{
      bolt(pose,out,from,to,arc.kind==AbilityEffects.ZHONG_PALM?.12:arc.kind==AbilityEffects.ZHONG_JAVELIN?.08:.05,arc.born,fade);
      if(arc.kind==AbilityEffects.ZHONG_JAVELIN){Vec3 dir=to.subtract(from).normalize();bolt(pose,out,to.subtract(dir.scale(3)),to,.11,arc.born,fade);}
     }
    });
   }
  });
 }
 private static void ring(PoseStack.Pose pose,VertexConsumer out,Vec3 at,double r,double fade){
  for(int i=0;i<24;i++){double a=i*Math.PI/12,b=(i+1)*Math.PI/12;bolt(pose,out,at.add(Math.cos(a)*r,0,Math.sin(a)*r),at.add(Math.cos(b)*r,0,Math.sin(b)*r),.025,i,fade);}}
 private static void bolt(PoseStack.Pose pose,VertexConsumer out,Vec3 from,Vec3 to,double width,long seed,double fade){
  Vec3 delta=to.subtract(from),dir=delta.normalize(),side=dir.cross(new Vec3(0,1,0)).normalize();if(side.lengthSqr()<.01)side=new Vec3(1,0,0);
  int count=Math.max(2,Math.min(40,(int)(delta.length()*3)));Vec3 prev=from;
  for(int i=1;i<=count;i++){
   double t=i/(double)count;Vec3 p=from.lerp(to,t);
   if(i<count)p=p.add(side.scale(Math.sin(i*5.73+seed)*Math.min(.3,delta.length()*.12))).add(0,Math.cos(i*7.17+seed)*.16,0);
   strip(pose,out,prev,p,side,width*2.5,0x5038ADFF,fade);strip(pose,out,prev,p,side,width,0xD0A8EFFF,fade);strip(pose,out,prev,p,side,width*.35,0xE0EFFF69,fade);prev=p;
  }
 }
 private static void strip(PoseStack.Pose pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 side,double w,int color,double fade){int tint=((int)((color>>>24)*fade)<<24)|(color&0xffffff);for(var p:new Vec3[]{a.add(side.scale(w)),b.add(side.scale(w)),b.subtract(side.scale(w)),a.subtract(side.scale(w))})out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(tint);}
}
