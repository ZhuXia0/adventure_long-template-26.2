package com.adventure_long;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

final class DragonAbility implements TalismanAbility {
	static final ResourceKey<DamageType> BLAST = ResourceKey.create(Registries.DAMAGE_TYPE, Adventure_long.id("dragon_blast"));
	@Override public Mode mode() { return Mode.ACTIVE; }
	@Override public InteractionResult onUse(Context ctx) {
		if (!TalismanConfig.dragon.enabled()) return InteractionResult.PASS;
		var player = ctx.player();
		var level = (net.minecraft.server.level.ServerLevel) player.level();
		var hit = AbilityRay.cast(player, TalismanConfig.dragon.range(), false);
		var at = hit.end();
		int hostile = 0;
		for (var entity : level.getAllEntities())
			if (entity instanceof Monster monster && monster.isAlive() && monster.position().distanceToSqr(at) <= 64) hostile++;
		boolean enraged = player.getHealth() / player.getMaxHealth() < TalismanConfig.dragon.enrageHpThreshold()
			|| hostile >= TalismanConfig.dragon.enrageHostileCount();
		float radius = (float) Math.min(8.0, TalismanConfig.dragon.radius()
			* (enraged ? TalismanConfig.dragon.enragedMultiplier() : 1.0));
		var calculator = blastCalculator();
		level.explode(player, level.damageSources().source(BLAST, player), calculator, at.x, at.y, at.z,
			radius, false, // Visual dragon fire must not ignite blocks and burn dropped loot afterward.
			TalismanConfig.griefing && TalismanConfig.dragon.breakBlocks()
				? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
		// Keep vanilla damage immunity: overlapping blast and breath do not add two full hits.
		DragonBreath.damage(level, player, hit.start(), at, radius, enraged ? 15.0f : 10.0f);
		AbilityEffects.sendDragon(player, hit.start(), at, radius);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 0.8f, 1.0f);
		// TODO: Phase 4 组合技。
		return InteractionResult.SUCCESS_SERVER;
	}
	static net.minecraft.world.level.ExplosionDamageCalculator blastCalculator() {
		return new net.minecraft.world.level.ExplosionDamageCalculator() {
			@Override public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion,
				net.minecraft.world.entity.Entity entity) {
				return !(entity instanceof net.minecraft.world.entity.item.ItemEntity)
					&& (!(entity instanceof net.minecraft.world.entity.player.Player) || TalismanConfig.pvpEnabled);
			}
		};
	}
}
