package com.adventure_long;

/** Animation and damage event times. Every value is a server tick. */
public final class PoKongTimings {
    private PoKongTimings() { }
    public static final int TRANSITION=2, SPAWN=32, ALERT=10, MELEE=22, MELEE_HIT=10;
    public static final int DEVOUR_WINDUP=18, DEVOUR_LENGTH=35, DEVOUR_HIT=21, DEVOUR_COOLDOWN=80;
    public static final int SIT_DOWN = 16, STAND_UP = 14;
    public static final int CRASH_WINDUP=25, CRASH_LENGTH=45, CRASH_HIT=27, CRASH_COOLDOWN=160;
    public static final int ROCK_WINDUP=28, ROCK_LENGTH=48, ROCK_HIT=30, ROCK_COOLDOWN=120;
    public static final int BELLOW_WINDUP=34, BELLOW_HIT=35, BELLOW_LENGTH=64, BELLOW_COOLDOWN=120;
    public static final int SEISMIC_HIT=34, SEISMIC_LENGTH=68, SEISMIC_COOLDOWN=440;
    public static final int STAGGER=16, DEATH=48, DEATH_DROP=32;
}
