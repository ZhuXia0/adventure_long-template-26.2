package com.adventure_long;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class AbilityRay {
	private AbilityRay() { }
	record Hit(Vec3 start, Vec3 end, BlockHitResult block, Entity entity) { }
	static Hit cast(ServerPlayer player, double range, boolean entities) {
		ServerLevel level = (ServerLevel) player.level();
		Vec3 start = player.getEyePosition();
		Vec3 far = start.add(player.getLookAngle().scale(Math.min(range, TalismanConfig.maxRange)));
		BlockHitResult block = level.clip(new ClipContext(start, far, ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, player));
		Vec3 end = block.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? far : block.getLocation();
		Entity found = null;
		if (entities) {
			double best = start.distanceToSqr(end);
			for (Entity candidate : level.getAllEntities()) {
				if (candidate == player || !candidate.isAlive() || candidate.isSpectator()
					|| candidate.distanceToSqr(player) > range * range + 16) continue;
				var point = candidate.getBoundingBox().inflate(0.2).clip(start, end);
				if (point.isPresent() && start.distanceToSqr(point.get()) < best) {
					best = start.distanceToSqr(point.get());
					found = candidate;
					end = point.get();
				}
			}
		}
		return new Hit(start, end, block, found);
	}
}
