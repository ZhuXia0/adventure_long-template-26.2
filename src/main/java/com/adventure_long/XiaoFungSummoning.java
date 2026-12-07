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

/** Xun gate opening and the four named vent anchors consumed by Vent Dash. */
public final class XiaoFungSummoning {
    public static final int OPEN_TICKS=80,COOLDOWN_TICKS=6000;
    private XiaoFungSummoning(){ }
    public static void register(){ServerTickEvents.END_SERVER_TICK.register(server->{for(var level:server.getAllLevels())tick(level);});}

    public static boolean activate(ServerLevel level,BlockPos core,Player player){
        if(!player.isAlive()||player.isSpectator()||player.distanceToSqr(Vec3.atCenterOf(core))>64)return unavailable(player,"xiao_fung_too_far");
        if(level.getDifficulty()==Difficulty.PEACEFUL)return unavailable(player,"xiao_fung_peaceful");
        var data=XiaoFungSavedData.get(level.getServer());
        var probe=new XiaoFungSavedData.Record(level.dimension().identifier().toString(),core);var record=data.records.get(probe.id);
        if(record!=null&&(record.phase==XiaoFungSavedData.Phase.OPENING||record.phase==XiaoFungSavedData.Phase.ACTIVE))return unavailable(player,"xiao_fung_busy");
        if(record!=null&&record.phase==XiaoFungSavedData.Phase.COOLDOWN&&level.getGameTime()<record.cooldownUntil)return unavailable(player,"xiao_fung_cooldown");
        if(!clearSpawnVolume(level,core))return unavailable(player,"xiao_fung_obstructed");
        record=probe;record.changedAt=level.getGameTime();record.summoner=player.getUUID();data.records.put(record.id,record);data.setDirty();
        level.setBlock(core,Blocks.AIR.defaultBlockState(),3);level.playSound(null,core,net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
            net.minecraft.sounds.SoundSource.BLOCKS,1.3f,.72f);return true;
    }
    private static boolean clearSpawnVolume(ServerLevel level,BlockPos core){Vec3 spawn=Vec3.atBottomCenterOf(core.above());
        return level.noCollision(XiaoFungContent.XIAO_FUNG.getDimensions().makeBoundingBox(spawn.x,spawn.y,spawn.z));}
    private static boolean unavailable(Player player,String key){if(player instanceof ServerPlayer server)
        server.sendSystemMessage(Component.translatable("message.adventure_long."+key),true);return false;}

    private static void tick(ServerLevel level){var data=XiaoFungSavedData.get(level.getServer());for(var record:List.copyOf(data.records.values())){
        if(!record.dimension.equals(level.dimension().identifier().toString()))continue;long age=level.getGameTime()-record.changedAt;
        if(record.phase==XiaoFungSavedData.Phase.OPENING){gateFrame(level,record,(int)age);if(age>=OPEN_TICKS)spawn(level,record,data);}
        else if(record.phase==XiaoFungSavedData.Phase.ACTIVE&&!record.gateClosed){
            if(age<32&&age%4==0)gateFrame(level,record,age<16?56:16+(int)(40*(32-age)/16.0));
            if(age>=32){removeGate(level,record);record.gateClosed=true;data.setDirty();}}
        else if(record.phase==XiaoFungSavedData.Phase.COOLDOWN&&level.getGameTime()>=record.cooldownUntil){
            if(level.getBlockState(record.core).isAir())level.setBlock(record.core,XiaoFungContent.XUN_STONE.defaultBlockState(),3);
            removeGate(level,record);data.records.remove(record.id);data.setDirty();}}
    }
    private static void spawn(ServerLevel level,XiaoFungSavedData.Record record,XiaoFungSavedData data){var boss=XiaoFungContent.XIAO_FUNG.create(level,EntitySpawnReason.TRIGGERED);
        if(boss==null){cooldown(level,record,data);return;}boss.setPos(record.core.getX()+.5,record.core.getY()+1,record.core.getZ()+.5);
        boss.setArena(record.id,record.core,vents(record.core,level.dimension()));
        if(!level.noCollision(boss,boss.getBoundingBox())||!level.addFreshEntity(boss)){boss.discard();cooldown(level,record,data);return;}
        record.boss=boss.getUUID();record.phase=XiaoFungSavedData.Phase.ACTIVE;record.changedAt=level.getGameTime();data.setDirty();
        DemonAdvancements.summoned(level,record.summoner,"xiao_fung");}
    private static void cooldown(ServerLevel level,XiaoFungSavedData.Record record,XiaoFungSavedData data){record.phase=XiaoFungSavedData.Phase.COOLDOWN;
        record.cooldownUntil=level.getGameTime()+COOLDOWN_TICKS;removeGate(level,record);data.setDirty();}
    public static void finish(XiaoFungEntity boss){if(boss.summonId()==null||boss.level().getServer()==null)return;var data=XiaoFungSavedData.get(boss.level().getServer());
        var record=data.records.get(boss.summonId());if(record!=null&&boss.level() instanceof ServerLevel level)cooldown(level,record,data);}

    public static List<GlobalPos> vents(BlockPos center,net.minecraft.resources.ResourceKey<Level> dimension){
        return List.of(center.offset(8,0,0),center.offset(-8,0,0),center.offset(0,0,8),center.offset(0,0,-8))
            .stream().map(pos->GlobalPos.of(dimension,pos)).toList();}
    private static String tag(XiaoFungSavedData.Record record){return "al_xun_gate_"+record.id.toString().replace("-","");}
    private static void command(ServerLevel level,String command){level.getServer().getCommands().performPrefixedCommand(
        level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),command);}
    private static void gateFrame(ServerLevel level,XiaoFungSavedData.Record record,int age){if(age%4!=0)return;double t=Math.clamp((age-16)/40.0,0,1),width=.055+(4.2-.055)*t*t*(3-2*t);
        String pos=String.format(Locale.ROOT,"%.3f %.3f %.3f",record.core.getX()+.5,record.core.getY()+1.0,record.core.getZ()+.5);
        String transform=String.format(Locale.ROOT,"{translation:[%.4ff,0f,-.0625f],scale:[%.4ff,5.2f,.125f]}",-width/2,width);
        String selector="@e[type=minecraft:block_display,tag="+tag(record)+"]";
        command(level,"execute unless entity "+selector+" run summon minecraft:block_display "+pos+" {Tags:[\""+tag(record)+"\"],block_state:{Name:\"adventure_long:xun_door\"},brightness:{block:15,sky:15},interpolation_duration:4,transformation:"+transform+"}");
        command(level,"execute as "+selector+" run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:"+transform+"}");
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.GUST,record.core.getX()+.5,record.core.getY()+3,record.core.getZ()+.5,5,.15,.7,.15,.04);
    }
    private static void removeGate(ServerLevel level,XiaoFungSavedData.Record record){command(level,"kill @e[type=minecraft:block_display,tag="+tag(record)+"]");}
}
