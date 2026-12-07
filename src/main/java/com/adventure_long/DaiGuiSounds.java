package com.adventure_long;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Local procedural stone, earth and subterranean movement sound palette. */
public final class DaiGuiSounds {
    private static SoundEvent sound(String suffix){var id=Adventure_long.id("dai_gui_"+suffix);return Registry.register(BuiltInRegistries.SOUND_EVENT,id,SoundEvent.createVariableRangeEvent(id));}
    public static final SoundEvent AMBIENT=sound("ambient"),SPAWN=sound("spawn"),ALERT=sound("alert"),STEP=sound("step"),
        ENRAGE=sound("enrage"),STOMP=sound("stomp"),SWING=sound("swing"),MELEE_HIT=sound("melee_hit"),HORN_HIT=sound("horn_hit"),
        CRACK_CHARGE=sound("crack_charge"),CRACK=sound("crack"),PILLAR_CHARGE=sound("pillar_charge"),PILLAR=sound("pillar"),
        ROCK_LIFT=sound("rock_lift"),ROCK_THROW=sound("rock_throw"),ROCK_IMPACT=sound("rock_impact"),
        BURROW_CHARGE=sound("burrow_charge"),BURROW_ENTER=sound("burrow_enter"),BURROW_MOVE=sound("burrow_move"),EMERGE=sound("emerge"),
        HURT=sound("hurt"),STAGGER=sound("stagger"),DEATH=sound("death"),DEATH_IMPACT=sound("death_impact");
    public static void register(){}
    private DaiGuiSounds(){}
}
