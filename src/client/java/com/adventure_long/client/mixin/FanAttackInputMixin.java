package com.adventure_long.client.mixin;

import com.adventure_long.FanDemonChiItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class FanAttackInputMixin {
    private static int fanHand(Minecraft mc){
        if(mc.player==null||mc.gui.screen()!=null||mc.player.isSpectator())return -1;
        if(mc.player.getMainHandItem().is(FanDemonChiItem.ITEM))return 0;
        if(mc.player.getMainHandItem().isEmpty()&&mc.player.getOffhandItem().is(FanDemonChiItem.ITEM))return 1;
        return -1;
    }
    @Inject(method="startAttack",at=@At("HEAD"),cancellable=true)
    private void adventureLong$toggleFan(CallbackInfoReturnable<Boolean> cir){
        int hand=fanHand((Minecraft)(Object)this);if(hand<0)return;
        ClientPlayNetworking.send(new FanDemonChiItem.Toggle(hand));cir.setReturnValue(false);
    }
    @Inject(method="continueAttack",at=@At("HEAD"),cancellable=true)
    private void adventureLong$stopFanMining(boolean attacking,CallbackInfo ci){
        if(fanHand((Minecraft)(Object)this)>=0)ci.cancel();
    }
}
