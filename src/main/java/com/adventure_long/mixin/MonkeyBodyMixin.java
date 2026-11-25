package com.adventure_long.mixin;

import com.adventure_long.MonkeyAbility;
import com.adventure_long.MonkeyTraits;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Avatar.class)
abstract class MonkeyBodyMixin {
	@Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
	private void adventureLong$creatureDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
		if ((Object) this instanceof Player player) {
			var type = MonkeyAbility.form(player);
			if (type != null) cir.setReturnValue(MonkeyAbility.dimensions(type));
		}
	}

	@Mixin(LivingEntity.class)
	static abstract class Traits {
		@Inject(method = "canBreatheUnderwater", at = @At("HEAD"), cancellable = true)
		private void adventureLong$breatheUnderwater(CallbackInfoReturnable<Boolean> cir) {
			if ((Object) this instanceof Player player && MonkeyTraits.breathesUnderwater(MonkeyAbility.traitForm(player)))
				cir.setReturnValue(true);
		}

		@Inject(method = "isSensitiveToWater", at = @At("HEAD"), cancellable = true)
		private void adventureLong$waterDamage(CallbackInfoReturnable<Boolean> cir) {
			if ((Object) this instanceof Player player && MonkeyTraits.sensitiveToWater(MonkeyAbility.traitForm(player)))
				cir.setReturnValue(true);
		}

		@Inject(method = "canFreeze", at = @At("HEAD"), cancellable = true)
		private void adventureLong$freezeImmunity(CallbackInfoReturnable<Boolean> cir) {
			if ((Object) this instanceof Player player && MonkeyTraits.immuneToFreezing(MonkeyAbility.traitForm(player)))
				cir.setReturnValue(false);
		}

		@Inject(method = "calculateFallDamage", at = @At("HEAD"), cancellable = true)
		private void adventureLong$fallImmunity(double distance, float multiplier, CallbackInfoReturnable<Integer> cir) {
			if ((Object) this instanceof Player player && MonkeyTraits.immuneToFalling(MonkeyAbility.traitForm(player)))
				cir.setReturnValue(0);
		}

		@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
		private void adventureLong$lavaSurface(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
			if (fluid.is(FluidTags.LAVA) && (Object) this instanceof Player player
				&& MonkeyTraits.walksOnLava(MonkeyAbility.traitForm(player))) cir.setReturnValue(true);
		}

		@WrapOperation(method = "travelInWater", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"))
		private boolean adventureLong$dolphinSwim(LivingEntity entity, Holder<MobEffect> effect, Operation<Boolean> original) {
			return original.call(entity, effect) || entity instanceof Player player
				&& MonkeyTraits.swimsFast(MonkeyAbility.traitForm(player));
		}
	}

	@Mixin(Player.class)
	static abstract class Climbing {
		@Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
		private void adventureLong$climbWalls(CallbackInfoReturnable<Boolean> cir) {
			var player = (Player) (Object) this;
			if (player.horizontalCollision && !player.getAbilities().flying
				&& MonkeyTraits.climbsWalls(MonkeyAbility.traitForm(player))) cir.setReturnValue(true);
		}
	}
}
