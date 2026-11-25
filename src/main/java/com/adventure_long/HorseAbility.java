package com.adventure_long;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

public final class HorseAbility implements TalismanAbility {
	@Override public Mode mode() { return Mode.PASSIVE; }
	@Override public InteractionResult onUse(Context context) { return InteractionResult.PASS; }
	@Override public void onGain(ServerPlayer player) { tick(player); }

	public static boolean blocks(ServerPlayer player, MobEffectInstance effect) {
		return HandAbilities.Held.HORSE.heldBy(player) && harmful(effect);
	}

	public static boolean blocks(ServerPlayer player, net.minecraft.world.effect.MobEffect effect) {
		return HandAbilities.Held.HORSE.heldBy(player) && harmful(effect);
	}

	private static boolean harmful(MobEffectInstance effect) {
		return harmful(effect.getEffect().value());
	}

	public static boolean harmful(net.minecraft.world.effect.MobEffect effect) {
		return effect.getCategory() == MobEffectCategory.HARMFUL;
	}

	static void tick(ServerPlayer player) {
		if (!HandAbilities.Held.HORSE.heldBy(player)) return;
		var harmfulEffects = player.getActiveEffects().stream().filter(HorseAbility::harmful).toList();
		for (var effect : harmfulEffects) player.removeEffect(effect.getEffect());
	}
}
