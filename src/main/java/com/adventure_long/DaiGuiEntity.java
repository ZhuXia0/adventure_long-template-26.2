package com.adventure_long;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One server-owned attack state at a time; no terrain is actually destroyed. */
public final class DaiGuiEntity extends Monster {
	public static final float MAX_HEALTH = 100, MELEE_DAMAGE = 10, SKILL_DAMAGE = 6;
	public static final int BASE_MELEE_INTERVAL = 24, ENRAGED_MELEE_INTERVAL = 15;
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> STATE_AGE = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> SWING_VARIANT = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.INT);
	public enum State { SPAWN, IDLE, ALERT, CHASE, MELEE_SWING, CRACK_TELEGRAPH, PILLAR_TELEGRAPH,
		ROCK_TELEGRAPH, BURROW_TELEGRAPH, CRACK_EXECUTE, PILLAR_EXECUTE, ROCK_EXECUTE,
		BURROW_ENTER, BURROW_MOVE, EMERGE, STAGGER, DEATH }
	private static final int[] COOLDOWNS = {100, 120, 75, 180};
	private final int[] readyAt = new int[4];
	private final Map<LivingEntity, Threat> threat = new HashMap<>();
	private final Map<LivingEntity, Integer> rootedUntil = new HashMap<>();
	private final List<ItemStack> pendingDeathDrops = new ArrayList<>();
	private record Threat(float damage, int lastHit) { }
	private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), getDisplayName(),
		BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
	private int stateStart, nextMelee, nextTargetScan;
	private LivingEntity attackTarget;
	private Vec3 attackPoint = Vec3.ZERO;
	private Vec3 rockPosition = Vec3.ZERO, rockVelocity = Vec3.ZERO;
	private Vec3 burrowSafePosition = Vec3.ZERO;
	private int rockTicks;

	public DaiGuiEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		xpReward = 150;
	}
	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH)
			.add(Attributes.ATTACK_DAMAGE, MELEE_DAMAGE).add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.FOLLOW_RANGE, 40);
	}
	@Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STATE, State.SPAWN.ordinal()).define(STATE_AGE, 0).define(ENRAGED, false).define(SWING_VARIANT, 0);
	}
	public State state() { return State.values()[Math.min(State.values().length - 1, entityData.get(STATE))]; }
	public int stateAge() { return Math.max(0, tickCount - entityData.get(STATE_AGE)); }
	public boolean enraged() { return entityData.get(ENRAGED); }
	public int swingVariant() { return entityData.get(SWING_VARIANT); }
	private void enter(State state) {
		entityData.set(STATE, state.ordinal());
		entityData.set(STATE_AGE, tickCount);
		stateStart = tickCount;
	}
	@Override protected void registerGoals() {
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.65) {
			@Override public boolean canUse() { return DaiGuiEntity.this.getTarget() == null && super.canUse(); }
			@Override public boolean canContinueToUse() {
				return DaiGuiEntity.this.getTarget() == null && super.canContinueToUse();
			}
		});
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 18));
		goalSelector.addGoal(9, new RandomLookAroundGoal(this));
	}
	@Override public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bossBar.addPlayer(player);
	}
	@Override public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bossBar.removePlayer(player);
	}
	@Override public void setCustomName(net.minecraft.network.chat.Component name) {
		super.setCustomName(name);
		bossBar.setName(getDisplayName());
	}
	@Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hit = super.hurtServer(level, source, amount);
		if (hit && isAlive() && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			Threat old = threat.get(attacker);
			threat.put(attacker, new Threat(Math.min(1000, amount + (old == null ? 0 : old.damage)), tickCount));
			if (telegraphing() && amount >= 7 && getRandom().nextFloat() < 0.28f) {
				enter(State.STAGGER);
				getNavigation().stop();
			}
		}
		return hit;
	}
	private boolean telegraphing() {
		return switch (state()) {
			case CRACK_TELEGRAPH, PILLAR_TELEGRAPH, ROCK_TELEGRAPH, BURROW_TELEGRAPH -> true;
			default -> false;
		};
	}
	@Override protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount == 1) {
			level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 18, 0.7, 0.1, 0.7, 0.04);
			playSound(SoundEvents.GRAVEL_BREAK, 1.4f, 0.7f);
		}
		updateRock(level);
		rootedUntil.entrySet().removeIf(entry -> {
			LivingEntity victim = entry.getKey();
			if (!victim.isAlive() || victim.level() != level || tickCount >= entry.getValue()) return true;
			Vec3 motion = victim.getDeltaMovement();
			victim.setDeltaMovement(motion.x * 0.12, motion.y, motion.z * 0.12);
			return false;
		});
		bossBar.setProgress(getHealth() / MAX_HEALTH);
		if (getHealth() < MAX_HEALTH / 2 && !enraged()) {
			entityData.set(ENRAGED, true);
			playSound(SoundEvents.RAVAGER_ROAR, 2.5f, 0.62f);
		}
		if (getTarget() != null && tickCount % 12 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.003)
			playSound(SoundEvents.GRAVEL_STEP, 1.7f, 0.55f);
		if (tickCount >= nextTargetScan) {
			nextTargetScan = tickCount + 15;
			chooseTarget(level);
		}
		LivingEntity target = getTarget();
		if (target == null) {
			if (state() == State.BURROW_MOVE) finishBurrow(level);
			if (state() == State.SPAWN && tickCount - stateStart >= 24) enter(State.IDLE);
			else if (state() != State.IDLE && state() != State.SPAWN) { enter(State.IDLE); getNavigation().stop(); }
			return;
		}
		int elapsed = tickCount - stateStart;
		switch (state()) {
			case SPAWN -> { if (elapsed >= 24) enter(State.ALERT); }
			case IDLE -> { enter(State.ALERT); playSound(SoundEvents.RAVAGER_AMBIENT, 1.5f, 0.7f); }
			case ALERT -> { getNavigation().stop(); if (elapsed >= 9) enter(State.CHASE); }
			case STAGGER -> { if (elapsed >= 12) enter(State.CHASE); }
			case MELEE_SWING -> {
				if (elapsed == 9 && inRange(target, 4)) {
					strike(level, target, MELEE_DAMAGE, false);
					playSound(swingVariant() == 2 ? SoundEvents.STONE_HIT : SoundEvents.PLAYER_ATTACK_STRONG, 1.8f, 0.65f);
				}
				if (elapsed >= 17) enter(State.CHASE);
			}
			case CRACK_TELEGRAPH -> { if (elapsed >= 17) { enter(State.CRACK_EXECUTE); executeCrack(level); } }
			case PILLAR_TELEGRAPH -> { if (elapsed >= 20) { enter(State.PILLAR_EXECUTE); executePillar(level); } }
			case ROCK_TELEGRAPH -> { if (elapsed >= 23) { enter(State.ROCK_EXECUTE); executeRock(level); } }
			case BURROW_TELEGRAPH -> { if (elapsed >= 15) enter(State.BURROW_ENTER); }
			case BURROW_ENTER -> { if (elapsed >= 8) { burrowSafePosition = position(); noPhysics = true; enter(State.BURROW_MOVE); } }
			case BURROW_MOVE -> {
				Vec3 to = target.position().subtract(position());
				Vec3 step = to.horizontalDistanceSqr() > 0.001 ? new Vec3(to.x, 0, to.z).normalize().scale(0.85) : Vec3.ZERO;
				var surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					net.minecraft.core.BlockPos.containing(getX() + step.x, getY(), getZ() + step.z));
				setPos(getX() + step.x, surface.getY(), getZ() + step.z);
				level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.15, getZ(), 8, 0.7, 0, 0.7, 0.04);
				if (elapsed % 6 == 0) playSound(SoundEvents.GRAVEL_STEP, 1.1f, 0.6f);
				if (to.horizontalDistanceSqr() < 5 || elapsed > 35) finishBurrow(level);
			}
			case EMERGE -> { if (elapsed == 7) executeEmerge(level); if (elapsed >= 18) enter(State.CHASE); }
			case CRACK_EXECUTE, PILLAR_EXECUTE, ROCK_EXECUTE -> { if (elapsed >= 13) enter(State.CHASE); }
			case CHASE -> combatChoice(level, target);
			case DEATH -> { }
		}
	}
	private void chooseTarget(ServerLevel level) {
		threat.entrySet().removeIf(e -> !e.getKey().isAlive() || e.getKey().level() != level || tickCount - e.getValue().lastHit > 200);
		LivingEntity best = null;
		double score = -1;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(40),
			e -> e instanceof Player && !e.isSpectator() && e.isAlive() || threat.containsKey(e))) {
			double distance = distanceToSqr(candidate);
			if (distance > 40 * 40 || !hasLineOfSight(candidate) && !threat.containsKey(candidate)) continue;
			Threat record = threat.get(candidate);
			double rating = 50 / (distance + 4) + (record == null ? 0 : record.damage * 2)
				+ (record != null && (distance > 20 || candidate.getY() > getY() + 3) ? 15 : 0);
			if (rating > score) { score = rating; best = candidate; }
		}
		setTarget(best);
	}
	private void combatChoice(ServerLevel level, LivingEntity target) {
		double distance = distanceToSqr(target);
		boolean blocked = !hasLineOfSight(target), high = target.getY() > getY() + 3;
		int nearby = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(6), Player::isAlive).size();
		if (distance < 18 && tickCount >= readyAt[0]) { prepare(State.CRACK_TELEGRAPH, 0, target); return; }
		if ((blocked || high || distance > 100) && tickCount >= readyAt[2]) { prepare(State.ROCK_TELEGRAPH, 2, target); return; }
		if ((nearby >= 3 || blocked || distance > 144) && tickCount >= readyAt[3]) { prepare(State.BURROW_TELEGRAPH, 3, target); return; }
		if (distance < 196 && target.getDeltaMovement().horizontalDistanceSqr() < 0.012 && tickCount >= readyAt[1]) {
			prepare(State.PILLAR_TELEGRAPH, 1, target); return;
		}
		if (distance < 18 && tickCount >= nextMelee) {
				entityData.set(SWING_VARIANT, (swingVariant() + 1) % 3);
			nextMelee = tickCount + (enraged() ? ENRAGED_MELEE_INTERVAL : BASE_MELEE_INTERVAL);
			enter(State.MELEE_SWING);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.7f);
			return;
		}
		getNavigation().moveTo(target, 1.15);
	}
	private void prepare(State state, int index, LivingEntity target) {
		readyAt[index] = tickCount + (index == 3 && enraged() ? 115 : COOLDOWNS[index]);
		attackTarget = target;
		attackPoint = target.position();
		getNavigation().stop();
		enter(state);
		playSound(SoundEvents.RAVAGER_ROAR, 1.5f, 0.85f);
	}
	private boolean inRange(LivingEntity target, double radius) { return target.isAlive() && distanceToSqr(target) <= radius * radius; }
	private void strike(ServerLevel level, LivingEntity target, float damage, boolean knock) {
		if (target.hurtServer(level, damageSources().mobAttack(this), damage) && knock) {
			Vec3 away = target.position().subtract(position()).normalize().scale(1.15);
			target.push(away.x, 0.5, away.z);
		}
	}
	private void executeCrack(ServerLevel level) {
		playSound(SoundEvents.GRAVEL_BREAK, 2.5f, 0.65f);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, attackPoint.x, attackPoint.y, attackPoint.z, 18, 2, 0.1, 2, 0.03);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(attackPoint, attackPoint).inflate(2.5, 1, 2.5),
			e -> e != this && (e instanceof Player || threat.containsKey(e)))) {
			strike(level, entity, SKILL_DAMAGE, false);
			rootedUntil.put(entity, tickCount + 22);
		}
	}
	private void executePillar(ServerLevel level) {
		playSound(SoundEvents.STONE_BREAK, 2.3f, 0.65f);
		for (int y = 0; y < 4; y++) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
			attackPoint.x, attackPoint.y + y * 0.55, attackPoint.z, 15, 0.65, 0.12, 0.65, 0.03);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(attackPoint, attackPoint).inflate(1.5, 2, 1.5),
			e -> e != this && (e instanceof Player || threat.containsKey(e)))) {
			strike(level, entity, SKILL_DAMAGE, false);
			entity.stopUsingItem();
			entity.push(0, 0.9, 0);
		}
	}
	private void executeRock(ServerLevel level) {
		if (attackTarget == null || !attackTarget.isAlive() || distanceToSqr(attackTarget) > 40 * 40) return;
		rockPosition = position().add(0, 3.5, 0);
		Vec3 aim = attackTarget.position().add(0, attackTarget.getBbHeight() * 0.5, 0).subtract(rockPosition);
		rockVelocity = aim.normalize().scale(1.35);
		rockTicks = Math.min(45, (int)Math.ceil(aim.length() / 1.35) + 4);
		playSound(SoundEvents.STONE_BREAK, 1.6f, 0.55f);
	}
	private void updateRock(ServerLevel level) {
		if (rockTicks <= 0) return;
		rockTicks--;
		Vec3 previous = rockPosition;
		rockPosition = rockPosition.add(rockVelocity);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
			rockPosition.x, rockPosition.y, rockPosition.z, 18, 0.34, 0.34, 0.34, 0.01);
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
			new AABB(previous, rockPosition).inflate(0.8), e -> e != this && (e instanceof Player || threat.containsKey(e)))) {
			strike(level, candidate, SKILL_DAMAGE, false);
			rockImpact(level);
			return;
		}
		if (rockTicks == 0 || !level.getBlockState(net.minecraft.core.BlockPos.containing(rockPosition)).isAir()) rockImpact(level);
	}
	private void rockImpact(ServerLevel level) {
		rockTicks = 0;
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
			rockPosition.x, rockPosition.y, rockPosition.z, 35, 0.65, 0.5, 0.65, 0.1);
		playSound(SoundEvents.STONE_BREAK, 2.0f, 0.65f);
	}
	private void executeEmerge(ServerLevel level) {
		playSound(SoundEvents.RAVAGER_ROAR, 2.5f, 0.55f);
		level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 30, 1.3, 0.4, 1.3, 0.1);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2),
			e -> e != this && (e instanceof Player || threat.containsKey(e)))) strike(level, entity, SKILL_DAMAGE, true);
	}
	private void finishBurrow(ServerLevel level) {
		Vec3 center = position();
		boolean found = false;
		for (int radius = 0; radius <= 4 && !found; radius++) {
			for (int dx = -radius; dx <= radius && !found; dx++) for (int dz = -radius; dz <= radius && !found; dz++) {
				var surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					net.minecraft.core.BlockPos.containing(center.x + dx, center.y, center.z + dz));
				Vec3 test = new Vec3(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5);
				if (level.noCollision(this, getBoundingBox().move(test.subtract(position())))) {
					setPos(test); found = true;
				}
			}
		}
		if (!found) setPos(burrowSafePosition);
		noPhysics = false;
		enter(State.EMERGE);
	}
	@Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hitByPlayer) {
		super.dropCustomDeathLoot(level, source, hitByPlayer);
		pendingDeathDrops.add(new ItemStack(DaiGuiContent.HORN));
		pendingDeathDrops.add(new ItemStack(DaiGuiContent.KUN_FRAGMENT, 1 + getRandom().nextInt(2)));
		pendingDeathDrops.add(new ItemStack(DaiGuiContent.EARTH_CORE_CRYSTAL, 2 + getRandom().nextInt(3)));
		int hide = getRandom().nextInt(3);
		if (hide > 0) pendingDeathDrops.add(new ItemStack(DaiGuiContent.THICK_HIDE, hide));
		if (getRandom().nextFloat() < 0.12f) pendingDeathDrops.add(new ItemStack(DaiGuiContent.SKIRT_FRAGMENT));
		if (getRandom().nextFloat() < 0.04f) pendingDeathDrops.add(new ItemStack(DaiGuiContent.CORE));
	}
	@Override public void die(DamageSource source) {
		if (state() == State.DEATH) return;
		noPhysics = false;
		super.die(source);
		enter(State.DEATH);
		getNavigation().stop();
	}
	@Override protected void tickDeath() {
		if (level() instanceof ServerLevel server) {
			if (deathTime % 4 == 0) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
				Blocks.STONE.defaultBlockState()), getX(), getY() + 2.0 - deathTime * 0.08, getZ(),
					14, 1.0, 1.2, 1.0, 0.08);
			if (deathTime == 18) {
				server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
					getX(), getY() + 0.2, getZ(), 90, 1.1, 0.25, 1.1, 0.16);
				playSound(SoundEvents.GRAVEL_BREAK, 2.5f, 0.5f);
				for (ItemStack stack : pendingDeathDrops) spawnAtLocation(server, stack);
				pendingDeathDrops.clear();
			}
		}
		super.tickDeath();
	}
	@Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
	@Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
	@Override protected SoundEvent getDeathSound() { return SoundEvents.STONE_BREAK; }
}
