package com.adventure_long.client.mixin;

import com.adventure_long.client.GourdMiningClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class GourdMiningHandsMixin {
    @Shadow public abstract void renderItem(LivingEntity entity,ItemStack stack,ItemDisplayContext context,
        PoseStack pose,SubmitNodeCollector collector,int light);
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void adventureLong$suction(AbstractClientPlayer player,float partialTick,float pitch,InteractionHand hand,
        float swing,ItemStack stack,float equip,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        if(hand!=InteractionHand.MAIN_HAND||!GourdMiningClient.mining(Minecraft.getInstance()))return;
        boolean right=player.getMainArm()==HumanoidArm.RIGHT;int sign=right?1:-1;
        float time=player.tickCount+partialTick;
        pose.pushPose();
        pose.translate(sign*.28,-.22+Math.sin(time*.65)*.005,-.90);
        // Model +Y is the open neck; rotate it toward the crosshair (-Z).
        pose.mulPose(Axis.YP.rotationDegrees(sign*5.5f));
        pose.mulPose(Axis.XP.rotationDegrees(-86.5f));
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.sin(time*.5)*2));
        float pulse=1+(float)Math.sin(time*.65)*.018f;
        pose.scale(.42f*pulse,.42f,.42f*pulse);
        renderItem(player,stack,ItemDisplayContext.NONE,pose,collector,light);
        pose.popPose();ci.cancel();
    }
}
