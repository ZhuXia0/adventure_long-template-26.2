package com.adventure_long;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Summon credit belongs to the player who activated the stone, after a successful spawn. */
public final class DemonAdvancements {
    private DemonAdvancements() { }
    public static void summoned(ServerLevel level, UUID summoner, String demon) {
        if (summoner == null) return;
        var player = level.getServer().getPlayerList().getPlayer(summoner);
        if (player == null) return;
        summoned(player, demon);
    }

    static void summoned(ServerPlayer player, String demon) {
        var advancement = player.level().getServer().getAdvancements().get(Adventure_long.id("demons/summon_" + demon));
        if (advancement != null) player.getAdvancements().award(advancement, "summoned");
    }
}
