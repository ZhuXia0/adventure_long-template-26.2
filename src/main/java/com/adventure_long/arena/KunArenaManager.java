package com.adventure_long.arena;

import com.adventure_long.*;
import com.adventure_long.worldgen.KunPalacePiece;
import com.adventure_long.worldgen.KunPalaceStructure;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.adventure_long.arena.KunArenaRecord.Phase.*;

public final class KunArenaManager {
    private KunArenaManager() {}
    private record Placement(MinecraftServer server,String dimension,BlockPos center,Rotation rotation,int minX,int minZ,int maxX,int maxZ) {}
    private static final Queue<Placement> PENDING=new ConcurrentLinkedQueue<>();
    public static void enqueue(ServerLevel level,BlockPos center,Rotation rotation,BoundingBox box) {
        PENDING.add(new Placement(level.getServer(),level.dimension().identifier().toString(),center.immutable(),rotation,
                box.minX()>>4,box.minZ()>>4,box.maxX()>>4,box.maxZ()>>4));
    }
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(KunArenaManager::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->PENDING.removeIf(p->p.server==server));
        ServerEntityEvents.ENTITY_LOAD.register((entity,level)->{
            if(entity instanceof DaiGuiEntity boss && boss.arenaId()!=null) reconcile(level,boss);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->dispatcher.register(
            Commands.literal("kunarena").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("status").executes(c->{
                var a=nearest(c.getSource().getLevel(),BlockPos.containing(c.getSource().getPosition()));
                c.getSource().sendSuccess(()->Component.literal(a==null?"No Kun Palace nearby":
                        a.id+" "+a.phase+" ticks="+a.ticks+" generated="+a.generatedMask+"/"+a.fullMask()+" boss="+a.bossUuid),false);return 1;
            })).then(Commands.literal("reset").executes(c->{
                var level=c.getSource().getLevel();var a=nearest(level,BlockPos.containing(c.getSource().getPosition()));
                if(a==null || !loaded(level,a)) {c.getSource().sendFailure(Component.literal("No fully loaded Kun Palace nearby"));return 0;}
                var boss=findBoss(level.getServer(),a.bossUuid);if(boss!=null)boss.discard();
                a.phase=RESETTING;a.deathConfirmed=true;dirty(level);
                c.getSource().sendSuccess(()->Component.literal("Kun Palace reset queued"),true);return 1;
            }))));
    }
    private static DaiGuiEntity findBoss(MinecraftServer server,UUID uuid) {
        if(uuid==null)return null;
        for(var world:server.getAllLevels())if(world.getEntity(uuid) instanceof DaiGuiEntity boss)return boss;
        return null;
    }
    public static boolean inside(KunArenaRecord a,BlockPos pos,double radius) {
        double dx=pos.getX()-a.center.getX(),dz=pos.getZ()-a.center.getZ();return dx*dx+dz*dz<=radius*radius;
    }
    public static AABB bounds(KunArenaRecord a) { return new AABB(a.center).inflate(24,20,24); }
    public static KunArenaRecord nearest(ServerLevel level,BlockPos pos) {
        return KunArenaSavedData.get(level.getServer()).arenas.values().stream()
            .filter(a->a.dimension.equals(level.dimension().identifier().toString()) && a.center.distSqr(pos)<=64*64)
            .min(Comparator.comparingDouble(a->a.center.distSqr(pos))).orElse(null);
    }
    public static KunArenaRecord get(ServerLevel level,UUID id) { return KunArenaSavedData.get(level.getServer()).arenas.get(id); }
    private static void dirty(ServerLevel level) { KunArenaSavedData.get(level.getServer()).setDirty(); }
    public static boolean loaded(ServerLevel level,KunArenaRecord a) {
        for(int x=(a.center.getX()-3)>>4;x<=(a.center.getX()+3)>>4;x++)
            for(int z=(a.center.getZ()-3)>>4;z<=(a.center.getZ()+3)>>4;z++)
                if(!level.hasChunk(x,z))return false;
        return true;
    }
    private static void migrateCore(ServerLevel level,KunArenaRecord a) {
        if(a.kunStoneMigrated || !level.hasChunk(a.center.getX()>>4,a.center.getZ()>>4))return;
        if(level.getBlockState(a.center).is(Blocks.LODESTONE))
            level.setBlock(a.center,KunSummoningBlocks.KUN_STONE.defaultBlockState(),3);
        a.changes.replaceAll((pos,c)->new KunArenaRecord.Change(
            c.before().is(Blocks.LODESTONE)?KunSummoningBlocks.KUN_STONE.defaultBlockState():c.before(),
            c.placed().is(Blocks.LODESTONE)?KunSummoningBlocks.KUN_STONE.defaultBlockState():c.placed()));
        a.kunStoneMigrated=true;dirty(level);
    }
    public static boolean activate(ServerLevel level,BlockPos center,Player player) {
        var data=KunArenaSavedData.get(level.getServer());
        var probe=new KunArenaRecord(level.dimension().identifier().toString(),center,Rotation.NONE);
        var a=data.arenas.get(probe.id);
        // Recover registration for an existing, fully generated structure after a crash before queue consumption.
        if(a==null) {
            var start=level.structureManager().getStructureWithPieceAt(center,h->h.value() instanceof KunPalaceStructure);
            if(start.isValid())for(var piece:start.getPieces())if(piece instanceof KunPalacePiece p && p.center().equals(center)) {
                a=new KunArenaRecord(probe.dimension,center,p.getRotation());
                // On-demand validation below checks real blocks and loaded chunks, not a global marker.
                a.generatedMask=a.fullMask();data.arenas.put(a.id,a);data.setDirty();break;
            }
        }
        // A dedicated summon stone must work when placed by a player too.
        // Old palace registration is only provenance, never an invisible interaction prerequisite.
        if(a==null && level.getBlockState(center).is(KunSummoningBlocks.KUN_STONE)) {
            a=probe;a.generatedMask=a.fullMask();a.kunStoneMigrated=true;
            data.arenas.put(a.id,a);data.setDirty();
        }
        if(a==null)return false;
        migrateCore(level,a);
        if(player.isSpectator() || !player.isAlive() || player.distanceToSqr(Vec3.atCenterOf(center))>64)return false;
        if(a.phase==COOLDOWN)return unavailable(player,"kun_cooldown");
        if(a.phase!=DORMANT)return unavailable(player,"kun_busy");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"kun_peaceful");
        if(!loaded(level,a))return unavailable(player,"kun_loading");
        if(!intact(level,a))return unavailable(player,"kun_obstructed");
        a.generatedMask=a.fullMask();
        // Remove immediately; the journal restores it only when the next summon is ready.
        if(!change(level,a,a.center,Blocks.AIR.defaultBlockState()))return false;
        a.phase=OPENING;a.ticks=0;a.encounter=UUID.randomUUID();a.bossUuid=null;a.playerUuid=player.getUUID();a.deathConfirmed=false;
        data.setDirty();return true;
    }
    private static boolean unavailable(Player player,String reason) {
        if(player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.sendSystemMessage(Component.translatable("message.adventure_long."+reason),true);
        return false;
    }
    public static boolean intact(ServerLevel level,KunArenaRecord a) {return intact(level,a,false);}
    private static boolean intact(ServerLevel level,KunArenaRecord a,boolean openCore) {
        if(openCore ? !level.getBlockState(a.center).isAir() : !level.getBlockState(a.center).is(KunSummoningBlocks.KUN_STONE))return false;
        // Real spawn clearance, independent of ancient beacon, exits, skylight or floor blueprint.
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=1;y<=6;y++) {
            var p=a.center.offset(x,y,z);
            if(!level.getBlockState(p).getCollisionShape(level,p).isEmpty() || !level.getFluidState(p).isEmpty())return false;
        }
        return true;
    }
    private static void tick(MinecraftServer server) {
        var data=KunArenaSavedData.get(server);
        for(int n=PENDING.size();n>0;n--) {
            var p=PENDING.poll();if(p==null)break;if(p.server!=server){PENDING.add(p);continue;}
            if(!p.dimension.equals("minecraft:overworld"))continue;
            var probe=new KunArenaRecord(p.dimension,p.center,p.rotation);
            var a=data.arenas.computeIfAbsent(probe.id,id->probe);
            for(int x=p.minX;x<=p.maxX;x++)for(int z=p.minZ;z<=p.maxZ;z++)a.markChunk(x,z);
            data.setDirty();
        }
        for(var a:new ArrayList<>(data.arenas.values())) {
            ServerLevel level=server.getLevel(ResourceKey.create(Registries.DIMENSION,Identifier.parse(a.dimension)));
            if(level==null)continue;
            migrateCore(level,a);
            // Dormant records do no world queries; only encounters need ticking chunks.
            if(a.phase==DORMANT)continue;
            if(a.phase==COOLDOWN) {
                if(!loaded(level,a))continue;
                // Also migrate older saves which restored the core at the start of cooldown.
                if(level.getBlockState(a.center).is(KunSummoningBlocks.KUN_STONE))change(level,a,a.center,Blocks.AIR.defaultBlockState());
                if(level.getGameTime()>=a.cooldownUntil && a.generatedMask==a.fullMask()
                        && level.getDifficulty()!=Difficulty.PEACEFUL && intact(level,a,true)) {
                    restoreOne(level,a,a.center);
                    if(level.getBlockState(a.center).is(KunSummoningBlocks.KUN_STONE)) {a.phase=DORMANT;data.setDirty();}
                }
                continue;
            }
            if(!loaded(level,a))continue; // Pause rather than loading chunks or declaring the Boss dead.
            switch(a.phase) {
                case OPENING -> {
                    KunSummonPortal.open(level,a,a.ticks);
                    if(a.ticks%20==0)stage(level,a,a.ticks/20);
                    a.ticks++;
                    if(a.ticks>=80){a.phase=SPAWNING;a.bossUuid=UUID.randomUUID();a.ticks=0;}
                    data.setDirty();
                }
                case SPAWNING -> spawn(level,a);
                case ACTIVE -> {
                    KunSummonPortal.afterSpawn(level,a,a.ticks++);
                    if(level.getBlockState(a.center).is(KunSummoningBlocks.KUN_STONE))change(level,a,a.center,Blocks.AIR.defaultBlockState());
                    var entity=findBoss(server,a.bossUuid);
                    if(entity instanceof DaiGuiEntity boss) {
                        if(!Objects.equals(boss.encounterId(),a.encounter))a.phase=SUSPENDED;
                    } else if(a.deathConfirmed)a.phase=RESETTING;
                    else a.phase=SUSPENDED;
                    data.setDirty();
                }
                case SUSPENDED -> {
                    KunSummonPortal.remove(level,a);
                    var boss=findBoss(server,a.bossUuid);
                    if(boss!=null && Objects.equals(boss.encounterId(),a.encounter)) {
                        a.phase=ACTIVE;a.ticks=0;data.setDirty();
                    }
                    // No blind respawn. Missing Boss requires /kunarena reset after checking the world.
                }
                case RESETTING -> reset(level,a);
                default -> {}
            }
        }
    }
    private static void stage(ServerLevel level,KunArenaRecord a,int stage) {
        level.playSound(null,a.center,SoundEvents.NOTE_BLOCK_BASEDRUM.value(),SoundSource.BLOCKS,2,0.6f+stage*0.15f);
        level.sendParticles(ParticleTypes.ENCHANT,a.center.getX()+0.5,a.center.getY()+1,a.center.getZ()+0.5,32,3,0.5,3,0.15);
        if(stage==0) {
            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;
            for(int z:new int[]{-5,-7,-9})for(int x:new int[]{-3,-2,2,3})change(level,a,a.at(x,0,z),Blocks.GOLD_BLOCK.defaultBlockState());
        } else if(stage==1) {
            if(!level.getBlockState(a.center.below(6)).is(Blocks.BEACON))return;
            change(level,a,a.center,Blocks.AIR.defaultBlockState());
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(x*x+z*z<=9 && (x!=0 || z!=0))
                change(level,a,a.at(x,0,z),Blocks.LIGHT.defaultBlockState());
        } else if(stage==2) {
            for(var p:a.exits())level.sendParticles(ParticleTypes.CLOUD,p.getX()+0.5,p.getY(),p.getZ()+0.5,20,0.7,0.2,0.7,0.04);
        } else if(stage==3) {
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(x*x+z*z<=9 && (x!=0 || z!=0))
                restoreOne(level,a,a.at(x,0,z));
        }
    }
    private static boolean change(ServerLevel level,KunArenaRecord a,BlockPos p,BlockState state) {
        if(!inside(a,p,14) || level.getBlockEntity(p)!=null)return false;
        BlockState before=level.getBlockState(p);var previous=a.changes.get(p);
        if(previous!=null && before!=previous.placed())return false;
        if(previous==null && !before.is(KunSummoningBlocks.KUN_STONE) && !before.is(Blocks.COARSE_DIRT) && !before.is(Blocks.SMOOTH_STONE))return false;
        a.changes.put(p,new KunArenaRecord.Change(previous==null?before:previous.before(),state));dirty(level);
        return level.setBlock(p,state,3);
    }
    private static void restoreOne(ServerLevel level,KunArenaRecord a,BlockPos p) {
        var c=a.changes.get(p);if(c==null)return;
        if(level.getBlockState(p)==c.placed() && level.getBlockEntity(p)==null)level.setBlock(p,c.before(),3);
        a.changes.remove(p);dirty(level);
    }
    private static void spawn(ServerLevel level,KunArenaRecord a) {
        if(level.getDifficulty()==Difficulty.PEACEFUL){a.phase=SUSPENDED;dirty(level);return;}
        var existing=findBoss(level.getServer(),a.bossUuid);
        if(existing!=null) {
            if(a.id.equals(existing.arenaId()) && Objects.equals(a.encounter,existing.encounterId()))a.phase=ACTIVE;
            else a.phase=SUSPENDED;
            dirty(level);return;
        }
        var boss=DaiGuiContent.DAI_GUI.create(level,EntitySpawnReason.TRIGGERED);
        if(boss==null){a.phase=SUSPENDED;dirty(level);return;}
        boss.setUUID(a.bossUuid);boss.setPos(Vec3.atBottomCenterOf(a.center.above()));
        boss.setSummonSource(a.id,a.encounter);
        if(!level.noCollision(boss,boss.getBoundingBox())) {a.phase=SUSPENDED;dirty(level);return;}
        // SPAWNING is reached on a separate tick after the reservation was saved in memory.
        if(level.addFreshEntity(boss)){a.phase=ACTIVE;a.ticks=0;
            com.adventure_long.DemonAdvancements.summoned(level,a.playerUuid,"dai_gui");} else a.phase=SUSPENDED;
        dirty(level);
    }
    private static void reset(ServerLevel level,KunArenaRecord a) {
        KunSummonPortal.remove(level,a);
        int count=0;for(var p:new ArrayList<>(a.changes.keySet())) {
            if(p.equals(a.center))continue; // Keep the core's persisted undo entry through cooldown.
            restoreOne(level,a,p);if(++count>=64)break;
        }
        if(a.changes.keySet().stream().allMatch(a.center::equals)) {
            a.phase=COOLDOWN;a.cooldownUntil=level.getGameTime()+6000;a.bossUuid=null;a.encounter=null;a.ticks=0;a.deathConfirmed=false;
        }dirty(level);
    }
    private static void reconcile(ServerLevel level,DaiGuiEntity boss) {
        var a=get(level,boss.arenaId());
        if(a==null)return; // Do not delete an entity just because its SavedData has not registered yet.
        if(!Objects.equals(a.encounter,boss.encounterId()) || !Objects.equals(a.bossUuid,boss.getUUID())) {
            boss.discard();return;
        }
        if(a.phase==SPAWNING || a.phase==SUSPENDED){a.phase=ACTIVE;a.ticks=0;dirty(level);}
    }
    public static void deathFinished(ServerLevel level,DaiGuiEntity boss) {
        if(boss.arenaId()==null)return;var a=get(level,boss.arenaId());
        if(a!=null && Objects.equals(a.bossUuid,boss.getUUID()) && Objects.equals(a.encounter,boss.encounterId())) {
            a.deathConfirmed=true;a.phase=RESETTING;dirty(level);
        }
    }
}
