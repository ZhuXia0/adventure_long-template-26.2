package com.adventure_long;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Persistent Dui opening, tide anchors, shallow flood journal and cooldown. */
public final class BaiTzaSummoning {
    public static final int OPEN_TICKS=80,COOLDOWN_TICKS=6000;
    private BaiTzaSummoning(){ }
    public static void register(){ServerTickEvents.END_SERVER_TICK.register(server->{for(var level:server.getAllLevels())tick(level);});}

    public static boolean activate(ServerLevel level,BlockPos core,Player player){
        if(!player.isAlive()||player.isSpectator()||player.distanceToSqr(Vec3.atCenterOf(core))>64)return unavailable(player,"bai_tza_too_far");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"bai_tza_peaceful");
        var data=BaiTzaSavedData.get(level.getServer());
        var probe=new BaiTzaSavedData.Record(level.dimension().identifier().toString(),core);var record=data.records.get(probe.id);
        if(record!=null&&(record.phase==BaiTzaSavedData.Phase.OPENING||record.phase==BaiTzaSavedData.Phase.ACTIVE))return unavailable(player,"bai_tza_busy");
        if(record!=null&&record.phase==BaiTzaSavedData.Phase.COOLDOWN&&level.getGameTime()<record.cooldownUntil)return unavailable(player,"bai_tza_cooldown");
        if(!clearSpawnVolume(level,core))return unavailable(player,"bai_tza_obstructed");
        record=probe;record.changedAt=level.getGameTime();record.summoner=player.getUUID();data.records.put(record.id,record);data.setDirty();
        level.setBlock(core,Blocks.AIR.defaultBlockState(),3);level.playSound(null,core,net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
            net.minecraft.sounds.SoundSource.BLOCKS,1.3f,.72f);return true;
    }
    private static boolean clearSpawnVolume(ServerLevel level,BlockPos core){Vec3 spawn=Vec3.atBottomCenterOf(core.above());
        return level.noCollision(BaiTzaContent.BAI_TZA.getDimensions().makeBoundingBox(spawn.x,spawn.y,spawn.z));}
    private static boolean unavailable(Player player,String key){if(player instanceof ServerPlayer server)
        server.sendSystemMessage(Component.translatable("message.adventure_long."+key),true);return false;}

    private static void tick(ServerLevel level){var data=BaiTzaSavedData.get(level.getServer());for(var record:List.copyOf(data.records.values())){
        if(!record.dimension.equals(level.dimension().identifier().toString()))continue;long age=level.getGameTime()-record.changedAt;
        if(record.phase==BaiTzaSavedData.Phase.OPENING){gateFrame(level,record,(int)age);if(age>=OPEN_TICKS)spawn(level,record,data);}
        else if(record.phase==BaiTzaSavedData.Phase.ACTIVE&&!record.gateClosed){
            if(age<32&&age%4==0)gateFrame(level,record,age<16?56:16+(int)(40*(32-age)/16.0));
            if(age>=32){removeGate(level,record);record.gateClosed=true;data.setDirty();}}
        else if(record.phase==BaiTzaSavedData.Phase.COOLDOWN){
            restoreFlood(level,record);
            if(!record.floodBefore.isEmpty()){data.setDirty();continue;}
            if(level.getGameTime()<record.cooldownUntil)continue;
            if(level.getBlockState(record.core).isAir())level.setBlock(record.core,BaiTzaContent.DUI_STONE.defaultBlockState(),3);
            removeGate(level,record);data.records.remove(record.id);data.setDirty();}}
    }
    private static void spawn(ServerLevel level,BaiTzaSavedData.Record record,BaiTzaSavedData data){var boss=BaiTzaContent.BAI_TZA.create(level,EntitySpawnReason.TRIGGERED);
        if(boss==null){cooldown(level,record,data);return;}boss.setPos(record.core.getX()+.5,record.core.getY()+1,record.core.getZ()+.5);
        boss.setArena(record.id,record.core,tides(record.core,level.dimension()));
        if(!level.noCollision(boss,boss.getBoundingBox())||!level.addFreshEntity(boss)){boss.discard();cooldown(level,record,data);return;}
        record.boss=boss.getUUID();record.phase=BaiTzaSavedData.Phase.ACTIVE;record.changedAt=level.getGameTime();data.setDirty();
        DemonAdvancements.summoned(level,record.summoner,"bai_tza");}
    private static void cooldown(ServerLevel level,BaiTzaSavedData.Record record,BaiTzaSavedData data){record.phase=BaiTzaSavedData.Phase.COOLDOWN;
        record.cooldownUntil=level.getGameTime()+COOLDOWN_TICKS;removeGate(level,record);restoreFlood(level,record);data.setDirty();}
    public static void finish(BaiTzaEntity boss){if(boss.summonId()==null||boss.level().getServer()==null)return;var data=BaiTzaSavedData.get(boss.level().getServer());
        var record=data.records.get(boss.summonId());if(record!=null&&boss.level() instanceof ServerLevel level)cooldown(level,record,data);}

    public static List<GlobalPos> tides(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension){
        return List.of(center.offset(8,0,0),center.offset(-8,0,0),center.offset(0,0,8),center.offset(0,0,-8))
            .stream().map(pos->GlobalPos.of(dimension,pos)).toList();}
    public static List<GlobalPos> expandedTides(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension){
        var list=new java.util.ArrayList<>(tides(center,dimension));
        for(int dx:new int[]{-8,8})for(int dz:new int[]{-8,8})list.add(GlobalPos.of(dimension,center.offset(dx,0,dz)));
        return List.copyOf(list);
    }
    public static void startFlood(BaiTzaEntity boss,ServerLevel level){
        if(boss.summonId()==null)return;
        var data=BaiTzaSavedData.get(level.getServer());var record=data.records.get(boss.summonId());
        if(record==null||record.phase!=BaiTzaSavedData.Phase.ACTIVE||record.floodStarted)return;
        record.floodStarted=true;record.floodStage=0;record.floodCursor=0;
        // A sea level of 63 means the top water block is Y=62, with its surface at 63.
        record.floodTargetY=Math.min(level.getMaxY()-1,level.getChunkSource().getGenerator().getSeaLevel()-1);
        record.floodNextAt=level.getGameTime()+40;record.floodComplete=record.core.getY()>record.floodTargetY;
        data.setDirty();
    }
    public static boolean floodComplete(BaiTzaEntity boss,ServerLevel level){
        var record=boss.summonId()==null?null:BaiTzaSavedData.get(level.getServer()).records.get(boss.summonId());
        return record==null||record.phase!=BaiTzaSavedData.Phase.ACTIVE||record.floodComplete;
    }
    /** One horizontal layer at a time, bounded work per tick. Only original air is replaced. */
    public static void tickFlood(BaiTzaEntity boss,ServerLevel level){
        if(boss.summonId()==null||!boss.isAlive())return;
        var data=BaiTzaSavedData.get(level.getServer());var record=data.records.get(boss.summonId());
        if(record==null||record.phase!=BaiTzaSavedData.Phase.ACTIVE||!record.floodStarted||record.floodComplete
                ||level.getGameTime()<record.floodNextAt)return;
        int y=record.core.getY()+record.floodStage;
        if(y>record.floodTargetY){record.floodComplete=true;data.setDirty();return;}
        for(int processed=0;processed<512&&record.floodCursor<81*81;processed++){
            int x=record.floodCursor%81-40,z=record.floodCursor/81-40;
            BlockPos p=new BlockPos(record.core.getX()+x,y,record.core.getZ()+z);
            // Do not skip unvisited chunks: resume this same position after they load.
            if(!level.hasChunkAt(p))return;
            record.floodCursor++;data.setDirty();
            if(!level.getBlockState(p).isAir()||level.getBlockEntity(p)!=null)continue;
            record.floodBefore.putIfAbsent(p,level.getBlockState(p));
            level.setBlock(p,Blocks.WATER.defaultBlockState(),2);
        }
        if(record.floodCursor==81*81){
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_COLUMN_UP,record.core.getX()+.5,y+.5,record.core.getZ()+.5,90,17,.3,17,.04);
            record.floodStage++;record.floodCursor=0;record.floodNextAt=level.getGameTime()+7;
            if(record.core.getY()+record.floodStage>record.floodTargetY)record.floodComplete=true;
        }
        data.setDirty();
    }
    private static void restoreFlood(ServerLevel level,BaiTzaSavedData.Record record){
        var iterator=record.floodBefore.entrySet().iterator();
        int budget=1024;
        while(iterator.hasNext()&&budget-->0){
            var entry=iterator.next();
            if(!level.hasChunkAt(entry.getKey()))continue;
            if(level.getBlockState(entry.getKey()).is(Blocks.WATER))level.setBlock(entry.getKey(),entry.getValue(),2);
            iterator.remove();
        }
        if(record.floodBefore.isEmpty()){record.floodStage=0;record.floodCursor=0;}
    }
    private static String tag(BaiTzaSavedData.Record record){return "al_dui_gate_"+record.id.toString().replace("-","");}
    private static void command(ServerLevel level,String command){level.getServer().getCommands().performPrefixedCommand(
        level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),command);}
    private static void gateFrame(ServerLevel level,BaiTzaSavedData.Record record,int age){if(age%4!=0)return;double t=Math.clamp((age-16)/40.0,0,1),width=.055+(4.2-.055)*t*t*(3-2*t);
        String pos=String.format(Locale.ROOT,"%.3f %.3f %.3f",record.core.getX()+.5,record.core.getY()+1.0,record.core.getZ()+.5);
        String transform=String.format(Locale.ROOT,"{translation:[%.4ff,0f,-.0625f],left_rotation:[0f,0f,0f,1f],scale:[%.4ff,5.2f,.125f],right_rotation:[0f,0f,0f,1f]}",-width/2,width);
        String selector="@e[type=minecraft:block_display,tag="+tag(record)+"]";
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+pos+" {Tags:[\""+tag(record)+"\"],block_state:{Name:\"adventure_long:dui_door\"},brightness:{block:15,sky:15},interpolation_duration:4,transformation:"+transform+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transform+"}");
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,record.core.getX()+.5,record.core.getY()+3,record.core.getZ()+.5,5,.15,.7,.15,.04);
    }
    private static void removeGate(ServerLevel level,BaiTzaSavedData.Record record){command(level,"kill @e[type=minecraft:block_display,tag="+tag(record)+"]");}
}

