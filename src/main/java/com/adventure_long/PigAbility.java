package com.adventure_long;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;

final class PigAbility implements TalismanAbility {
	static final ResourceKey<DamageType> LASER = ResourceKey.create(Registries.DAMAGE_TYPE, Adventure_long.id("laser"));
	static final ResourceKey<DamageType> PIERCING_LASER = ResourceKey.create(Registries.DAMAGE_TYPE, Adventure_long.id("laser_piercing"));
	@Override public Mode mode() { return Mode.ACTIVE; }
	@Override public InteractionResult onUse(Context ctx) {
		if (!TalismanConfig.pig.enabled()) return InteractionResult.PASS;
		var player = ctx.player();
		var level = (net.minecraft.server.level.ServerLevel) player.level();
		var hit = AbilityRay.cast(player, TalismanConfig.pig.range(), true);
		if (hit.entity() instanceof LivingEntity living && (!(living instanceof Player) || TalismanConfig.pvpEnabled)) {
			living.hurtServer(level, level.damageSources().source(
				TalismanConfig.pig.armorPierce() ? PIERCING_LASER : LASER, player), TalismanConfig.pig.damage());
			if (TalismanConfig.pig.ignite() && (!(living instanceof HsiWuEntity boss) || boss.tailSevered()))
				living.igniteForSeconds(3);
		} else if (hit.entity() == null && hit.block().getType() == HitResult.Type.BLOCK) {
			BlockPos target = hit.block().getBlockPos().relative(hit.block().getDirection());
			if (TalismanConfig.griefing && TalismanConfig.pig.breakBlocks()
				&& TalismanConfig.pig.breakWhitelist().contains(
					net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.block().getBlockPos()).getBlock()).toString())) {
				level.setBlock(hit.block().getBlockPos(), Blocks.AIR.defaultBlockState(), 3);
			} else if (TalismanConfig.pig.ignite()
				&& level.getBlockState(target).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, target)) {
				level.setBlock(target, Blocks.FIRE.defaultBlockState(), 3);
			}
		}
		AbilityEffects.sendLaser(player, hit.start(), hit.end());
		level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5f, 1.8f);
		// TODO: Phase 4 龙+猪组合技。
		return InteractionResult.SUCCESS_SERVER;
	}
}
