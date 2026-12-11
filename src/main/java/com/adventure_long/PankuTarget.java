package com.adventure_long;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;

import java.util.Locale;

public enum PankuTarget {
    DAI_GUI("dai_gui", "kun_palace"),
    PO_KONG("po_kong", "gen_shrine"),
    XIAO_FUNG("xiao_fung", "xun_castle"),
    BAI_TZA("bai_tza", "dui_palace"),
    SHENDU("shendu", null),
    HSI_WU("hsi_wu", "qian_house"),
    TSO_LAN("tso_lan", null),
    ZHONG_SU("zhong_su", "zhen_citadel");

    private static final PankuTarget[] SLOTS = values();
    private static final int SEARCH_RADIUS = 8;

    private final String bossId;
    private final String structureId;

    PankuTarget(String bossId, String structureId) {
        this.bossId = bossId;
        this.structureId = structureId;
    }

    static PankuTarget at(int rightStep, int downStep) {
        int verticalPosition = Math.floorMod(downStep, 4);
        int row = verticalPosition == 2 ? 0 : 4;
        int column = Math.floorMod(rightStep, 8);
        if ((verticalPosition != 0 && verticalPosition != 2) || column % 2 != 0) return null;
        return SLOTS[row + column / 2];
    }

    public boolean isReserved() {
        return structureId == null;
    }

    public String titleTextureKey() {
        return name().toLowerCase(Locale.ROOT);
    }

    BlockPos locate(ServerLevel level, BlockPos origin) {
        var key = ResourceKey.create(Registries.STRUCTURE, Adventure_long.id(structureId));
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var holder = structures.get(key).orElse(null);
        if (holder == null) return null;
        var result = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holder), origin, SEARCH_RADIUS, false);
        return result == null ? null : result.getFirst();
    }
}
