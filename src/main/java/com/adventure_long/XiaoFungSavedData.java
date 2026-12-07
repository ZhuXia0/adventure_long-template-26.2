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

/** Persistent Xun gate single-flight and cooldown state. */
public final class XiaoFungSavedData extends SavedData {
    public enum Phase { OPENING,ACTIVE,COOLDOWN }
    public static final class Record {
        public final UUID id;public final String dimension;public final BlockPos core;
        public Phase phase=Phase.OPENING;public long changedAt,cooldownUntil;public UUID boss,summoner;public boolean gateClosed;
        Record(String dimension,BlockPos core){this.dimension=dimension;this.core=core.immutable();
            id=UUID.nameUUIDFromBytes((dimension+":"+core.asLong()).getBytes(StandardCharsets.UTF_8));}
        CompoundTag save(){var tag=new CompoundTag();tag.putString("dimension",dimension);tag.putLong("core",core.asLong());
            tag.putString("phase",phase.name());tag.putLong("changedAt",changedAt);tag.putLong("cooldownUntil",cooldownUntil);tag.putBoolean("gateClosed",gateClosed);
            if(boss!=null)tag.putString("boss",boss.toString());if(summoner!=null)tag.putString("summoner",summoner.toString());return tag;}
        static Record load(CompoundTag tag){var record=new Record(tag.getStringOr("dimension","minecraft:overworld"),BlockPos.of(tag.getLongOr("core",0)));
            try{record.phase=Phase.valueOf(tag.getStringOr("phase","OPENING"));}catch(IllegalArgumentException ignored){ }
            record.changedAt=tag.getLongOr("changedAt",0);record.cooldownUntil=tag.getLongOr("cooldownUntil",0);record.gateClosed=tag.getBooleanOr("gateClosed",false);
            try{String raw=tag.getStringOr("boss","");if(!raw.isEmpty())record.boss=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }
            try{String raw=tag.getStringOr("summoner","");if(!raw.isEmpty())record.summoner=UUID.fromString(raw);}catch(IllegalArgumentException ignored){ }return record;}
    }
    private static final Codec<XiaoFungSavedData> CODEC=RecordCodecBuilder.create(instance->instance.group(
        CompoundTag.CODEC.listOf().optionalFieldOf("records",java.util.List.of()).forGetter(data->data.records.values().stream().map(Record::save).toList())
    ).apply(instance,XiaoFungSavedData::fromTags));
    private static final SavedDataType<XiaoFungSavedData> TYPE=new SavedDataType<>(Adventure_long.id("xiao_fung_summons"),
        XiaoFungSavedData::new,CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    public final Map<UUID,Record> records=new LinkedHashMap<>();
    private XiaoFungSavedData(){ }
    private static XiaoFungSavedData fromTags(java.util.List<CompoundTag> tags){var data=new XiaoFungSavedData();
        for(var tag:tags){var record=Record.load(tag);data.records.put(record.id,record);}return data;}
    public static XiaoFungSavedData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(TYPE);}
}
