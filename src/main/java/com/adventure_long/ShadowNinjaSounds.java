package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class ShadowNinjaSounds {
    public static final SoundEvent HURT=register("shadow_ninja_hurt");
    public static final SoundEvent DISSOLVE=register("shadow_ninja_dissolve");
    public static final SoundEvent DEATH=register("shadow_ninja_death");
    private static SoundEvent register(String name){var id=Adventure_long.id(name);return Registry.register(BuiltInRegistries.SOUND_EVENT,id,SoundEvent.createVariableRangeEvent(id));}
    public static void register(){}
    private ShadowNinjaSounds(){}
}
