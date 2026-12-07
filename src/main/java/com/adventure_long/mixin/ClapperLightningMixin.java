package com.adventure_long.mixin;

import com.adventure_long.ClapperDemonChiItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class ClapperLightningMixin {
    @Inject(method="thunderHit",at=@At("HEAD"),cancellable=true)
    private void adventureLong$thunderWard(ServerLevel level,LightningBolt bolt,CallbackInfo ci){
        if((Object)this instanceof LivingEntity living&&ClapperDemonChiItem.holding(living))ci.cancel();
    }
}
