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

/** Persistent Zhen opening, rail anchors, unique boss identity and cooldown. */
public final class ZhongSuSummoning {
    public static final int OPEN_TICKS=80,COOLDOWN_TICKS=6000;
    private ZhongSuSummoning(){ }
    public static void register(){ServerTickEvents.END_SERVER_TICK.register(server->{for(var level:server.getAllLevels())tick(level);});}

    public static boolean activate(ServerLevel level,BlockPos core,Player player){
        if(!level.getBlockState(core).is(ZhenQianStoneContent.ZHEN_STONE))return false;
        if(!player.isAlive()||player.isSpectator()||player.distanceToSqr(Vec3.atCenterOf(core))>64)return unavailable(player,"zhong_su_too_far");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"zhong_su_peaceful");
        var data=ZhongSuSavedData.get(level.getServer());
        var probe=new ZhongSuSavedData.Record(level.dimension().identifier().toString(),core);var record=data.records.get(probe.id);
        if(record!=null&&(record.phase==ZhongSuSavedData.Phase.OPENING||record.phase==ZhongSuSavedData.Phase.ACTIVE))return unavailable(player,"zhong_su_busy");
        if(record!=null&&record.phase==ZhongSuSavedData.Phase.COOLDOWN&&level.getGameTime()<record.cooldownUntil)return unavailable(player,"zhong_su_cooldown");
        if(!clearSpawnVolume(level,core))return unavailable(player,"zhong_su_obstructed");
        record=probe;record.changedAt=level.getGameTime();record.summoner=player.getUUID();data.records.put(record.id,record);data.setDirty();
        startStorm(level);
        level.setBlock(core,Blocks.AIR.defaultBlockState(),3);level.playSound(null,core,net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
            net.minecraft.sounds.SoundSource.BLOCKS,1.3f,.72f);return true;
    }
    private static boolean clearSpawnVolume(ServerLevel level,BlockPos core){Vec3 spawn=Vec3.atBottomCenterOf(core.above());
        return level.noCollision(ZhongSuContent.ZHONG_SU.getDimensions().makeBoundingBox(spawn.x,spawn.y,spawn.z));}
    private static boolean unavailable(Player player,String key){if(player instanceof ServerPlayer server)
        server.sendSystemMessage(Component.translatable("message.adventure_long."+key),true);return false;}

    private static void tick(ServerLevel level){var data=ZhongSuSavedData.get(level.getServer());for(var record:List.copyOf(data.records.values())){
        if(!record.dimension.equals(level.dimension().identifier().toString())||!level.hasChunkAt(record.core))continue;long age=level.getGameTime()-record.changedAt;
        if(record.phase==ZhongSuSavedData.Phase.OPENING||record.phase==ZhongSuSavedData.Phase.ACTIVE){
            if(level.getGameTime()%200==0)startStorm(level);
            if(Math.floorMod(level.getGameTime()+record.core.asLong(),80)==0)strikeNearCity(level,record.core);
        }
        if(record.phase==ZhongSuSavedData.Phase.OPENING){gateFrame(level,record,(int)age);if(age>=OPEN_TICKS)spawn(level,record,data);}
        else if(record.phase==ZhongSuSavedData.Phase.ACTIVE&&!record.gateClosed){
            if(age<32&&age%4==0)gateFrame(level,record,age<16?56:16+(int)(40*(32-age)/16.0));
            if(age>=32){removeGate(level,record);record.gateClosed=true;data.setDirty();}}
        else if(record.phase==ZhongSuSavedData.Phase.COOLDOWN){

            
            if(level.getGameTime()<record.cooldownUntil)continue;
            if(level.getBlockState(record.core).isAir())level.setBlock(record.core,ZhenQianStoneContent.ZHEN_STONE.defaultBlockState(),3);
            removeGate(level,record);data.records.remove(record.id);data.setDirty();}}
    }
    static void startStorm(ServerLevel level){
        if(level.dimension()!=Level.OVERWORLD)return;
        var weather=level.getWeatherData();
        weather.setClearWeatherTime(0);weather.setRainTime(12000);weather.setThunderTime(12000);
        weather.setRaining(true);weather.setThundering(true);
    }
    static void strikeNearCity(ServerLevel level,BlockPos center){
        if(level.dimension()!=Level.OVERWORLD)return;
        int x=center.getX()+level.getRandom().nextInt(81)-40,z=center.getZ()+level.getRandom().nextInt(81)-40;
        BlockPos column=new BlockPos(x,center.getY(),z);
        if(!level.hasChunkAt(column))return;
        BlockPos top=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,column);
        var bolt=net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(level,EntitySpawnReason.TRIGGERED);
        if(bolt!=null){bolt.setPos(Vec3.atBottomCenterOf(top));level.addFreshEntity(bolt);}
    }
    private static void spawn(ServerLevel level,ZhongSuSavedData.Record record,ZhongSuSavedData data){var boss=ZhongSuContent.ZHONG_SU.create(level,EntitySpawnReason.TRIGGERED);
        if(boss==null){cooldown(level,record,data);return;}boss.setPos(record.core.getX()+.5,record.core.getY()+1,record.core.getZ()+.5);
        boss.setArena(record.id,record.core,rails(record.core,level.dimension()));
        if(!level.noCollision(boss,boss.getBoundingBox())||!level.addFreshEntity(boss)){boss.discard();cooldown(level,record,data);return;}
        record.boss=boss.getUUID();record.phase=ZhongSuSavedData.Phase.ACTIVE;record.changedAt=level.getGameTime();data.setDirty();
        DemonAdvancements.summoned(level,record.summoner,"zhong_su");}
    private static void cooldown(ServerLevel level,ZhongSuSavedData.Record record,ZhongSuSavedData data){record.phase=ZhongSuSavedData.Phase.COOLDOWN;
        record.cooldownUntil=level.getGameTime()+COOLDOWN_TICKS;removeGate(level,record);data.setDirty();}
    public static void finish(ZhongSuEntity boss){
        if(!(boss.level() instanceof ServerLevel level))return;
        if(boss.summonId()!=null){var data=ZhongSuSavedData.get(level.getServer());
            var record=data.records.get(boss.summonId());if(record!=null)cooldown(level,record,data);}
        restoreWeather(level);
    }
    static void restoreWeather(ServerLevel level){
        if(level.dimension()!=Level.OVERWORLD)return;
        // Another active encounter keeps its storm; the last defeated Zhong Su clears it.
        var data=ZhongSuSavedData.get(level.getServer());
        if(data.records.values().stream().anyMatch(r->r.dimension.equals(level.dimension().identifier().toString())
            &&(r.phase==ZhongSuSavedData.Phase.OPENING||r.phase==ZhongSuSavedData.Phase.ACTIVE)))return;
        for(var entity:level.getAllEntities())
            if(entity instanceof ZhongSuEntity b&&b.isAlive()&&b.state()!=ZhongSuEntity.State.DEATH)return;
        var weather=level.getWeatherData();weather.setRaining(false);weather.setThundering(false);
        weather.setRainTime(0);weather.setThunderTime(0);weather.setClearWeatherTime(12000);
    }

    public static List<GlobalPos> rails(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension){
        return List.of(center.offset(5,1,0),center.offset(-5,1,0),center.offset(0,1,5),center.offset(0,1,-5))
            .stream().map(pos->GlobalPos.of(dimension,pos)).toList();}
    public static List<GlobalPos> expandedRails(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension){
        var list=new java.util.ArrayList<>(rails(center,dimension));
        for(int dx:new int[]{-5,5})for(int dz:new int[]{-5,5})list.add(GlobalPos.of(dimension,center.offset(dx,1,dz)));
        return List.copyOf(list);
    }
    private static String tag(ZhongSuSavedData.Record record){return "al_zhen_gate_"+record.id.toString().replace("-","");}
    private static void command(ServerLevel level,String command){level.getServer().getCommands().performPrefixedCommand(
        level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),command);}
    private static void gateFrame(ServerLevel level,ZhongSuSavedData.Record record,int age){if(age%4!=0)return;double t=Math.clamp((age-16)/40.0,0,1),width=.055+(4.2-.055)*t*t*(3-2*t);
        String pos=String.format(Locale.ROOT,"%.3f %.3f %.3f",record.core.getX()+.5,record.core.getY()+1.0,record.core.getZ()+.5);
        String transform=String.format(Locale.ROOT,"{translation:[%.4ff,0f,-.0625f],left_rotation:[0f,0f,0f,1f],scale:[%.4ff,5.2f,.125f],right_rotation:[0f,0f,0f,1f]}",-width/2,width);
        String selector="@e[type=minecraft:block_display,tag="+tag(record)+"]";
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+pos+" {Tags:[\""+tag(record)+"\"],block_state:{Name:\"adventure_long:zhen_door\"},brightness:{block:15,sky:15},interpolation_duration:4,transformation:"+transform+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transform+"}");
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,record.core.getX()+.5,record.core.getY()+3,record.core.getZ()+.5,5,.15,.7,.15,.04);
    }
    private static void removeGate(ServerLevel level,ZhongSuSavedData.Record record){command(level,"kill @e[type=minecraft:block_display,tag="+tag(record)+"]");}
}

