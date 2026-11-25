package com.adventure_long.client.mixin;

import com.adventure_long.client.MonkeyFormClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class MonkeyRendererMixin {
	@Inject(method = "extractEntity", at = @At("RETURN"), cancellable = true)
	private void adventureLong$replacePlayerModel(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
		if (entity instanceof AbstractClientPlayer player) {
			var base = cir.getReturnValue();
			var form = MonkeyFormClient.extract((EntityRenderDispatcher) (Object) this, player, base, partialTick);
			if (form != base) cir.setReturnValue(form);
		}
	}
}
