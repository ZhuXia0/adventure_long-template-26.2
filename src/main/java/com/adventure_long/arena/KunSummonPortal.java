package com.adventure_long.arena;

import java.util.Locale;
import net.minecraft.server.level.ServerLevel;

/** One native block display; native interpolation opens a slit into a textured plane.
 * Summon provenance stays in SavedData; the visual model has no collision or AI.
 */
public final class KunSummonPortal {
    private KunSummonPortal() {}
    private static String tag(KunArenaRecord a) {return "al_kun_gate_"+a.id.toString().replace("-","");}
    private static String selector(KunArenaRecord a) {return "@e[type=minecraft:block_display,tag="+tag(a)+"]";}
    private static void command(ServerLevel level,String cmd) {
        level.getServer().getCommands().performPrefixedCommand(
            level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),cmd);
    }
    private static String transform(KunArenaRecord a,double width) {
        double angle=switch(a.rotation) {
            case CLOCKWISE_90 -> -Math.PI/2;
            case CLOCKWISE_180 -> Math.PI;
            case COUNTERCLOCKWISE_90 -> Math.PI/2;
            default -> 0;
        };
        double x=-width/2,z=-0.5,tx=x*Math.cos(angle)+z*Math.sin(angle),tz=-x*Math.sin(angle)+z*Math.cos(angle);
        return String.format(Locale.ROOT,
            "{translation:[%.5ff,0.0f,%.5ff],left_rotation:[0.0f,%.5ff,0.0f,%.5ff],scale:[%.5ff,6.5f,1.0f],right_rotation:[0.0f,0.0f,0.0f,1.0f]}",
            tx,tz,Math.sin(angle/2),Math.cos(angle/2),width);
    }
    private static void frame(ServerLevel level,KunArenaRecord a,double width) {
        String selector=selector(a);
        String position=String.format(Locale.ROOT,"%.3f %.3f %.3f",a.center.getX()+0.5,a.center.getY()+1.0,a.center.getZ()+0.5);
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+position+
            " {Tags:[\""+tag(a)+"\"],block_state:{Name:\"adventure_long:kun_door\"},brightness:{block:15,sky:15},view_range:1.0f,shadow_radius:0.0f,interpolation_duration:4,transformation:"+transform(a,width)+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transform(a,width)+"}");
    }
    public static void open(ServerLevel level,KunArenaRecord a,int tick) {
        if(tick%4!=0)return;
        double t=Math.clamp((tick-16)/40.0,0.0,1.0);
        frame(level,a,0.055+5.145*t*t*(3-2*t));
    }
    public static void afterSpawn(ServerLevel level,KunArenaRecord a,int tick) {
        if(tick<16) {
            if(tick%4==0)frame(level,a,5.2);
        } else if(tick<32) {
            if(tick%4==0)frame(level,a,Math.max(0.055,5.2*(32-tick)/16.0));
        } else if(tick==32)remove(level,a);
    }
    public static void remove(ServerLevel level,KunArenaRecord a) {
        command(level,"kill "+selector(a));
    }
}
