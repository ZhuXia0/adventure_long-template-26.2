package com.adventure_long;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

public final class DogAbility implements TalismanAbility {
	@Override public Mode mode() { return Mode.PASSIVE; }
	@Override public InteractionResult onUse(Context context) { return InteractionResult.PASS; }

	public static float limit(ServerPlayer player, DamageSource source, float health) {
		if (!HandAbilities.Held.DOG.heldBy(player) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
			|| source.is(DamageTypes.GENERIC_KILL)) return health;
		return Math.max(Math.min(player.getHealth(), 1), health);
	}
}
