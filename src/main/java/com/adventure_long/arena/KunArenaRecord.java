package com.adventure_long.arena;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** One authoritative encounter record. Never infer death from an unloaded UUID. */
public final class KunArenaRecord {
    public enum Phase { DORMANT, OPENING, SPAWNING, ACTIVE, SUSPENDED, RESETTING, COOLDOWN }
    public final UUID id;
    public final String dimension;
    public final BlockPos center;
    public final Rotation rotation;
    public Phase phase = Phase.DORMANT;
    public int ticks, generatedMask, resetCursor;
    public UUID encounter, bossUuid, playerUuid;
    public long cooldownUntil;
    public boolean deathConfirmed, kunStoneMigrated;
    public final LinkedHashMap<BlockPos, Change> changes = new LinkedHashMap<>();
    public record Change(BlockState before, BlockState placed) {}
    public KunArenaRecord(String dimension,BlockPos center,Rotation rotation) {
        this.dimension=dimension;this.center=center.immutable();this.rotation=rotation;
        this.id=UUID.nameUUIDFromBytes((dimension+":"+center.asLong()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    public BlockPos at(int x,int y,int z) { return center.offset(new BlockPos(x,y,z).rotate(rotation)); }
    public List<BlockPos> exits() { return List.of(at(10,1,0),at(-10,1,0),at(0,1,10),at(0,1,-10)); }
    public int fullMask() {
        int n = ((center.getX()+18>>4)-(center.getX()-18>>4)+1)*((center.getZ()+18>>4)-(center.getZ()-18>>4)+1);
        return (1<<n)-1;
    }
    public void markChunk(int x,int z) {
        int minX=(center.getX()-18)>>4, minZ=(center.getZ()-18)>>4;
        int width=((center.getX()+18)>>4)-minX+1;
        int height=((center.getZ()+18)>>4)-minZ+1;
        if(x>=minX && x<minX+width && z>=minZ && z<minZ+height)
            generatedMask |= 1<<((z-minZ)*width+x-minX);
    }
    public CompoundTag save() {
        CompoundTag t=new CompoundTag();t.putInt("schema",2);t.putBoolean("kunStoneMigrated",kunStoneMigrated);t.putString("dimension",dimension);
        t.putLong("center",center.asLong());t.putString("rotation",rotation.name());t.putString("phase",phase.name());
        t.putInt("ticks",ticks);t.putInt("generatedMask",generatedMask);t.putInt("resetCursor",resetCursor);
        t.putLong("cooldownUntil",cooldownUntil);t.putBoolean("deathConfirmed",deathConfirmed);
        if(encounter!=null)t.putString("encounter",encounter.toString());
        if(bossUuid!=null)t.putString("bossUuid",bossUuid.toString());
        if(playerUuid!=null)t.putString("playerUuid",playerUuid.toString());
        ListTag list=new ListTag();changes.forEach((p,c)->{
            CompoundTag v=new CompoundTag();v.putLong("pos",p.asLong());
            v.store("before",BlockState.CODEC,c.before());v.store("placed",BlockState.CODEC,c.placed());list.add(v);
        });t.put("changes",list);return t;
    }
    public static KunArenaRecord load(CompoundTag t) {
        var r=new KunArenaRecord(t.getStringOr("dimension","minecraft:overworld"),BlockPos.of(t.getLongOr("center",0)),
                Rotation.valueOf(t.getStringOr("rotation","NONE")));
        r.kunStoneMigrated=t.getBooleanOr("kunStoneMigrated",false);
        r.phase=Phase.valueOf(t.getStringOr("phase","DORMANT"));r.ticks=t.getIntOr("ticks",0);
        r.generatedMask=t.getIntOr("generatedMask",0);r.cooldownUntil=t.getLongOr("cooldownUntil",0);
        r.resetCursor=t.getIntOr("resetCursor",0);r.deathConfirmed=t.getBooleanOr("deathConfirmed",false);
        r.encounter=uuid(t,"encounter");r.bossUuid=uuid(t,"bossUuid");r.playerUuid=uuid(t,"playerUuid");
        for(var raw:t.getListOrEmpty("changes")) if(raw instanceof CompoundTag c) {
            var before=c.read("before",BlockState.CODEC);var placed=c.read("placed",BlockState.CODEC);
            if(before.isPresent() && placed.isPresent())r.changes.put(BlockPos.of(c.getLongOr("pos",0)),new Change(before.get(),placed.get()));
        }
        return r;
    }
    private static UUID uuid(CompoundTag t,String key) { return t.getString(key).map(UUID::fromString).orElse(null); }
}
