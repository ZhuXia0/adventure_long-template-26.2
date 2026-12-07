package com.adventure_long.client;

import com.adventure_long.AbilityEffects;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;

/** Timed water pulses remain readable while fully submerged. */
final class BaiTzaWaterEffects {
    private record Pulse(ClientLevel level,int kind,Vec3 from,Vec3 to,long born) { }
    private static final ArrayList<Pulse> PULSES=new ArrayList<>();
    private static final DustParticleOptions CYAN=new DustParticleOptions(0x42E9ED,1.05f);
    private static final DustParticleOptions WHITE=new DustParticleOptions(0xD5FFFF,.8f);
    static {
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            PULSES.removeIf(p->p.level!=client.level||p.level.getGameTime()-p.born>duration(p.kind));
            for(var p:PULSES)render(p,(int)(p.level.getGameTime()-p.born));
        });
    }
    private static int duration(int kind){return kind==AbilityEffects.WATER_CAGE?40:kind==AbilityEffects.WATER_CHARGE?6:16;}
    static void receive(ClientLevel level,int kind,Vec3 from,Vec3 to){
        if(PULSES.size()>100)PULSES.removeFirst();
        PULSES.add(new Pulse(level,kind,from,to,level.getGameTime()));
    }
    private static void render(Pulse p,int age){
        Vec3 axis=p.to.subtract(p.from).normalize();
        if(axis.lengthSqr()<.01)axis=new Vec3(0,0,1);
        Vec3 side=axis.cross(Math.abs(axis.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        Vec3 up=side.cross(axis).normalize();
        if(p.kind==AbilityEffects.WATER_CAGE){
            for(int i=0;i<32;i++){
                double angle=i*2.399963+age*.15;
                double y=(i%9)/8.0*2.6-1.3;
                double radius=Math.sqrt(Math.max(0,1-y*y/1.8))*1.1;
                point(p,p.to.add(Math.cos(angle)*radius,y,Math.sin(angle)*radius),i);
            }
        }else{
            double t=p.kind==AbilityEffects.WATER_CHARGE?0:Math.min(1,age/8.0);
            Vec3 center=p.from.lerp(p.to,t);
            double radius=p.kind==AbilityEffects.WATER_SURGE?.4+t*2.8:p.kind==AbilityEffects.WATER_CHARGE?.7*(1-age/8.0):.35;
            for(int i=0;i<28;i++){
                double angle=i*Math.PI*2/28+age*.2;
                Vec3 at=center.add(side.scale(Math.cos(angle)*radius)).add(up.scale(Math.sin(angle)*radius));
                point(p,at,i);
            }
            if(p.kind==AbilityEffects.WATER_TETHER)for(int i=0;i<16;i++){
                Vec3 at=p.from.lerp(p.to,i/15.0*t);
                point(p,at.add(side.scale(Math.sin(i*.7+age)*.15)),i);
            }
        }
    }
    private static void point(Pulse p,Vec3 at,int index){
        p.level.addParticle(index%4==0?WHITE:CYAN,at.x,at.y,at.z,0,0,0);
        if(index%3==0)p.level.addParticle(ParticleTypes.BUBBLE,at.x,at.y,at.z,0,.012,0);
    }
}
