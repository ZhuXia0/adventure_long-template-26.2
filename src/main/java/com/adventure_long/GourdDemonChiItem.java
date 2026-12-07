package com.adventure_long;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.network.chat.Component;

/** Combat water relic crafted from Bai Tza, not a sealing or story item. */
public final class GourdDemonChiItem extends Item {
    public static final float DAMAGE=10;public static final int COOLDOWN_TICKS=20;public static final double RANGE=10;
    private static Properties properties(){return new Properties().pickaxe(net.minecraft.world.item.ToolMaterial.NETHERITE,1,-2.8f)
        .component(net.minecraft.core.component.DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE).fireResistant()
        .setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("gourd_demon_chi")));}
    public static final GourdDemonChiItem ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("gourd_demon_chi"),new GourdDemonChiItem(properties()));
    private GourdDemonChiItem(Properties p){super(p);}
    public static void register(){ServerTickEvents.END_SERVER_TICK.register(server->{
        for(var player:server.getPlayerList().getPlayers())if(player.isAlive()&&!player.isSpectator()&&
            (player.getMainHandItem().is(ITEM)||player.getOffhandItem().is(ITEM))&&player.tickCount%20==0){
            var existing=player.getEffect(MobEffects.WATER_BREATHING);
            if(existing==null||existing.getDuration()<40)player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,60,0,true,false,true));
        }
    });}
    @Override public InteractionResult useOn(UseOnContext context){return context.getPlayer()==null?InteractionResult.PASS:
        use(context.getLevel(),context.getPlayer(),context.getHand());}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!player.isAlive()||player.isSpectator()||TalismanContext.hasPriorityRightClick(player))return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);if(!stack.is(this))return InteractionResult.PASS;
        if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            player.getCooldowns().addCooldown(stack,COOLDOWN_TICKS);emitWave(server,player);
        }
        return InteractionResult.SUCCESS;
    }
    public static void emitWave(ServerLevel level,Player player){
        Vec3 forward=player.getViewVector(1).normalize();
        for(var target:level.getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(RANGE),
            mob->mob.isAlive()&&!mob.isAlliedTo(player)&&(mob instanceof Enemy||mob.getTarget()==player)&&player.hasLineOfSight(mob))){
            Vec3 delta=target.position().add(0,target.getBbHeight()*.5,0).subtract(player.getEyePosition());
            if(delta.lengthSqr()>RANGE*RANGE||delta.normalize().dot(forward)<.65)continue;
            if(target.hurtServer(level,player.damageSources().playerAttack(player),DAMAGE)){
                Vec3 push=forward.scale(1.4);target.push(push.x,.3+Math.max(0,push.y),push.z);target.hurtMarked=true;
                target.stopUsingItem();
            }
        }
        for(int i=1;i<=20;i++){
            Vec3 p=player.getEyePosition().add(forward.scale(i*.5));
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,p.x,p.y,p.z,5,i*.025,i*.015,i*.025,.1);
        }
        level.playSound(null,player.blockPosition(),BaiTzaSounds.EXHALE,net.minecraft.sounds.SoundSource.PLAYERS,.9f,1.2f);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> output,TooltipFlag flag){
        super.appendHoverText(stack,context,display,output,flag);output.accept(Component.translatable("tooltip.adventure_long.gourd_demon_chi"));
    }
}
