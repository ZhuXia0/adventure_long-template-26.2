
package com.adventure_long;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class OxAbility implements TalismanAbility {
	private static final Identifier DAMAGE = Adventure_long.id("ox/7786c0a4-4340-4aa5-963c-1cd08dc05ea1");
	private static final Identifier RESIST = Adventure_long.id("ox/ccf2618d-0f87-42a2-a4ec-35cfc8717a20");
	private static final Identifier ATTACK_SPEED = Adventure_long.id("ox/f7d4bc1e-5043-4bf1-a3cb-54b93a6f0c1a");
	private static final AttachmentType<Double> MINING = AttachmentRegistry.create(Adventure_long.id("ox_mining"),
		builder -> builder.syncWith(ByteBufCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly()));

	private static final AttachmentType<Boolean> RAISED = AttachmentRegistry.create(Adventure_long.id("ox_raised"),
		builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	private record Carry(Mob mob, int releaseAt) { }
	private record Thrown(ServerPlayer player, int earliest, int expires) { }
	private static final Map<Mob, Thrown> THROWN = new IdentityHashMap<>();
	private static final ThreadLocal<Mob> MOUNTING = new ThreadLocal<>();
	private static final Map<ServerPlayer, Carry> CARRIED = new IdentityHashMap<>();
	private static final Map<Mob, ServerPlayer> CARRIERS = new IdentityHashMap<>();
	private static final Map<ServerPlayer, Integer> NEXT_LIFT = new IdentityHashMap<>();

	@Override public Mode mode() { return Mode.PASSIVE_AND_ACTIVE; }

	@Override public void onGain(ServerPlayer player) {
		var cfg = TalismanConfig.ox;
		player.getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(add(DAMAGE, cfg.attackDamage()));
		player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).addOrUpdateTransientModifier(add(RESIST, cfg.knockbackResistance()));
		player.getAttribute(Attributes.ATTACK_SPEED).addOrUpdateTransientModifier(add(ATTACK_SPEED, cfg.attackSpeed()));
		player.setAttached(MINING, cfg.breakSpeedMultiplier());
	}

	private static AttributeModifier add(Identifier id, double amount) {
		return new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE);
	}

	@Override public void onLose(ServerPlayer player) {
		detach(player);
		player.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(DAMAGE);
		player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).removeModifier(RESIST);
		player.getAttribute(Attributes.ATTACK_SPEED).removeModifier(ATTACK_SPEED);
		player.removeAttached(MINING);
	}

	private static boolean applies(Player player, BlockState state, boolean hasBlockEntity) {
		return !hasBlockEntity && !state.hasBlockEntity()
			&& (player instanceof ServerPlayer ? HandAbilities.Held.OX.heldBy(player)
				: player.hasAttached(MINING) && (player.getMainHandItem().is(TalismanItems.OX_TALISMAN)
					|| player.getOffhandItem().is(TalismanItems.OX_TALISMAN)));
	}

	public static float miningProgress(Player player, BlockGetter level, BlockPos pos, BlockState state, float original) {
		try {
			if (original <= 0 || !applies(player, state, level.getBlockEntity(pos) != null)) return original;
			double multiplier = player instanceof ServerPlayer ? TalismanConfig.ox.breakSpeedMultiplier()
				: player.getAttachedOrElse(MINING, 1.0);
			// Match the progress divisor for a suitable tool, while leaving the loot check intact.
			return (float) (original * multiplier * (player.hasCorrectToolForDrops(state) ? 1 : 100.0 / 30.0));
		} catch (Exception exception) {
			Adventure_long.LOGGER.error("Ox mining progress failed", exception);
			return original;
		}
	}

	private record BreakScope(ServerLevel level, BlockPos pos) { }
	private static final ThreadLocal<BreakScope> BREAK = new ThreadLocal<>();

	public static boolean duringBreak(ServerPlayer player, ServerLevel level, BlockPos pos, BooleanSupplier action) {
		var previous = BREAK.get();
		BreakScope current = null;
		try {
			var state = level.getBlockState(pos);
			if (applies(player, state, level.getBlockEntity(pos) != null)) {
				current = new BreakScope(level, pos.immutable());
			}
		} catch (Exception exception) {
			Adventure_long.LOGGER.error("Ox break scope failed", exception);
		}
		if (current == null && previous == null) return action.getAsBoolean();
		BREAK.set(current);
		try { return action.getAsBoolean(); }
		finally {
			if (previous == null) BREAK.remove();
			else BREAK.set(previous);
		}
	}

	public static boolean suppressesSpawn(ServerLevel level, Vec3 at) {
		var scope = BREAK.get();
		return scope != null && scope.level() == level && at.distanceToSqr(Vec3.atCenterOf(scope.pos())) <= 4;
	}

	public static boolean suppressesLoot(ServerLevel level, BlockPos pos) {
		var scope = BREAK.get();
		return scope != null && scope.level() == level && scope.pos().equals(pos);
	}

	static boolean validMob(Mob mob) {
		return mob.isAlive() && !mob.isSpectator() && !mob.isPassenger() && !mob.isVehicle()
			&& !(mob instanceof EnderDragon || mob instanceof WitherBoss || mob instanceof PlayerRideable);
	}

	static void clear(ServerPlayer player, boolean leaving) {
		detach(player);
		THROWN.values().removeIf(thrown -> thrown.player() == player);
		if (leaving) NEXT_LIFT.remove(player);
	}

	static void unload(Entity entity) {
		if (entity instanceof Mob mob) {
			THROWN.remove(mob);
			if (CARRIERS.containsKey(mob)) detach(CARRIERS.get(mob));
		}
	}

	public static boolean carried(Entity entity) { return CARRIERS.containsKey(entity); }
	public static boolean raised(Entity entity) { return entity.getAttachedOrElse(RAISED, false); }
	public static boolean mounting(Entity rider, Entity vehicle) {
		return MOUNTING.get() == rider && vehicle instanceof ServerPlayer;
	}

	private static boolean mount(Mob mob, ServerPlayer player) {
		MOUNTING.set(mob);
		try { return mob.startRiding(player, true, true); }
		finally { MOUNTING.remove(); }
	}

	private static final ThreadLocal<Entity> SAVING = new ThreadLocal<>();
	public static boolean savingCarried(Entity entity) { return SAVING.get() == entity; }

	public static boolean saveCarried(Entity entity, ValueOutput out) {
		SAVING.set(entity);
		try {
			boolean saved = entity.saveAsPassenger(out);
			if (saved) {
				// A held mob is saved as a standalone entity at its current location.
				out.discard("Pos");
				out.store("Pos", Vec3.CODEC, entity.position());
			}
			return saved;
		} finally { SAVING.remove(); }
	}

	private static Mob detach(ServerPlayer player) {
		Carry carry = CARRIED.remove(player);
		if (carry == null) return null;
		Mob mob = carry.mob();
		CARRIERS.remove(mob);
		mob.removeAttached(RAISED);
		if (mob.getVehicle() == player) mob.stopRiding();
		return mob;
	}

	private static void toss(ServerPlayer player) {
		Mob mob = detach(player);
		if (mob == null || !mob.isAlive() || mob.level() != player.level()) return;
		var direction = player.getLookAngle();
		int now = player.tickCount;
		THROWN.put(mob, new Thrown(player, now + 3, now + 100));
		mob.setDeltaMovement(direction.scale(1.15).add(0, 0.45, 0));
		mob.hurtMarked = true;
	}

	static void tick(ServerPlayer player) {
		for (var mob : java.util.List.copyOf(THROWN.keySet())) {
			var thrown = THROWN.get(mob);
			if (thrown == null || thrown.player() != player) continue;
			if (!mob.isAlive() || mob.level() != player.level() || player.tickCount >= thrown.expires()) THROWN.remove(mob);
			else if (player.tickCount >= thrown.earliest() && (mob.onGround() || mob.isInWater())) {
				THROWN.remove(mob);
				mob.hurtServer(player.level(), player.damageSources().playerAttack(player), 4);
			}
		}
		Carry carry = CARRIED.get(player);
		if (carry == null) return;
		if (!carry.mob().isAlive() || carry.mob().level() != player.level()
			|| carry.mob().getVehicle() != player || player.isPassenger()) detach(player);
		else if (player.tickCount >= carry.releaseAt()) toss(player);
	}

	@Override public InteractionResult onUse(Context context) {
		return lift(context.player(), null);
	}

	static InteractionResult lift(ServerPlayer player, EntityHitResult clicked) {
		if (!HandAbilities.Held.OX.heldBy(player) || player.isPassenger()) return InteractionResult.PASS;
		if (GoatAbility.active(player)) return InteractionResult.PASS;
		tick(player);
		if (CARRIED.containsKey(player)) {
			toss(player);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (player.tickCount < NEXT_LIFT.getOrDefault(player, 0)) {
			HandAbilities.message(player, "cooldown");
			return InteractionResult.SUCCESS_SERVER;
		}
		if (player.isVehicle()) return InteractionResult.PASS;
		double range = TalismanConfig.ox.liftRange();
		var candidate = clicked == null ? AbilityRay.cast(player, range, true).entity() : clickedMob(player, clicked, range);
		if (candidate instanceof EnderDragonPart part) candidate = part.parentMob;
		if (!(candidate instanceof Mob mob) || !mob.isAlive() || mob.isSpectator()
			|| mob.isPassenger() || mob.isVehicle() || !mount(mob, player)) {
			HandAbilities.message(player, "ox_lift_fail");
			return InteractionResult.FAIL;
		}
		int until = player.tickCount + TalismanConfig.ox.liftCooldown();
		CARRIED.put(player, new Carry(mob, until));
		CARRIERS.put(mob, player);
		mob.setAttached(RAISED, true);
		NEXT_LIFT.put(player, until);
		FormNetworking.showCooldown(player, "ox_talisman", false, TalismanConfig.ox.liftCooldown());
		mob.getNavigation().stop();
		return InteractionResult.SUCCESS_SERVER;
	}

	private static Entity clickedMob(ServerPlayer player, EntityHitResult hit, double range) {
		var target = hit.getEntity();
		var point = hit.getLocation();
		var eyes = player.getEyePosition();
		if (!target.getBoundingBox().inflate(0.25).contains(point) || !(eyes.distanceToSqr(point) <= range * range)
			|| player.level().clip(new ClipContext(eyes, point, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) return null;
		return target;
	}
}
