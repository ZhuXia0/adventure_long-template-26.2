
package com.adventure_long.mixin;

import com.adventure_long.OxAbility;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class HeldEntityMixin {
	@WrapOperation(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
	private boolean adventureLong$allowOxMount(EntityType<?> type, Operation<Boolean> original,
		Entity vehicle, boolean force, boolean emitEvent) {
		return OxAbility.mounting((Entity) (Object) this, vehicle) || original.call(type);
	}

	@Inject(method = "getPassengerRidingPosition", at = @At("HEAD"), cancellable = true)
	private void adventureLong$positionAbovePlayer(Entity passenger, CallbackInfoReturnable<Vec3> cir) {
		if ((Object) this instanceof Player player && OxAbility.raised(passenger))
			cir.setReturnValue(player.position().add(0, player.getBbHeight(), 0));
	}

	@Inject(method = "shouldBeSaved", at = @At("RETURN"), cancellable = true)
	private void adventureLong$saveHeldMobSeparately(CallbackInfoReturnable<Boolean> cir) {
		Entity entity = (Entity) (Object) this;
		if (OxAbility.carried(entity) && (entity.getRemovalReason() == null || entity.getRemovalReason().shouldSave()))
			cir.setReturnValue(true);
	}

	@Inject(method = "save", at = @At("HEAD"), cancellable = true)
	private void adventureLong$saveStandalone(ValueOutput out, CallbackInfoReturnable<Boolean> cir) {
		if (OxAbility.carried((Entity) (Object) this)) cir.setReturnValue(OxAbility.saveCarried((Entity) (Object) this, out));
	}

	@Inject(method = "saveAsPassenger", at = @At("HEAD"), cancellable = true)
	private void adventureLong$skipNestedSave(ValueOutput out, CallbackInfoReturnable<Boolean> cir) {
		if (OxAbility.carried((Entity) (Object) this) && !OxAbility.savingCarried((Entity) (Object) this))
			cir.setReturnValue(false);
	}

	@Mixin(Mob.class)
	static abstract class Ai {
		@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
		private void adventureLong$pauseCarriedAi(CallbackInfo ci) {
			if (OxAbility.carried((Mob) (Object) this)) ci.cancel();
		}
	}
}
