package com.adventure_long.mixin;

import com.adventure_long.GourdDemonChiItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Replace only water/air penalties; haste, fatigue and other mining modifiers still apply. */
@Mixin(Player.class)
abstract class GourdMiningMixin {
    private boolean adventureLong$gourdUnderwater() {
        Player player=(Player)(Object)this;
        return player.getMainHandItem().is(GourdDemonChiItem.ITEM)&&player.isEyeInFluid(FluidTags.WATER);
    }
    @ModifyExpressionValue(method="getDestroySpeed",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"))
    private double adventureLong$waterSpeed(double original){
        return adventureLong$gourdUnderwater()?2.0:original;
    }
    @ModifyExpressionValue(method="getDestroySpeed",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    private boolean adventureLong$swimmingSpeed(boolean original){
        return original||adventureLong$gourdUnderwater();
    }
}
