package com.adventure_long;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** World-persistent single-flight summon records and compare-before-restore terrain journal. */
public final class PoKongSavedData extends SavedData {
    public enum Phase { OPENING, ACTIVE, COOLDOWN }
    public record Change(BlockState before, BlockState placed) { }
    public static final class Record {
        public final UUID id;
        public final String dimension;
        public final BlockPos core;
        /** Battle-space origin is four blocks below the summit core. */
        public final BlockPos center;
        public final LinkedHashMap<BlockPos,Change> changes=new LinkedHashMap<>();
        public Phase phase=Phase.OPENING;
        public UUID boss, summoner;
        public long changedAt;
        public long cooldownUntil;
        public boolean battleReady;
        public boolean gateClosed;
        Record(String dimension,BlockPos core) {
            this.dimension=dimension;this.core=core.immutable();this.center=core.below(4).immutable();
            id=UUID.nameUUIDFromBytes((dimension+":"+core.asLong()).getBytes(StandardCharsets.UTF_8));
        }
        CompoundTag save() {
            CompoundTag tag=new CompoundTag();tag.putString("dimension",dimension);tag.putLong("core",core.asLong());
            tag.putString("id",id.toString());tag.putString("phase",phase.name());tag.putLong("changedAt",changedAt);
            tag.putLong("cooldownUntil",cooldownUntil);tag.putBoolean("battleReady",battleReady);
            tag.putBoolean("gateClosed",gateClosed);
            if(boss!=null)tag.putString("boss",boss.toString());
            if(summoner!=null)tag.putString("summoner",summoner.toString());
            java.util.List<CompoundTag> rows=changes.entrySet().stream().map(entry->{
                CompoundTag row=new CompoundTag();row.putLong("pos",entry.getKey().asLong());
                row.store("before",BlockState.CODEC,entry.getValue().before());
                row.store("placed",BlockState.CODEC,entry.getValue().placed());return row;
            }).toList();tag.store("changes",CompoundTag.CODEC.listOf(),rows);return tag;
        }
        static Record load(CompoundTag tag) {
            Record record=new Record(tag.getStringOr("dimension","minecraft:overworld"),BlockPos.of(tag.getLongOr("core",0)));
            try{record.phase=Phase.valueOf(tag.getStringOr("phase","OPENING"));}catch(IllegalArgumentException ignored){}
            try{String uuid=tag.getStringOr("summoner","");if(!uuid.isEmpty())record.summoner=UUID.fromString(uuid);}catch(IllegalArgumentException ignored){}
            record.changedAt=tag.getLongOr("changedAt",0);record.cooldownUntil=tag.getLongOr("cooldownUntil",0);
            record.battleReady=tag.getBooleanOr("battleReady",false);
            record.gateClosed=tag.getBooleanOr("gateClosed",false);
            try{String uuid=tag.getStringOr("boss","");if(!uuid.isEmpty())record.boss=UUID.fromString(uuid);}catch(IllegalArgumentException ignored){}
            for(CompoundTag row:tag.read("changes",CompoundTag.CODEC.listOf()).orElse(java.util.List.of())) {
                var before=row.read("before",BlockState.CODEC);var placed=row.read("placed",BlockState.CODEC);
                if(before.isPresent()&&placed.isPresent())record.changes.put(BlockPos.of(row.getLongOr("pos",0)),new Change(before.get(),placed.get()));
            }
            return record;
        }
    }
    private static final Codec<PoKongSavedData> CODEC=RecordCodecBuilder.create(instance->instance.group(
        CompoundTag.CODEC.listOf().optionalFieldOf("records",java.util.List.of()).forGetter(data->
            data.records.values().stream().map(Record::save).toList())
    ).apply(instance,PoKongSavedData::fromTags));
    private static final SavedDataType<PoKongSavedData> TYPE=new SavedDataType<>(Adventure_long.id("po_kong_summons"),
        PoKongSavedData::new,CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    public final Map<UUID,Record> records=new LinkedHashMap<>();
    private PoKongSavedData() { }
    private static PoKongSavedData fromTags(java.util.List<CompoundTag> tags) {
        var data=new PoKongSavedData();for(var tag:tags){var record=Record.load(tag);data.records.put(record.id,record);}return data;
    }
    public static PoKongSavedData get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
}
