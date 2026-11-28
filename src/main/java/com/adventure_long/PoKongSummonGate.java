package com.adventure_long;

import java.util.Locale;
import net.minecraft.server.level.ServerLevel;

/** The portal opens from a slit to a plane, holds while Po Kong's spawn animation runs, then closes. */
final class PoKongSummonGate {
    static final double WIDTH=6.2,HEIGHT=8.2,THICKNESS=0.125,SLIT_WIDTH=0.055;
    private PoKongSummonGate() { }
    private static String tag(PoKongSavedData.Record record) { return "al_gen_gate_"+record.id.toString().replace("-",""); }
    private static String selector(PoKongSavedData.Record record) { return "@e[type=minecraft:block_display,tag="+tag(record)+"]"; }
    private static void command(ServerLevel level,String command) {
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack()
            .withLevel(level).withSuppressedOutput(),command);
    }
    static String transformation(double width) {
        return String.format(Locale.ROOT,
            "{translation:[%.5ff,0.0f,%.5ff],left_rotation:[0.0f,0.0f,0.0f,1.0f],scale:[%.5ff,%.5ff,%.5ff],right_rotation:[0.0f,0.0f,0.0f,1.0f]}",
            -width/2,-THICKNESS/2,width,HEIGHT,THICKNESS);
    }
    private static void frame(ServerLevel level,PoKongSavedData.Record record,double width) {
        String pos=String.format(Locale.ROOT,"%.3f %.3f %.3f",record.core.getX()+0.5,record.core.getY()+1.0,record.core.getZ()+0.5);
        String selector=selector(record);
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+pos+
            " {Tags:[\""+tag(record)+"\"],block_state:{Name:\"adventure_long:gen_door\"},brightness:{block:15,sky:15},view_range:1.0f,shadow_radius:0.0f,interpolation_duration:4,transformation:"+transformation(width)+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transformation(width)+"}");
    }
    static void tick(ServerLevel level,PoKongSavedData.Record record,int elapsed) {
        if(elapsed<40) {
            if(elapsed%4==0){
                double t=Math.clamp((elapsed-16)/40.0,0,1);
                frame(level,record,SLIT_WIDTH+(WIDTH-SLIT_WIDTH)*t*t*(3-2*t));
            }
            if(elapsed%5==0) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,record.core.getX()+0.5,
                    record.core.getY()+4,record.core.getZ()+0.5,8,0.06,0.4,0.06,0.04);
                level.playSound(null,record.core,net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    net.minecraft.sounds.SoundSource.BLOCKS,0.7f,0.55f);
            }
        } else if(elapsed<80) {
            if(elapsed%4==0){
                double t=Math.clamp((elapsed-16)/40.0,0,1);
                frame(level,record,SLIT_WIDTH+(WIDTH-SLIT_WIDTH)*t*t*(3-2*t));
            }
        }
    }
    static void closeAfterSpawn(ServerLevel level,PoKongSavedData.Record record,int elapsed) {
        if(elapsed<16){
            if(elapsed%4==0)frame(level,record,WIDTH);
        } else if(elapsed<32){
            if(elapsed%4==0)frame(level,record,Math.max(SLIT_WIDTH,WIDTH*(32-elapsed)/16.0));
        } else remove(level,record);
    }
    static void remove(ServerLevel level,PoKongSavedData.Record record) { command(level,"kill "+selector(record)); }
}
