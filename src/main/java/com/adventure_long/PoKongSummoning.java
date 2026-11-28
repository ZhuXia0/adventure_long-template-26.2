package com.adventure_long;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Persistent 80-tick summon, exact centre/well coordinates and a cooldown restoration. */
public final class PoKongSummoning {
    public static final int OPEN_TICKS=80;
    public static final int COOLDOWN_TICKS=6000;
    private PoKongSummoning() { }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var data:server.getAllLevels())tick(data);
        });
    }

    public static boolean activate(ServerLevel level,BlockPos core,Player player) {
        if(!player.isAlive()||player.isSpectator()||player.distanceToSqr(Vec3.atCenterOf(core))>64)
            return unavailable(player,"pokong_too_far");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"pokong_peaceful");
        var data=PoKongSavedData.get(level.getServer());
        var probe=new PoKongSavedData.Record(level.dimension().identifier().toString(),core);
        var record=data.records.get(probe.id);
        if(record!=null&&record.phase==PoKongSavedData.Phase.ACTIVE&&findBoss(level.getServer(),record.boss)!=null)
            return unavailable(player,"pokong_busy");
        if(record!=null&&record.phase==PoKongSavedData.Phase.OPENING)return unavailable(player,"pokong_busy");
        if(record!=null&&record.phase==PoKongSavedData.Phase.COOLDOWN&&level.getGameTime()<record.cooldownUntil)
            return unavailable(player,"pokong_cooldown");
        if(!clearSpawnVolume(level,core))return unavailable(player,"pokong_obstructed");
        if(record==null){record=probe;data.records.put(record.id,record);} else restoreCoreIfSafe(level,record);
        if(!level.getBlockState(core).is(PoKongContent.GEN_STONE))return unavailable(player,"pokong_obstructed");
        record.summoner=player.getUUID();
        record.phase=PoKongSavedData.Phase.OPENING;record.changedAt=level.getGameTime();
        record.cooldownUntil=0;record.boss=null;record.battleReady=false;record.gateClosed=false;record.changes.clear();
        level.setBlock(core,Blocks.AIR.defaultBlockState(),3);
        level.playSound(null,core,net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
            net.minecraft.sounds.SoundSource.BLOCKS,1.3f,0.55f);
        data.setDirty();
        return true;
    }

    private static boolean clearSpawnVolume(ServerLevel level,BlockPos core) {
        var bossType=PoKongContent.PO_KONG;
        var spawn=new Vec3(core.getX()+0.5,core.getY()+1.0,core.getZ()+0.5);
        var box=bossType.getDimensions().makeBoundingBox(spawn.x,spawn.y,spawn.z);
        if(!level.noCollision(box))return false;
        var min=BlockPos.containing(box.minX,box.minY,box.minZ);
        var max=BlockPos.containing(box.maxX,box.maxY,box.maxZ);
        for(BlockPos pos:BlockPos.betweenClosed(min,max)) {
            if(!level.hasChunkAt(pos))return false;
            if(!level.getFluidState(pos).isEmpty())return false;
        }
        return true;
    }

    private static boolean unavailable(Player player,String key) {
        if(player instanceof ServerPlayer server)server.sendSystemMessage(Component.translatable("message.adventure_long."+key),true);
        return false;
    }

    private static void tick(ServerLevel level) {
        var data=PoKongSavedData.get(level.getServer());
        for(var record:data.records.values()) {
            if(!record.dimension.equals(level.dimension().identifier().toString()))continue;
            if(record.phase==PoKongSavedData.Phase.OPENING) {
                int elapsed=(int)(level.getGameTime()-record.changedAt);
                if(elapsed<OPEN_TICKS)PoKongSummonGate.tick(level,record,elapsed);
                else spawn(level,record,data);
            } else if(record.phase==PoKongSavedData.Phase.ACTIVE) {
                if(!record.gateClosed){
                    int sinceSpawn=(int)(level.getGameTime()-record.changedAt);
                    PoKongSummonGate.closeAfterSpawn(level,record,sinceSpawn);
                    if(sinceSpawn>=32){record.gateClosed=true;data.setDirty();}
                }
            } else if(record.phase==PoKongSavedData.Phase.COOLDOWN&&level.getGameTime()>=record.cooldownUntil) {
                restoreCoreIfSafe(level,record);
            }
        }
    }

    private static void spawn(ServerLevel level,PoKongSavedData.Record record,PoKongSavedData data) {
        if(level.getDifficulty()==Difficulty.PEACEFUL){record.phase=PoKongSavedData.Phase.COOLDOWN;record.cooldownUntil=level.getGameTime();data.setDirty();return;}
        var existing=findBoss(level.getServer(),record.boss);
        if(existing!=null){record.phase=PoKongSavedData.Phase.ACTIVE;data.setDirty();return;}
        var boss=PoKongContent.PO_KONG.create(level,EntitySpawnReason.TRIGGERED);
        if(boss==null){record.phase=PoKongSavedData.Phase.COOLDOWN;record.cooldownUntil=level.getGameTime();data.setDirty();return;}
        boss.setPos(record.core.getX()+0.5,record.core.getY()+1.0,record.core.getZ()+0.5);
        boss.setSummonData(record.id,new GlobalPos(level.dimension(),record.center),wells(record.center,level.dimension()));
        if(!level.noCollision(boss,boss.getBoundingBox())){boss.discard();record.phase=PoKongSavedData.Phase.COOLDOWN;record.cooldownUntil=level.getGameTime();data.setDirty();return;}
        if(level.addFreshEntity(boss)) {
            DemonAdvancements.summoned(level,record.summoner,"po_kong");
            record.boss=boss.getUUID();record.phase=PoKongSavedData.Phase.ACTIVE;record.changedAt=level.getGameTime();
            record.battleReady=true;data.setDirty();
            level.playSound(null,record.center,net.minecraft.sounds.SoundEvents.RAVAGER_ROAR,
                net.minecraft.sounds.SoundSource.HOSTILE,2.0f,0.52f);
        } else {boss.discard();record.phase=PoKongSavedData.Phase.COOLDOWN;record.cooldownUntil=level.getGameTime();data.setDirty();}
    }

    static List<GlobalPos> wells(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension) {
        var positions=List.of(center.offset(10,0,0),center.offset(-10,0,0),center.offset(0,0,10),center.offset(0,0,-10));
        return positions.stream().map(pos->GlobalPos.of(dimension,pos)).toList();
    }

    private static PoKongEntity findBoss(net.minecraft.server.MinecraftServer server,java.util.UUID uuid) {
        if(uuid==null)return null;
        for(var level:server.getAllLevels())if(level.getEntity(uuid) instanceof PoKongEntity boss)return boss;
        return null;
    }

    static void beginCooldown(PoKongEntity boss) {
        if(boss.summonId()==null)return;
        var server=boss.level().getServer();if(server==null)return;
        var data=PoKongSavedData.get(server);var record=data.records.get(boss.summonId());
        if(record==null||record.phase==PoKongSavedData.Phase.COOLDOWN)return;
        record.phase=PoKongSavedData.Phase.COOLDOWN;record.cooldownUntil=boss.level().getGameTime()+COOLDOWN_TICKS;
        data.setDirty();
    }

    private static void restoreCoreIfSafe(ServerLevel level,PoKongSavedData.Record record) {
        if(!level.hasChunk(record.core.getX()>>4,record.core.getZ()>>4))return;
        var state=level.getBlockState(record.core);
        if(state.isAir()||state.canBeReplaced())level.setBlock(record.core,PoKongContent.GEN_STONE.defaultBlockState(),3);
    }

    static void journal(PoKongEntity boss,ServerLevel level,BlockPos pos,BlockState before,BlockState placed) {
        if(boss.summonId()==null)return;
        var data=PoKongSavedData.get(level.getServer());var record=data.records.get(boss.summonId());if(record==null)return;
        var previous=record.changes.get(pos);
        BlockState original=previous==null?before:previous.before();
        record.changes.put(pos.immutable(),new PoKongSavedData.Change(original,placed));data.setDirty();
    }

    static void restoreTerrain(PoKongEntity boss,ServerLevel level) {
        if(boss.summonId()==null)return;
        var data=PoKongSavedData.get(level.getServer());var record=data.records.get(boss.summonId());if(record==null)return;
        for(var entry:record.changes.entrySet()) {
            BlockPos pos=entry.getKey();if(!level.hasChunk(pos.getX()>>4,pos.getZ()>>4))continue;
            if(level.getBlockState(pos).equals(entry.getValue().placed()))level.setBlock(pos,entry.getValue().before(),3);
        }
        record.changes.clear();data.setDirty();
    }
}
