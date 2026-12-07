package com.adventure_long.client.mixin;

import com.adventure_long.client.DragonFlameRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A small visual kick in the view matrix; never rotates gameplay aim. */
@Mixin(GameRenderer.class)
abstract class DragonRecoilMixin {
    @Inject(method="bobHurt",at=@At("TAIL"))
    private void adventureLong$dragonKick(CameraRenderState state,PoseStack pose,CallbackInfo ci){
        var client=Minecraft.getInstance();
        if(!client.options.getCameraType().isFirstPerson())return;
        float age=DragonFlameRenderer.handAge(client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if(age<0||age>10)return;
        float kick=(float)(Math.exp(-Math.pow((age-3)/1.5,2))*.65);
        pose.mulPose(Axis.XP.rotationDegrees(-kick));
    }
}
