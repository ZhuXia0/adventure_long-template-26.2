
package com.adventure_long;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

final class RabbitAbility implements TalismanAbility {
	private static final Identifier SPEED = Adventure_long.id("rabbit/b744e03a-6778-4c68-9700-d876cf4ee266");
	private record Point(ServerLevel level, Vec3 pos, float yaw, float pitch, int tick) { }
	private static final class State {
		final ArrayDeque<Point> history = new ArrayDeque<>();
		int sprintEnd, sprintReady, rewindReady, protectedUntil;
	}
	private static final Map<ServerPlayer, State> STATES = new IdentityHashMap<>();

	@Override public Mode mode() { return Mode.PASSIVE_AND_ACTIVE; }

	@Override public void onGain(ServerPlayer player) { updateSpeed(player, TalismanConfig.rabbit.speedMultiplier()); }

	@Override public void onLose(ServerPlayer player) {
		var state = STATES.get(player);
		if (state != null) state.sprintEnd = 0;
		player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED);
	}

	static void clear(ServerPlayer player, boolean leaving) {
		if (leaving) STATES.remove(player);
		else if (STATES.containsKey(player)) STATES.get(player).history.clear();
	}

	private static void updateSpeed(ServerPlayer player, double multiplier) {
		var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		var current = speed.getModifier(SPEED);
		// Use the same multiplication order as the vanilla attribute, excluding our own modifier.
		double base = speed.getBaseValue(), sum = 0, total = 1;
		for (var mod : speed.getModifiers()) {
			if (mod.id().equals(SPEED)) continue;
			switch (mod.operation()) {
				case ADD_VALUE -> base += mod.amount();
				case ADD_MULTIPLIED_BASE -> sum += mod.amount();
				case ADD_MULTIPLIED_TOTAL -> total *= 1 + mod.amount();
			}
		}
		double unmodified = base * (1 + sum) * total;
		double amount = unmodified > 0
			? Math.min(multiplier, TalismanConfig.rabbit.maxSpeedClamp() / unmodified) - 1 : multiplier - 1;
		if (current == null || Math.abs(current.amount() - amount) > 1e-10)
			speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}

	static void tick(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator() || !TalismanConfig.rabbit.enabled()) return;
		int now = player.tickCount;
		var cfg = TalismanConfig.rabbit;
		var state = STATES.computeIfAbsent(player, ignored -> new State());
		int window = cfg.rewindSeconds() * 20;
		while (!state.history.isEmpty() && now - state.history.getFirst().tick() > window + cfg.sampleEveryTicks())
			state.history.removeFirst();
		if (now % cfg.sampleEveryTicks() == 0 && !player.isPassenger() && !player.isVehicle())
			state.history.addLast(new Point(player.level(), player.position(), player.getYRot(), player.getXRot(), now));
		if (!HandAbilities.Held.RABBIT.heldBy(player)) return;
		boolean sprint = now < state.sprintEnd;
		// Vanilla controlled flight has its own speed; do not multiply it by the running bonus.
		updateSpeed(player, player.getAbilities().flying ? 1 : sprint ? cfg.sprintMultiplier() : cfg.speedMultiplier());
		if (sprint && !player.getAbilities().flying && now % 5 == 0) {
			Vec3 at = player.position();
			AbilityEffects.send(player.level(), AbilityEffects.SPRINT, at, at);
		}
	}

	static boolean protects(ServerPlayer player, DamageSource source) {
		var state = STATES.get(player);
		return state != null && player.tickCount < state.protectedUntil
			&& (source.is(DamageTypeTags.IS_FALL) || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL));
	}

	@Override public InteractionResult onUse(Context context) {
		ServerPlayer player = context.player();
		if (!HandAbilities.Held.RABBIT.heldBy(player)) return InteractionResult.PASS;
		var cfg = TalismanConfig.rabbit;
		var state = STATES.computeIfAbsent(player, ignored -> new State());
		int now = player.tickCount;
		if (player.isShiftKeyDown()) {
			if (now < state.rewindReady) return cooling(player);
			// TODO: 真·时空穿越不在本轮范围，当前为位置回溯降级实现。
			Point point = null;
			for (Point sample : state.history) {
				if (now - sample.tick() <= cfg.rewindSeconds() * 20 + cfg.sampleEveryTicks()) {
					point = sample;
					break;
				}
			}
			if (point == null || now - point.tick() < cfg.rewindSeconds() * 20 - cfg.sampleEveryTicks()
				|| !safe(player, point)) {
				HandAbilities.message(player, "rewind_unsafe");
				return InteractionResult.FAIL;
			}
			Vec3 from = player.position();
			Vec3 to = point.pos();
			if (!player.teleportTo(point.level(), to.x, to.y, to.z, Set.of(), point.yaw(), point.pitch(), false))
				return InteractionResult.FAIL;
			player.resetFallDistance();
			state.protectedUntil = now + 10;
			state.rewindReady = now + cfg.rewindCooldown();
			FormNetworking.showCooldown(player, "rabbit_talisman", true, cfg.rewindCooldown());
			state.history.clear();
			AbilityEffects.send(player.level(), AbilityEffects.REWIND, from, to);
			HandAbilities.message(player, "rewind");
			return InteractionResult.SUCCESS_SERVER;
		}
		if (now < state.sprintReady) return cooling(player);
		state.sprintEnd = now + cfg.sprintTicks();
		state.sprintReady = now + cfg.sprintCooldown();
		FormNetworking.showCooldown(player, "rabbit_talisman", false, cfg.sprintCooldown());
		if (!player.getAbilities().flying) updateSpeed(player, cfg.sprintMultiplier());
		// The vanilla item cooldown would also block the independent rewind action.
		Vec3 at = player.position();
		AbilityEffects.send(player.level(), AbilityEffects.SPRINT, at, at);
		return InteractionResult.SUCCESS_SERVER;
	}

	private static InteractionResult cooling(ServerPlayer player) {
		HandAbilities.message(player, "cooldown");
		return InteractionResult.SUCCESS_SERVER;
	}

	private static boolean safe(ServerPlayer player, Point point) {
		if (player.isPassenger() || player.isVehicle() || point.level() != player.level()) return false;
		var level = point.level();
		var box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(point.pos());
		if (box.minY < level.getMinY() || box.maxY >= level.getMaxY() || !level.getWorldBorder().isWithinBounds(box)) return false;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 0.1, box.minZ),
			BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (!level.hasChunkAt(pos) || !level.getFluidState(pos).isEmpty()) return false;
		}
		return level.noCollision(player, box) && !level.noBlockCollision(player, box.move(0, -0.08, 0));
	}
}
