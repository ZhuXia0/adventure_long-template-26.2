package com.adventure_long.arena;

import com.adventure_long.Adventure_long;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class KunArenaSavedData extends SavedData {
    public static final Codec<KunArenaSavedData> CODEC=RecordCodecBuilder.create(i -> i.group(
            CompoundTag.CODEC.listOf().optionalFieldOf("arenas",List.of()).forGetter(KunArenaSavedData::entries)
    ).apply(i,KunArenaSavedData::new));
    private static final SavedDataType<KunArenaSavedData> TYPE=new SavedDataType<>(Adventure_long.id("kun_arenas"),
            ()->new KunArenaSavedData(List.of()),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    public final Map<UUID,KunArenaRecord> arenas=new LinkedHashMap<>();
    private KunArenaSavedData(List<CompoundTag> entries) {
        for(var tag:entries) { var arena=KunArenaRecord.load(tag);arenas.put(arena.id,arena); }
    }
    private List<CompoundTag> entries() { return arenas.values().stream().map(KunArenaRecord::save).toList(); }
    public static KunArenaSavedData get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
}
