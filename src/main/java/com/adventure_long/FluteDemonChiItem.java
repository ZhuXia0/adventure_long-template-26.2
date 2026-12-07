package com.adventure_long;

import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FluteDemonChiItem extends Item {
    private static final int RANGE = 14;
    private static final double WIDTH = .6;
    private static final float DAMAGE = 8;
    private static final int COOLDOWN_TICKS = 50;
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, Adventure_long.id("flute_demon_chi"),
            new FluteDemonChiItem(new Properties().setId(ResourceKey.create(Registries.ITEM,
                    Adventure_long.id("flute_demon_chi"))).stacksTo(1).fireResistant()));

    private FluteDemonChiItem(Properties properties) { super(properties); }

    public static void register() { }

    @Override public InteractionResult useOn(UseOnContext context) {
        return context.getPlayer() == null ? InteractionResult.PASS
                : use(context.getLevel(), context.getPlayer(), context.getHand());
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator() || TalismanContext.hasPriorityRightClick(player))
            return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(this)) return InteractionResult.PASS;
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            playWave(server, player);
        }
        return InteractionResult.SUCCESS;
    }

    private static void playWave(ServerLevel level, Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        Vec3 end = level.clip(new ClipContext(start, start.add(direction.scale(RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        for (Mob target : level.getEntitiesOfClass(Mob.class, new AABB(start, end).inflate(WIDTH),
                mob -> mob.isAlive() && !mob.isAlliedTo(player) && (mob instanceof Enemy || mob.getTarget() == player))) {
            AABB hitbox = target.getBoundingBox().inflate(WIDTH);
            if ((hitbox.contains(start) || hitbox.clip(start, end).isPresent()) && player.hasLineOfSight(target)
                    && target.hurtServer(level, player.damageSources().playerAttack(player), DAMAGE)) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0), player);
            }
        }
        double length = start.distanceTo(end);
        for (double distance = 1; distance < length; distance += 1.6) {
            Vec3 ring = start.add(direction.scale(distance));
            level.sendParticles(ParticleTypes.SONIC_BOOM, ring.x, ring.y, ring.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.7f, .65f);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> output, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, output, flag);
        output.accept(Component.translatable("tooltip.adventure_long.flute_demon_chi"));
    }
}
