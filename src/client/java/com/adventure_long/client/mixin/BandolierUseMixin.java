package com.adventure_long.client.mixin;

import com.adventure_long.BandolierUseNetworking;
import com.adventure_long.TalismanContext;
import com.adventure_long.TalismanItems;
import com.adventure_long.TalismanAbilities;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class BandolierUseMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void adventureLong$useSelected(CallbackInfo ci) {
		Minecraft client = (Minecraft) (Object) this;
		if (client.player == null || client.gui.screen() != null || !TalismanContext.wearingBandolier(client.player)
			|| TalismanContext.selected(client.player) == null || !ClientPlayNetworking.canSend(BandolierUseNetworking.Use.TYPE)) return;
		var selected = TalismanContext.selected(client.player);
		if (selected == null || !TalismanContext.activeIs(client.player, selected)
			|| TalismanContext.activeIs(client.player, TalismanItems.PIG_TALISMAN)
			|| !TalismanAbilities.hasActive(TalismanContext.id(selected))) return;
		ClientPlayNetworking.send(new BandolierUseNetworking.Use());
		ci.cancel();
	}
}
