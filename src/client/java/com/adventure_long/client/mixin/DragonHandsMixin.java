package com.adventure_long.client.mixin;

import com.adventure_long.client.DragonFlameRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class DragonHandsMixin {
    @Shadow protected abstract void renderPlayerArm(PoseStack pose,SubmitNodeCollector collector,int light,float equip,float swing,HumanoidArm arm);
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void adventureLong$palmBlast(AbstractClientPlayer player,float partial,float pitch,InteractionHand hand,
        float swing,ItemStack stack,float equip,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        float age=DragonFlameRenderer.handAge(partial);
        if(age<0||age>=18||hand!=InteractionHand.MAIN_HAND||player.isInvisible())return;
        int sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        double raise=Math.min(1,age/2),recover=Math.max(0,(age-10)/8);
        double kick=Math.exp(-Math.pow((age-3)/1.5,2));
        pose.pushPose();
        pose.translate(sign*.06*(1-recover),.12*raise*(1-recover),-.22*raise*(1-recover)+kick*.13);
        pose.mulPose(Axis.XP.rotationDegrees((float)(-13*raise*(1-recover)+kick*7)));
        pose.mulPose(Axis.ZP.rotationDegrees((float)(sign*-12*raise*(1-recover))));
        renderPlayerArm(pose,collector,15728880,(float)(.1*recover),0,player.getMainArm());
        pose.popPose();ci.cancel();
    }
}
