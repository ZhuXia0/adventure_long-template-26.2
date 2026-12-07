package com.adventure_long;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Persistent Dui gate single-flight and cooldown state. */
public final class BaiTzaSavedData extends SavedData {
    public enum Phase { OPENING,ACTIVE,COOLDOWN }
    public static final class Record {
        public final Map<BlockPos,net.minecraft.world.level.block.state.BlockState> floodBefore=new LinkedHashMap<>();
        public int floodStage;
        public boolean floodStarted,floodComplete;
        public int floodCursor,floodTargetY;
        public long floodNextAt;
        public final UUID id;public final String dimension;public final BlockPos core;
        public Phase phase=Phase.OPENING;public long changedAt,cooldownUntil;public UUID boss,summoner;public boolean gateClosed;
        Record(String dimension,BlockPos core){this.dimension=dimension;this.core=core.immutable();
            id=UUID.nameUUIDFromBytes((dimension+":"+core.asLong()).getBytes(StandardCharsets.UTF_8));}
        CompoundTag save(){var tag=new CompoundTag();tag.putString("dimension",dimension);tag.putLong("core",core.asLong());
            tag.putString("phase",phase.name());tag.putLong("changedAt",changedAt);tag.putLong("cooldownUntil",cooldownUntil);tag.putBoolean("gateClosed",gateClosed);
            if(boss!=null)tag.putString("boss",boss.toString());if(summoner!=null)tag.putString("summoner",summoner.toString());
            tag.putInt("floodStage",floodStage);
            tag.putBoolean("floodStarted",floodStarted);tag.putBoolean("floodComplete",floodComplete);
            tag.putInt("floodCursor",floodCursor);tag.putInt("floodTargetY",floodTargetY);tag.putLong("floodNextAt",floodNextAt);
            tag.store("floodBefore",CompoundTag.CODEC.listOf(),floodBefore.entrySet().stream().map(e->{
                var row=new CompoundTag();row.putLong("pos",e.getKey().asLong());row.store("state",net.minecraft.world.level.block.state.BlockState.CODEC,e.getValue());return row;}).toList());
            return tag;}
        static Record load(CompoundTag tag){var record=new Record(tag.getStringOr("dimension","minecraft:overworld"),BlockPos.of(tag.getLongOr("core",0)));
            try{record.phase=Phase.valueOf(tag.getStringOr("phase","OPENING"));}catch(IllegalArgumentException ignored){ }
            record.changedAt=tag.getLongOr("changedAt",0);record.cooldownUntil=tag.getLongOr("cooldownUntil",0);record.gateClosed=tag.getBooleanOr("gateClosed",false);
            try{String raw=tag.getStringOr("boss","");if(!raw.isEmpty())record.boss=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }
            try{String raw=tag.getStringOr("summoner","");if(!raw.isEmpty())record.summoner=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }
            record.floodStage=tag.getIntOr("floodStage",0);
            record.floodStarted=tag.getBooleanOr("floodStarted",false);record.floodComplete=tag.getBooleanOr("floodComplete",false);
            record.floodCursor=tag.getIntOr("floodCursor",0);record.floodTargetY=tag.getIntOr("floodTargetY",record.core.getY()-1);
            record.floodNextAt=tag.getLongOr("floodNextAt",0);
            for(var row:tag.read("floodBefore",CompoundTag.CODEC.listOf()).orElse(java.util.List.of()))
                row.read("state",net.minecraft.world.level.block.state.BlockState.CODEC).ifPresent(state->record.floodBefore.put(BlockPos.of(row.getLongOr("pos",0)),state));
            return record;}
    }
    private static final Codec<BaiTzaSavedData> CODEC=RecordCodecBuilder.create(instance->instance.group(
        CompoundTag.CODEC.listOf().optionalFieldOf("records",java.util.List.of()).forGetter(data->data.records.values().stream().map(Record::save).toList())
    ).apply(instance,BaiTzaSavedData::fromTags));
    private static final SavedDataType<BaiTzaSavedData> TYPE=new SavedDataType<>(Adventure_long.id("bai_tza_summons"),
        BaiTzaSavedData::new,CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    public final Map<UUID,Record> records=new LinkedHashMap<>();
    private BaiTzaSavedData(){ }
    private static BaiTzaSavedData fromTags(java.util.List<CompoundTag> tags){var data=new BaiTzaSavedData();
        for(var tag:tags){var record=Record.load(tag);data.records.put(record.id,record);}return data;}
    public static BaiTzaSavedData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(TYPE);}
}

