package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Dedicated, replaceable sound set for Po Kong. */
public final class PoKongSounds {
    private PoKongSounds() { }

    public static final SoundEvent AMBIENT = register("po_kong_ambient");
    public static final SoundEvent ROAR = register("po_kong_roar");
    public static final SoundEvent HURT = register("po_kong_hurt");
    public static final SoundEvent STEP = register("po_kong_step");
    public static final SoundEvent ATTACK = register("po_kong_attack");
    public static final SoundEvent DEATH = register("po_kong_death");

    public static void register() { /* Loading this class registers every custom sound event. */ }

    private static SoundEvent register(String path) {
        Identifier id = Adventure_long.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
