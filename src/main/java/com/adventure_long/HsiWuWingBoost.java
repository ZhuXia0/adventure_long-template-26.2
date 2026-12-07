package com.adventure_long;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;

public record HsiWuWingBoost() implements CustomPacketPayload {
    public static final HsiWuWingBoost REQUEST = new HsiWuWingBoost();
    public static final Type<HsiWuWingBoost> TYPE = new Type<>(Adventure_long.id("hsi_wu_wing_boost"));
    private static final StreamCodec<RegistryFriendlyByteBuf, HsiWuWingBoost> CODEC = StreamCodec.unit(REQUEST);
    private static final int COOLDOWN_TICKS = 40;

    @Override public Type<HsiWuWingBoost> type() { return TYPE; }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> boost(context.player()));
    }

    static boolean boost(ServerPlayer player) {
        ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!wings.is(HsiWuContent.WINGS) || !player.isAlive() || player.isSpectator()
                || !player.isFallFlying() || player.onGround() || player.isInWater()
                || !LivingEntity.canGlideUsing(wings, EquipmentSlot.CHEST)
                || player.getCooldowns().isOnCooldown(wings)) return false;
        var rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
        if (!player.level().addFreshEntity(new FireworkRocketEntity(player.level(), rocket, player))) return false;
        player.getCooldowns().addCooldown(wings, COOLDOWN_TICKS);
        return true;
    }
}
