package com.adventure_long.mixin;

import com.adventure_long.HsiWuEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class HsiWuGrabMixin {
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void adventureLong$holdGrabbedPlayer(CallbackInfoReturnable<Boolean> result) {
        Player player = (Player) (Object) this;
        if (player.getVehicle() instanceof HsiWuEntity) result.setReturnValue(false);
    }
}
