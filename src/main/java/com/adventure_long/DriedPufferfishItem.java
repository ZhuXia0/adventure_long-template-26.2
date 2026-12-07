package com.adventure_long;

import java.util.function.Consumer;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Uncle's dried charm: a one-damage melee weapon and an enchantable green ray. */
public final class DriedPufferfishItem extends Item {
    private static final DataComponentType<Boolean> TAIL_BREAKER = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, Adventure_long.id("hsi_wu_tail_breaker"),
        DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final int DURABILITY=1000, COOLDOWN_TICKS=100;
    public static final float RAY_DAMAGE=11;
    public static final double RANGE=24;
    public static final Item MAGIC_DUST=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("magic_dust"),
        new Item(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("magic_dust")))));
    public static final DriedPufferfishItem ITEM=Registry.register(BuiltInRegistries.ITEM,Adventure_long.id("dried_pufferfish"),
        new DriedPufferfishItem(new Properties().setId(ResourceKey.create(Registries.ITEM,Adventure_long.id("dried_pufferfish")))
            .durability(DURABILITY).enchantable(15).component(DataComponents.WEAPON,new Weapon(1))
            .attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID,-2.4,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND).build())));
    private DriedPufferfishItem(Properties properties){super(properties);}
    public static void register(){ }

    static boolean strengthened(ItemStack stack) { return stack.getOrDefault(TAIL_BREAKER, false); }

    static ItemStack strengthen(ItemStack original) {
        ItemStack upgraded = original.copyWithCount(1);
        upgraded.set(TAIL_BREAKER, true);
        upgraded.set(DataComponents.ITEM_NAME, Component.translatable("item.adventure_long.strengthened_dried_pufferfish"));
        return upgraded;
    }

    @Override public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        super.hurtEnemy(stack, victim, attacker);
        severTail(stack, victim);
    }

    private static void severTail(ItemStack stack, LivingEntity victim) {
        if (strengthened(stack) && victim instanceof HsiWuEntity boss && boss.level() instanceof ServerLevel server)
            boss.severTail(server);
    }

    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        // Vanilla tries the main hand before offhand placement. Yield instead of consuming the click.
        if(hand==InteractionHand.MAIN_HAND&&!player.getOffhandItem().isEmpty()){
            var hit=level.clip(new ClipContext(player.getEyePosition(),player.getEyePosition().add(player.getLookAngle().scale(player.blockInteractionRange())),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
            if(hit.getType()==HitResult.Type.BLOCK)return InteractionResult.PASS;
        }
        ItemStack stack=player.getItemInHand(hand);
        if(!player.isAlive()||player.isSpectator()||player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            Vec3 start=player.getEyePosition(),far=start.add(player.getLookAngle().scale(RANGE));
            var wall=server.clip(new ClipContext(start,far,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
            Vec3 end=wall.getType()==HitResult.Type.MISS?far:wall.getLocation();
            LivingEntity victim=null;double nearest=start.distanceToSqr(end);
            for(var target:server.getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(.4),
                e->e!=player&&e.isAlive()&&!e.isSpectator())){
                var intersection=target.getBoundingBox().inflate(.15).clip(start,end);
                if(intersection.isPresent()&&start.distanceToSqr(intersection.get())<nearest){
                    nearest=start.distanceToSqr(intersection.get());victim=target;end=intersection.get();
                }
            }
            if(victim!=null&&(!(victim instanceof Player)||TalismanConfig.pvpEnabled))hitRay(server,player,stack,victim);
            Vec3 right=new Vec3(Math.cos(Math.toRadians(player.getYRot())),0,Math.sin(Math.toRadians(player.getYRot())));
            Vec3 muzzle=start.add(player.getLookAngle().scale(.45)).add(right.scale(hand==InteractionHand.MAIN_HAND?.25:-.25)).add(0,-.3,0);
            AbilityEffects.sendUncleRay(player,hand,muzzle,end);
            server.playSound(null,player.blockPosition(),SoundEvents.EVOKER_CAST_SPELL,SoundSource.PLAYERS,.65f,1.5f);
            player.getCooldowns().addCooldown(stack,COOLDOWN_TICKS);
            stack.hurtAndBreak(2,player,hand);
        }
        return InteractionResult.SUCCESS;
    }
    static boolean hitRay(ServerLevel level,Player player,ItemStack stack,LivingEntity victim){
        if (victim instanceof HsiWuEntity boss && !boss.tailSevered() && !strengthened(stack)) return false;
        var source=level.damageSources().playerAttack(player);
        float damage=EnchantmentHelper.modifyDamage(level,stack,victim,source,RAY_DAMAGE);
        if(!victim.hurtServer(level,source,damage))return false;
        severTail(stack,victim);
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level,victim,source,stack);
        float knockback=EnchantmentHelper.modifyKnockback(level,stack,victim,source,0);
        if(knockback>0)victim.knockback(knockback*.5,player.getX()-victim.getX(),player.getZ()-victim.getZ(),source,1);
        return true;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> out,TooltipFlag flag){
        super.appendHoverText(stack,context,display,out,flag);
        out.accept(Component.translatable("tooltip.adventure_long.dried_pufferfish"));
        if (strengthened(stack)) out.accept(Component.translatable("tooltip.adventure_long.hsi_wu_tail_breaker"));
    }
}
