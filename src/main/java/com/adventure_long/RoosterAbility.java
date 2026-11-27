
package com.adventure_long;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Collections;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class RoosterAbility implements TalismanAbility {
	private static final Identifier WEIGHTLESS = Adventure_long.id("rooster/aa600521-dbd4-40c7-a866-357360409efb");
	private static final double MAX_RISE = 8.0;
	private record Flight(GameType mode, boolean originalMayfly, boolean originalFlying, boolean owned) { }
	private record Lift(ServerPlayer caster, ServerLevel level, double top, int until) { }

	private static final Map<ServerPlayer, Flight> FLIGHT = new IdentityHashMap<>();
	private static final Set<ServerPlayer> SAFE_LANDING = Collections.newSetFromMap(new IdentityHashMap<>());
	private static final Map<LivingEntity, Lift> LIFTED = new IdentityHashMap<>();
	private static final Map<ServerPlayer, Integer> NEXT_LIFT = new IdentityHashMap<>();

	@Override public Mode mode() { return Mode.PASSIVE_AND_ACTIVE; }
	@Override public void onGain(ServerPlayer player) { reconcileFlight(player); }
	@Override public void onLose(ServerPlayer player) { reconcileFlight(player); releaseTargets(player); }

	public static boolean ownsFlight(ServerPlayer player) {
		var flight = FLIGHT.get(player);
		return flight != null && flight.mode() == player.gameMode() && flight.owned();
	}

	static void reconcileFlight(ServerPlayer player) {
		var old = FLIGHT.get(player);
		var abilities = player.getAbilities();
		var mode = player.gameMode();
		boolean rooster = HandAbilities.Held.ROOSTER.heldBy(player) && TalismanConfig.rooster.allowFlying();
		if (!rooster && !MonkeyAbility.grantsFlight(player)) {
			releaseFlight(player);
			return;
		}
		if (old != null && old.mode() == mode) {
			// Someone revoked the permission. Respect that decision until the next hold transition.
			if (old.owned() && !abilities.mayfly) {
				if (abilities.flying) {
					abilities.flying = false;
					player.onUpdateAbilities();
				}
				FLIGHT.put(player, new Flight(mode, false, false, false));
				protectLanding(player);
			}
			return;
		}
		if (old != null && old.owned() && !abilities.mayfly) protectLanding(player);
		boolean grant = !abilities.mayfly && mode != GameType.CREATIVE && mode != GameType.SPECTATOR;
		FLIGHT.put(player, new Flight(mode, abilities.mayfly, abilities.flying, grant));
		if (grant) {
			abilities.mayfly = true;
			player.onUpdateAbilities();
		}
	}

	private static void releaseFlight(ServerPlayer player) {
		var state = FLIGHT.remove(player);
		if (state == null || !state.owned()) return;
		if (player.gameMode() != state.mode()) {
			if (!player.getAbilities().mayfly) protectLanding(player);
			return;
		}
		var abilities = player.getAbilities();
		boolean changed = abilities.mayfly != state.originalMayfly() || abilities.flying != state.originalFlying();
		abilities.mayfly = state.originalMayfly();
		abilities.flying = state.originalFlying();
		protectLanding(player);
		if (changed) player.onUpdateAbilities();
	}

	private static void protectLanding(ServerPlayer player) {
		if (!TalismanConfig.rooster.clearFallDamageOnLose() && !HandAbilities.Held.MONKEY.heldBy(player)) return;
		player.resetFallDistance();
		if (player.isAlive() && !player.onGround()) SAFE_LANDING.add(player);
	}

	static boolean protects(ServerPlayer player, DamageSource source) {
		return source.is(DamageTypeTags.IS_FALL) && SAFE_LANDING.contains(player);
	}

	static void clear(ServerPlayer player, boolean leaving) {
		releaseFlight(player);
		releaseTargets(player);
		unload(player);
		if (leaving) {
			SAFE_LANDING.remove(player);
			NEXT_LIFT.remove(player);
		}
	}

	static void unload(Entity entity) {
		if (entity instanceof LivingEntity living && LIFTED.remove(living) != null) restoreGravity(living);
	}

	private static void restoreGravity(LivingEntity entity) {
		var gravity = entity.getAttribute(Attributes.GRAVITY);
		if (gravity != null) gravity.removeModifier(WEIGHTLESS);
	}

	private static void releaseTargets(ServerPlayer player) {
		LIFTED.entrySet().removeIf(entry -> {
			if (entry.getValue().caster() != player) return false;
			restoreGravity(entry.getKey());
			return true;
		});
	}

	static void tick(ServerPlayer player) {
		reconcileFlight(player);
		if (SAFE_LANDING.contains(player)) {
			if (!player.isAlive() || player.onGround() || player.isInWater() || player.isPassenger()) SAFE_LANDING.remove(player);
			else player.resetFallDistance();
		}
		LIFTED.entrySet().removeIf(entry -> {
			var lift = entry.getValue();
			if (lift.caster() != player) return false;
			var target = entry.getKey();
			if (player.tickCount >= lift.until() || !target.isAlive() || target.isRemoved()
				|| target.level() != lift.level() || player.level() != lift.level() || target.isPassenger() || target.isVehicle()) {
				restoreGravity(target);
				return true;
			}
			var velocity = target.getDeltaMovement();
			double limit = Math.max(0, Math.min(0.8, lift.top() - target.getY()));
			if (velocity.y > limit || (velocity.y > 0 && !canRise(lift.level(), target, Math.min(velocity.y, limit)))) {
				target.setDeltaMovement(velocity.x, canRise(lift.level(), target, limit) ? limit : 0, velocity.z);
				target.hurtMarked = true;
			}
			return false;
		});
	}

	private static boolean canRise(ServerLevel level, LivingEntity entity, double rise) {
		var box = entity.getBoundingBox().expandTowards(0, rise, 0);
		return box.maxY < level.getMaxY() && level.hasChunkAt(BlockPos.containing(entity.getX(), box.maxY, entity.getZ()))
			&& level.noBlockCollision(entity, box);
	}

	@Override public InteractionResult onUse(Context context) {
		ServerPlayer player = context.player();
		if (!HandAbilities.Held.ROOSTER.heldBy(player)) return InteractionResult.PASS;
		if (player.tickCount < NEXT_LIFT.getOrDefault(player, 0)) {
			HandAbilities.message(player, "cooldown");
			return InteractionResult.SUCCESS_SERVER;
		}
		var cfg = TalismanConfig.rooster;
		var hit = AbilityRay.cast(player, cfg.targetRange(), true);
		Entity candidate = hit.entity();
		if (candidate == null && cfg.affectSelf() && player.isShiftKeyDown()) candidate = player;
		if (!(candidate instanceof LivingEntity target) || LIFTED.containsKey(target)
			|| target.isPassenger() || target.isVehicle() || target.isSpectator() || !target.isAlive()) return InteractionResult.PASS;
		if (target instanceof ServerPlayer other) {
			if (other == player ? !cfg.affectSelf() : !(cfg.affectPlayers() && TalismanConfig.pvpEnabled && player.canHarmPlayer(other)))
				return InteractionResult.PASS;
		} else if (!(target instanceof Mob mob) || !OxAbility.validMob(mob)
			|| mob.getBbHeight() > 4 || mob.getBbWidth() > 4) return InteractionResult.PASS;

		double velocity = cfg.targetLiftVelocity();
		ServerLevel level = player.level();
		var gravity = target.getAttribute(Attributes.GRAVITY);
		if (gravity == null || !canRise(level, target, velocity)) {
			HandAbilities.message(player, "no_space");
			return InteractionResult.FAIL;
		}
		gravity.addOrUpdateTransientModifier(new AttributeModifier(WEIGHTLESS, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		int until = player.tickCount + cfg.targetGravityTicks();
		LIFTED.put(target, new Lift(player, level, Math.min(target.getY() + MAX_RISE,
			level.getMaxY() - target.getBbHeight() - 0.05), until));
		NEXT_LIFT.put(player, player.tickCount + 60);
		player.getCooldowns().addCooldown(TalismanContext.cooldownStack(player, TalismanItems.ROOSTER_TALISMAN, context.hand()), 60);
		Vec3 motion = target.getDeltaMovement();
		target.setDeltaMovement(motion.x, velocity, motion.z);
		target.hurtMarked = true;
		var at = target.position();
		AbilityEffects.send(level, AbilityEffects.LIFT, at, at);
		return InteractionResult.SUCCESS_SERVER;
	}
}
