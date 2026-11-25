
package com.adventure_long.mixin;

import com.adventure_long.SnakeAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractThrownPotion.class)
abstract class SnakeSplashMixin {
	@Inject(method = "onHit", at = @At("HEAD"))
	private void adventureLong$splash(HitResult hit, CallbackInfo ci) {
		if (!((Object) this instanceof ThrownSplashPotion potion) || !(potion.level() instanceof ServerLevel level)) return;
		var origin = potion.getBoundingBox();
		float margin = ProjectileUtil.computeMargin(potion);
		for (var player : level.getEntitiesOfClass(ServerPlayer.class, origin.inflate(4, 2, 4))) {
			if (player.isAffectedByPotions() && (hit instanceof EntityHitResult direct && direct.getEntity() == player
				|| origin.distanceToSqr(player.getBoundingBox().inflate(margin)) < 16)) SnakeAbility.splash(player);
		}
	}
}
