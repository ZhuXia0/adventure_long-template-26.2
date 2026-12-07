package com.adventure_long.client;

import com.adventure_long.HsiWuContent;
import com.adventure_long.HsiWuWingBoost;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;

final class HsiWuWingInput {
    private static final int DOUBLE_TAP_TICKS = 7;
    private LocalPlayer previousPlayer;
    private boolean jumpWasDown;
    private int firstTap = -1;

    static void register() {
        var input = new HsiWuWingInput();
        ClientTickEvents.END_CLIENT_TICK.register(input::tick);
    }

    private void tick(Minecraft client) {
        var player = client.player;
        boolean down = client.options.keyJump.isDown();
        boolean pressed = down && !jumpWasDown;
        jumpWasDown = down;
        if (player != previousPlayer) {
            previousPlayer = player;
            firstTap = -1;
        }
        if (player == null || client.gui.screen() != null || !player.isFallFlying()
                || !player.getItemBySlot(EquipmentSlot.CHEST).is(HsiWuContent.WINGS)) {
            firstTap = -1;
            return;
        }
        if (!pressed) return;
        if (firstTap >= 0 && player.tickCount - firstTap <= DOUBLE_TAP_TICKS) {
            firstTap = -1;
            if (ClientPlayNetworking.canSend(HsiWuWingBoost.TYPE)) ClientPlayNetworking.send(HsiWuWingBoost.REQUEST);
        } else {
            firstTap = player.tickCount;
        }
    }
}
