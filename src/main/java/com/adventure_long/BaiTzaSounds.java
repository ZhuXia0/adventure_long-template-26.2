package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Original siren vocal textures and water magic; every event has a dedicated asset. */
public final class BaiTzaSounds {
    private BaiTzaSounds() { }
    private static SoundEvent sound(String suffix){var id=Adventure_long.id("bai_tza_"+suffix);
        return Registry.register(BuiltInRegistries.SOUND_EVENT,id,SoundEvent.createVariableRangeEvent(id));}
    public static final SoundEvent AMBIENT=sound("ambient"),INHALE=sound("draw"),EXHALE=sound("surge"),
        VENT=sound("liquefy"),VORTEX=sound("orb"),HURT=sound("hurt"),DEATH=sound("death");
    public static final SoundEvent SPAWN=sound("spawn"),ALERT=sound("alert"),ENRAGE=sound("enrage"),
        CHARGE=sound("charge"),TETHER=sound("tether"),RITUAL=sound("ritual"),
        RITUAL_PULSE=sound("ritual_pulse"),FEED=sound("feed");
    public static void register() { }
}
