package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Replaceable 3D sound hooks; the initial pack aliases suitable existing ogg assets. */
public final class XiaoFungSounds {
    private XiaoFungSounds() { }
    public static final SoundEvent AMBIENT=register("xiao_fung_ambient");
    public static final SoundEvent INHALE=register("xiao_fung_inhale");
    public static final SoundEvent EXHALE=register("xiao_fung_exhale");
    public static final SoundEvent VENT=register("xiao_fung_vent");
    public static final SoundEvent VORTEX=register("xiao_fung_vortex");
    public static final SoundEvent HURT=register("xiao_fung_hurt");
    public static final SoundEvent DEATH=register("xiao_fung_death");
    public static void register() { }
    private static SoundEvent register(String path) {
        Identifier id=Adventure_long.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT,id,SoundEvent.createVariableRangeEvent(id));
    }
}
