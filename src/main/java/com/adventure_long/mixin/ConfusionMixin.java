package com.adventure_long.mixin;

import com.adventure_long.ConfusionEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class ConfusionMixin {
    @Unique private boolean adventureLong$wasConfused;
    @Unique private LivingEntity adventureLong$forcedTarget;

    @Inject(method="setTarget",at=@At("HEAD"),cancellable=true)
    private void adventureLong$noPlayerTarget(LivingEntity target,CallbackInfo ci){
        Mob mob=(Mob)(Object)this;
        if(target instanceof Player&&ConfusionEffect.active(mob)){mob.setTarget(null);ci.cancel();}
    }
    @Inject(method="serverAiStep",at=@At("TAIL"))
    private void adventureLong$confusedAi(CallbackInfo ci){
        Mob mob=(Mob)(Object)this;
        if(ConfusionEffect.active(mob)){
            adventureLong$wasConfused=true;
            adventureLong$forcedTarget=ConfusionEffect.enforceTarget(mob);
        }else if(adventureLong$wasConfused){
            adventureLong$wasConfused=false;
            ConfusionEffect.releaseTarget(mob,adventureLong$forcedTarget);
            adventureLong$forcedTarget=null;
        }
    }

    @Mixin(LivingEntity.class)
    public static abstract class Immunity {
        @Inject(method="canBeAffected",at=@At("HEAD"),cancellable=true)
        private void adventureLong$bossImmune(MobEffectInstance effect,CallbackInfoReturnable<Boolean> cir){
            LivingEntity entity=(LivingEntity)(Object)this;
            if(effect.getEffect().equals(ConfusionEffect.TYPE)&&(entity instanceof Player||ConfusionEffect.isBoss(entity)))
                cir.setReturnValue(false);
        }
        @Inject(method="canAttack",at=@At("HEAD"),cancellable=true)
        private void adventureLong$noPlayerAttack(LivingEntity target,CallbackInfoReturnable<Boolean> cir){
            if(target instanceof Player&&ConfusionEffect.active((LivingEntity)(Object)this))cir.setReturnValue(false);
        }
    }
}
