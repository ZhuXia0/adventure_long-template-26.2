package com.adventure_long.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MobEffectInstance.class)
public interface ImmortalEffectAccessor {
    @Accessor("hiddenEffect") MobEffectInstance adventureLong$getHiddenEffect();
}
