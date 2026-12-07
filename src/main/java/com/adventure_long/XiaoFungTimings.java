package com.adventure_long;

/** Server ticks for Xiao Fung's readable windups, hit frames and recovery. */
public final class XiaoFungTimings {
    private XiaoFungTimings() { }
    public static final int TRANSITION=2, SPAWN=32, ALERT=10, MELEE=22, MELEE_HIT=10;
    public static final int DRAW_WINDUP=18, DRAW_HIT=20, DRAW_LENGTH=34, DRAW_COOLDOWN=60;
    public static final int GALE_WINDUP=42, GALE_HIT=43, GALE_LENGTH=68, GALE_COOLDOWN=135;
    public static final int DASH_WINDUP=24, DASH_HIT=27, DASH_LENGTH=42, DASH_COOLDOWN=90;
    public static final int VORTEX_WINDUP=22, VORTEX_HIT=24, VORTEX_LENGTH=44, VORTEX_COOLDOWN=82;
    public static final int STAGGER=16, DEATH=56, DEATH_DROP=38;
}
