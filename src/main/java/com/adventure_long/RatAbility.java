package com.adventure_long;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RatAbility implements TalismanAbility {
	private static final String OWNER_PREFIX = "adventure_long_rat_";
	@Override public Mode mode() { return Mode.ACTIVE; }
	@Override public InteractionResult onUse(Context ctx) {
		if (!TalismanConfig.rat.enabled() || ctx.blockHit() == null) return InteractionResult.PASS;
		var player = ctx.player();
		var level = (net.minecraft.server.level.ServerLevel) player.level();
		BlockPos pos = ctx.blockHit().getBlockPos();
		if (player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > 36) return InteractionResult.PASS;
		BlockState original = level.getBlockState(pos);
		boolean snow = original.is(Blocks.SNOW_BLOCK);
		boolean iron = original.is(Blocks.IRON_BLOCK);
		if (!snow && !iron) {
			player.sendSystemMessage(Component.translatable("message.adventure_long.invalid_block"), true);
			return InteractionResult.PASS;
		}
		int count = 0;
		String ownerTag = OWNER_PREFIX + player.getUUID();
		for (var dimension : level.getServer().getAllLevels())
			for (var existing : dimension.getAllEntities())
				if (existing.isAlive() && existing.entityTags().contains(ownerTag)) count++;
		if (count >= TalismanConfig.rat.summonLimitPerPlayer()) {
			player.sendSystemMessage(Component.translatable("message.adventure_long.summon_limit"), true);
			return InteractionResult.PASS;
		}
		var entity = snow ? EntityTypes.SNOW_GOLEM.create(level, EntitySpawnReason.TRIGGERED)
			: EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (entity == null) return InteractionResult.PASS;
		entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		if (iron && entity instanceof IronGolem golem) golem.setPlayerCreated(true);
		entity.addTag(ownerTag);
		// Check the complete 2/3-block tall volume, treating only the source cube as removed.
		AABB box = entity.getBoundingBox();
		for (var nearby : level.getAllEntities()) {
			if (nearby != player && nearby.isAlive() && nearby.getBoundingBox().intersects(box)) {
				player.sendSystemMessage(Component.translatable("message.adventure_long.no_space"), true);
				return InteractionResult.PASS;
			}
		}
		for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++)
			for (int y = (int) Math.floor(box.minY); y <= (int) Math.floor(box.maxY); y++)
				for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
					BlockPos check = new BlockPos(x, y, z);
					if (!check.equals(pos) && !level.getBlockState(check).getCollisionShape(level, check).isEmpty()) {
						player.sendSystemMessage(Component.translatable("message.adventure_long.no_space"), true);
						return InteractionResult.PASS;
					}
				}
		if (!level.getBlockState(pos).equals(original) || !level.removeBlock(pos, false)) return InteractionResult.PASS;
		boolean spawned;
		try { spawned = level.addFreshEntity(entity); }
		catch (Exception exception) {
			level.setBlock(pos, original, 3);
			throw exception;
		}
		if (!spawned) {
			level.setBlock(pos, original, 3);
			return InteractionResult.PASS;
		}
		Vec3 at = Vec3.atCenterOf(pos);
		AbilityEffects.send(level, snow ? AbilityEffects.SNOW : AbilityEffects.IRON, at, at);
		level.playSound(null, pos, snow ? SoundEvents.SNOW_GOLEM_SHOOT : SoundEvents.IRON_GOLEM_REPAIR,
			SoundSource.PLAYERS, 0.8f, 1.0f);
		// TODO: 后续可扩展转化体标记 / 召回，本轮不实现。
		return InteractionResult.SUCCESS_SERVER;
	}
}
