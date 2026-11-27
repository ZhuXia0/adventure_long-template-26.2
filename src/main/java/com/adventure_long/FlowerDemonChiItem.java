package com.adventure_long;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Reusable earth shockwave; all damage and cooldowns are server authoritative. */
public final class FlowerDemonChiItem extends Item {
    public static final double RADIUS = 10.0;
    public static final float DAMAGE = 30.0f;
    public static final int COOLDOWN_TICKS = 40;
    private static final Identifier ARMOR_ID = Adventure_long.id("flower_demon_chi_armor");

    public FlowerDemonChiItem(Properties properties) {
        super(properties.stacksTo(1).attributes(ItemAttributeModifiers.builder().add(Attributes.ARMOR,
            new AttributeModifier(ARMOR_ID, 10,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND).build()));
    }

    public static boolean holding(Player player) {
        return player.getMainHandItem().is(DaiGuiContent.FLOWER_DEMON_CHI)
            || player.getOffhandItem().is(DaiGuiContent.FLOWER_DEMON_CHI);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) reconcileArmor(player);
        });
    }

    static void reconcileArmor(Player player) {
        var armor = player.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        // Vanilla removes a shared HAND modifier when either hand changes, even if
        // the other hand still holds it. Reconcile after equipment updates each tick.
        if (player.isAlive() && !player.isSpectator() && holding(player)) {
            if (!armor.hasModifier(ARMOR_ID)) armor.addTransientModifier(
                new AttributeModifier(ARMOR_ID, 10, AttributeModifier.Operation.ADD_VALUE));
        } else if (armor.hasModifier(ARMOR_ID)) {
            armor.removeModifier(ARMOR_ID);
        }
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        return context.getPlayer() == null ? InteractionResult.PASS
            : use(context.getLevel(), context.getPlayer(), context.getHand());
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator()) return InteractionResult.PASS;
        if (TalismanContext.hasPriorityRightClick(player)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(this)) return InteractionResult.PASS;
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        for (Mob target : server.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
            mob -> mob.isAlive() && !mob.isAlliedTo(player)
                && (mob instanceof Enemy || mob.getTarget() == player)
                && mob.distanceToSqr(player) <= RADIUS * RADIUS)) {
            if (target.hurtServer(server, player.damageSources().playerAttack(player), DAMAGE)) {
                target.knockback(0.5, player.getX() - target.getX(), player.getZ() - target.getZ(),
                    player.damageSources().playerAttack(player), DAMAGE);
            }
        }
        var ground = server.getBlockState(player.blockPosition().below());
        if (ground.isAir()) ground = Blocks.DIRT.defaultBlockState();
        var dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (double radius = 1; radius <= RADIUS; radius += 1) {
            for (int i = 0; i < 32; i++) {
                double angle = i * Math.PI / 16;
                server.sendParticles(dust, player.getX() + Math.cos(angle) * radius,
                    player.getY() + 0.12, player.getZ() + Math.sin(angle) * radius,
                    2, 0.08, 0.12, 0.08, 0.08);
            }
        }
        server.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
            SoundSource.PLAYERS, 0.8f, 0.65f);
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> output, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, output, flag);
        output.accept(Component.translatable("tooltip.adventure_long.flower_demon_chi"));
    }
}
