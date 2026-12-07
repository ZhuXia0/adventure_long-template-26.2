package com.adventure_long.client.mixin;

import com.adventure_long.client.UncleRayRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class UncleRayHandsMixin {
    @Inject(method="renderItem",at=@At("HEAD"))
    private void adventureLong$begin(LivingEntity entity,ItemStack stack,ItemDisplayContext context,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        UncleRayRenderer.beginItem(entity,stack,context);
    }
    @Inject(method="renderItem",at=@At("RETURN"))
    private void adventureLong$end(LivingEntity entity,ItemStack stack,ItemDisplayContext context,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        UncleRayRenderer.endItem();
    }

    @Mixin(targets="net.minecraft.client.renderer.item.ItemStackRenderState$LayerRenderState")
    static abstract class Layer {
        @Inject(method="submit",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"))
        private void adventureLong$mouth(PoseStack pose,SubmitNodeCollector collector,int light,int overlay,int outline,CallbackInfo ci){
            UncleRayRenderer.submitFromMouth(pose,collector);
        }
    }
}
