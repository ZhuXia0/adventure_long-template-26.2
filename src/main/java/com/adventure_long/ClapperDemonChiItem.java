package com.adventure_long;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Ten golden hearts for twenty seconds; held thunder ward and lightning counterattack. */
public final class ClapperDemonChiItem extends Item {
    public static final int DURATION_TICKS=400,COOLDOWN_TICKS=600;
    public static final ClapperDemonChiItem ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("clapper_demon_chi"),
        new ClapperDemonChiItem(new Properties().stacksTo(1).fireResistant().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("clapper_demon_chi")))));
    private ClapperDemonChiItem(Properties p){super(p);}
    public static boolean holding(LivingEntity entity){return entity.getMainHandItem().is(ITEM)||entity.getOffhandItem().is(ITEM);}
    public static void register(){
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim,source,amount)->!holding(victim)||!source.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim,source,base,taken,blocked)->{
            if(victim instanceof Player player&&player.isAlive()&&holding(player)&&base>0&&!blocked
                &&source.getEntity() instanceof LivingEntity attacker&&attacker!=player&&attacker.isAlive()
                &&player.level() instanceof ServerLevel level)strike(level,attacker);
        });
    }
    /** Damage only the selected creature; the visual bolt cannot burn loot, ignite blocks or hit bystanders. */
    static void strike(ServerLevel level,LivingEntity victim){
        strike(level,victim,victim.damageSources().lightningBolt(),5);
    }
    static void strike(ServerLevel level,LivingEntity victim,net.minecraft.world.damagesource.DamageSource source,float damage){
        var bolt=EntityTypes.LIGHTNING_BOLT.create(level,EntitySpawnReason.TRIGGERED);
        if(bolt!=null){bolt.setVisualOnly(true);bolt.setPos(victim.position());level.addFreshEntity(bolt);}
        victim.hurtServer(level,source,damage);
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!player.isAlive()||player.isSpectator()||!stack.is(this)||TalismanContext.hasPriorityRightClick(player))return InteractionResult.PASS;
        if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,DURATION_TICKS,4));
            player.getCooldowns().addCooldown(stack,COOLDOWN_TICKS);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK,player.getX(),player.getY()+1,player.getZ(),35,.6,.6,.6,.03);
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> out,TooltipFlag flag){
        super.appendHoverText(stack,context,display,out,flag);out.accept(Component.translatable("tooltip.adventure_long.clapper_demon_chi"));
    }
}
