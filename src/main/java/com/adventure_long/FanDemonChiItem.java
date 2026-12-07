package com.adventure_long;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/** Reusable 120-degree wind sector. Folding state persists per stack and syncs to observers. */
public final class FanDemonChiItem extends Item implements GeoItem {
    public static final double RADIUS=10, HALF_ANGLE_DEGREES=60;
    public static final float DAMAGE=10;
    public static final int COOLDOWN_TICKS=20, FOLD_TICKS=8;
    public static final DataComponentType<Boolean> OPEN=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Adventure_long.id("fan_open"),DataComponentType.<Boolean>builder().persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DataComponentType<Long> CHANGED_AT=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Adventure_long.id("fan_changed_at"),DataComponentType.<Long>builder().persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataTicket<Boolean> OPEN_RENDER=DataTickets.create("adventure_long:fan_open",Boolean.class);
    public static final FanDemonChiItem ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("fan_demon_chi"),
        new FanDemonChiItem(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("fan_demon_chi")))
            .stacksTo(1).fireResistant().component(OPEN,false)));
    public static java.util.function.Supplier<Object> RENDERER_PROVIDER=()->null;
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private FanDemonChiItem(Properties p){super(p);GeoItem.registerSyncedAnimatable(this);}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public Object getRenderProvider(){return RENDERER_PROVIDER.get();}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<FanDemonChiItem>("fan",FOLD_TICKS,test->test.setAndContinue(
            RawAnimation.begin().thenLoop(test.getDataOrDefault(OPEN_RENDER,false)
                ?"animation.fan_demon_chi.open":"animation.fan_demon_chi.closed"))));
    }
    public record Toggle(int hand) implements CustomPacketPayload {
        public static final Type<Toggle> TYPE=new Type<>(Adventure_long.id("fan_toggle"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Toggle> CODEC=ByteBufCodecs.VAR_INT.map(Toggle::new,Toggle::hand).cast();
        @Override public Type<Toggle> type(){return TYPE;}
    }
    public static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Toggle.TYPE,Toggle.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Toggle.TYPE,(payload,context)->{
            if(payload.hand()<0||payload.hand()>1)return;
            toggle(context.player(),payload.hand()==0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND);
        });
    }
    public static boolean toggle(ServerPlayer player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.is(ITEM)||!player.isAlive()||player.isSpectator())return false;
        long now=player.level().getGameTime();
        if(stack.has(CHANGED_AT)&&now-stack.get(CHANGED_AT)>=0&&now-stack.get(CHANGED_AT)<FOLD_TICKS)return false;
        GeoItem.getOrAssignId(stack,player.level());
        stack.set(OPEN,!stack.getOrDefault(OPEN,false));stack.set(CHANGED_AT,now);
        player.level().playSound(null,player.blockPosition(),SoundEvents.BOOK_PAGE_TURN,SoundSource.PLAYERS,.7f,1.2f);
        return true;
    }
    public static boolean inSector(Vec3 origin,Vec3 forward,Vec3 point){
        Vec3 delta=point.subtract(origin);
        if(delta.lengthSqr()>RADIUS*RADIUS||Math.abs(delta.y)>4)return false;
        Vec3 flat=delta.multiply(1,0,1);Vec3 facing=forward.multiply(1,0,1);
        if(flat.lengthSqr()<1e-8)return true;
        return facing.lengthSqr()>1e-8&&flat.normalize().dot(facing.normalize())>=Math.cos(Math.toRadians(HALF_ANGLE_DEGREES))-1e-8;
    }
    @Override public InteractionResult useOn(UseOnContext context){return context.getPlayer()==null?InteractionResult.PASS:
        use(context.getLevel(),context.getPlayer(),context.getHand());}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!player.isAlive()||player.isSpectator()||TalismanContext.hasPriorityRightClick(player))return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);if(!stack.is(this))return InteractionResult.PASS;
        if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            GeoItem.getOrAssignId(stack,server);stack.set(OPEN,true);stack.set(CHANGED_AT,server.getGameTime());
            player.getCooldowns().addCooldown(stack,COOLDOWN_TICKS);emitWave(server,player);
        }
        return InteractionResult.SUCCESS;
    }
    public static void emitWave(ServerLevel level,Player player){
        Vec3 forward=player.getViewVector(1).multiply(1,0,1);
        if(forward.lengthSqr()<1e-8)forward=Vec3.directionFromRotation(0,player.getYRot());
        final Vec3 facing=forward.normalize();
        for(Mob target:level.getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(RADIUS),
            mob->mob.isAlive()&&!mob.isAlliedTo(player)&&(mob instanceof Enemy||mob.getTarget()==player)
                &&inSector(player.position(),facing,mob.position())&&player.hasLineOfSight(mob))){
            if(target.hurtServer(level,player.damageSources().playerAttack(player),DAMAGE)){
                Vec3 away=target.position().subtract(player.position()).multiply(1,0,1).normalize();
                if(away.lengthSqr()<1e-8)away=facing;
                target.push(away.x*1.8,.45,away.z*1.8);target.hurtMarked=true;
            }
        }
        double heading=Math.atan2(facing.z,facing.x);
        for(int r=2;r<=10;r+=2)for(int i=0;i<=12;i++){
            double angle=heading+Math.toRadians(-HALF_ANGLE_DEGREES+i*10);
            level.sendParticles(ParticleTypes.CLOUD,player.getX()+Math.cos(angle)*r,player.getY()+1,
                player.getZ()+Math.sin(angle)*r,1,.13,.22,.13,.08);
        }
        level.playSound(null,player.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,1.3f,.65f);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> output,TooltipFlag flag){
        super.appendHoverText(stack,context,display,output,flag);output.accept(Component.translatable("tooltip.adventure_long.fan_demon_chi"));
    }
}
