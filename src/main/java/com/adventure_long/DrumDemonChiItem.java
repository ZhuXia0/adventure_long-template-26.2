package com.adventure_long;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class DrumDemonChiItem extends Item implements GeoItem {
    public static final int WINDUP_TICKS=20,DURATION_TICKS=400,COOLDOWN_TICKS=600;
    public static final double RADIUS=20;
    private static final net.minecraft.resources.Identifier KNOCKBACK_ID=Adventure_long.id("drum_demon_chi_knockback");
    public static final DrumDemonChiItem ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("drum_demon_chi"),
        new DrumDemonChiItem(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("drum_demon_chi"))).stacksTo(1).fireResistant()));
    // Filled by the client entry point: the dedicated server never loads a renderer.
    public static java.util.function.Supplier<Object> RENDERER_PROVIDER=()->null;
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private record Beat(Player player,ServerLevel level,long started,InteractionHand hand){}
    private static final Map<UUID,Beat> PENDING=new HashMap<>();
    private DrumDemonChiItem(Properties properties){
        super(properties.attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder()
            .add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(KNOCKBACK_ID,0.5,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                net.minecraft.world.entity.EquipmentSlotGroup.HAND).build()));
        GeoItem.registerSyncedAnimatable(this);
    }
    static void reconcileKnockback(Player player){
        var attribute=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if(attribute==null)return;
        boolean holding=player.isAlive()&&!player.isSpectator()
            &&(player.getMainHandItem().is(ITEM)||player.getOffhandItem().is(ITEM));
        if(holding){
            if(!attribute.hasModifier(KNOCKBACK_ID))attribute.addTransientModifier(
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(KNOCKBACK_ID,0.5,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        }else attribute.removeModifier(KNOCKBACK_ID);
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public Object getRenderProvider(){return RENDERER_PROVIDER.get();}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<DrumDemonChiItem>("drum",1,test->PlayState.STOP)
            .triggerableAnim("beat",RawAnimation.begin().thenPlay("animation.drum_demon_chi.beat")));
    }
    public static void register(){
        ConfusionEffect.register();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var player:server.getPlayerList().getPlayers())reconcileKnockback(player);
            var iterator=PENDING.entrySet().iterator();
            while(iterator.hasNext()){
                var entry=iterator.next();var beat=entry.getValue();var player=beat.player();
                if(player.isRemoved()||!player.isAlive()||player.isSpectator()||player.level()!=beat.level()){
                    iterator.remove();continue;
                }
                long age=beat.level().getGameTime()-beat.started();
                if(age>=WINDUP_TICKS){emitWave(beat.level(),player);iterator.remove();}
                else if(age>0&&age%6==0){
                    player.swing(beat.hand(),true);
                    beat.level().playSound(null,player.blockPosition(),SoundEvents.NOTE_BLOCK_BASEDRUM.value(),SoundSource.PLAYERS,1.0f,0.8f);
                }
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->PENDING.clear());
    }
    @Override public InteractionResult useOn(UseOnContext context){
        return context.getPlayer()==null?InteractionResult.PASS:use(context.getLevel(),context.getPlayer(),context.getHand());
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!player.isAlive()||player.isSpectator()||TalismanContext.hasPriorityRightClick(player))return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.is(this))return InteractionResult.PASS;
        if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            player.getCooldowns().addCooldown(stack,COOLDOWN_TICKS);
            triggerAnim(player,GeoItem.getOrAssignId(stack,server),"drum","beat");
            PENDING.put(player.getUUID(),new Beat(player,server,server.getGameTime(),hand));
            server.playSound(null,player.blockPosition(),SoundEvents.NOTE_BLOCK_BASEDRUM.value(),SoundSource.PLAYERS,1.0f,0.65f);
        }
        return InteractionResult.SUCCESS;
    }
    static void emitWave(ServerLevel level,Player player){
        for(Mob target:level.getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(RADIUS),
            mob->mob.isAlive()&&!mob.isAlliedTo(player)&&!ConfusionEffect.isBoss(mob)
                &&(mob instanceof Enemy||mob.getTarget()==player)&&mob.distanceToSqr(player)<=RADIUS*RADIUS)){
            target.addEffect(new MobEffectInstance(ConfusionEffect.TYPE,DURATION_TICKS,0),player);
            if(ConfusionEffect.active(target))ConfusionEffect.enforceTarget(target);
        }
        for(int ring=2;ring<=20;ring+=2)for(int i=0;i<48;i++){
            double a=i*Math.PI/24;
            level.sendParticles(ParticleTypes.NOTE,player.getX()+Math.cos(a)*ring,player.getY()+.7,
                player.getZ()+Math.sin(a)*ring,1,0,0,0,0);
        }
        level.playSound(null,player.blockPosition(),SoundEvents.NOTE_BLOCK_BASEDRUM.value(),SoundSource.PLAYERS,2.5f,0.5f);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> output,TooltipFlag flag){
        super.appendHoverText(stack,context,display,output,flag);
        output.accept(Component.translatable("tooltip.adventure_long.drum_demon_chi"));
    }
}
