package com.adventure_long;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import static com.adventure_long.DaiGuiTimings.*;
import com.adventure_long.arena.KunArenaManager;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** One server-owned attack state at a time; no terrain is actually destroyed. */
public final class DaiGuiEntity extends Monster implements GeoEntity {
    private final BossPursuit pursuit = new BossPursuit();

	public static final float MAX_HEALTH = 1000, MELEE_DAMAGE = 20, SKILL_DAMAGE = 14;
	public static final float EMERGE_DAMAGE = 25;
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> STATE_AGE = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> SWING_VARIANT = SynchedEntityData.defineId(DaiGuiEntity.class, EntityDataSerializers.INT);
	public enum State { SPAWN, IDLE, ALERT, CHASE, MELEE_SWING, CRACK_TELEGRAPH, PILLAR_TELEGRAPH,
		ROCK_TELEGRAPH, BURROW_TELEGRAPH, CRACK_EXECUTE, PILLAR_EXECUTE, ROCK_EXECUTE,
		BURROW_ENTER, BURROW_MOVE, EMERGE, STAGGER, DEATH, ENRAGE }
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private static final int[] COOLDOWNS = {75, 90, 56, 135};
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
	private float attackYaw;
	private boolean enragePending;
	private int comboStep;
	private boolean freshSpawn = true;
	private UUID arenaId, encounterId;
	public UUID arenaId() { return arenaId; }
	public UUID encounterId() { return encounterId; }
	public void setSummonSource(UUID arena,UUID encounter) {
		arenaId=arena;encounterId=encounter;
		setPersistenceRequired();
	}
	@Override protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.store("KunPendingDrops",ItemStack.CODEC.listOf(),pendingDeathDrops);
		if(arenaId!=null) {
			out.putString("KunArena",arenaId.toString());out.putString("KunEncounter",encounterId.toString());
		}
	}
	@Override protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(BossPursuit.RANGE);
		freshSpawn=false;
		pendingDeathDrops.clear();pendingDeathDrops.addAll(in.read("KunPendingDrops",ItemStack.CODEC.listOf()).orElse(List.of()));
		arenaId=null;encounterId=null;
		// Legacy KunArena/KunEncounter identify the summoning transaction, never movement bounds.
		try {
			String source=in.getStringOr("KunArena","");
			if(!source.isEmpty()){arenaId=UUID.fromString(source);encounterId=UUID.fromString(in.getStringOr("KunEncounter",""));}
		} catch(IllegalArgumentException ignored){arenaId=null;encounterId=null;}
		// Reload into a neutral pose, never replay an interrupted attack or its damage event.
		enter(isDeadOrDying()?State.DEATH:State.IDLE);
		if(isDeadOrDying())entityData.set(STATE_AGE,level().getGameTime()-deathTime);
	}

	public DaiGuiEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		xpReward = 150;
	}
	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH)
			.add(Attributes.ATTACK_DAMAGE, MELEE_DAMAGE).add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.FOLLOW_RANGE, BossPursuit.RANGE);
	}
	@Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STATE, State.SPAWN.ordinal()).define(STATE_AGE, 0L).define(ENRAGED, false).define(SWING_VARIANT, 0);
	}
	public State state() { return State.values()[Math.min(State.values().length - 1, entityData.get(STATE))]; }
	public int stateAge() { return (int)Math.max(0, Math.min(Integer.MAX_VALUE, level().getGameTime() - entityData.get(STATE_AGE))); }
	public boolean enraged() { return entityData.get(ENRAGED); }
	public int swingVariant() { return entityData.get(SWING_VARIANT); }
	private void enter(State state) {
		attackYaw = getYRot();
		entityData.set(STATE, state.ordinal());
		entityData.set(STATE_AGE, level().getGameTime());
		stateStart = tickCount;
		if(!level().isClientSide()){
			if(state==State.ALERT)playSound(DaiGuiSounds.ALERT,1.0f,1);
			else if(state==State.STAGGER)playSound(DaiGuiSounds.STAGGER,.65f,1);
			else if(state==State.BURROW_ENTER)playSound(DaiGuiSounds.BURROW_ENTER,1.1f,1);
		}
		if (state != State.IDLE && state != State.CHASE && state != State.BURROW_MOVE) {
			getNavigation().stop();
			setDeltaMovement(0, getDeltaMovement().y, 0);
		}
	}
	@Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }
	@Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new DaiGuiAnimationController());
		RawAnimation look = RawAnimation.begin().thenLoop("animation.dai_gui.look");
		controllers.add(new AnimationController<DaiGuiEntity>("look", 3,
			test -> test.animatable().lookWeight(test.renderState().getPartialTick()) > 0
				? test.setAndContinue(look) : com.geckolib.animation.object.PlayState.STOP).additiveAnimations());
	}
	public boolean hasActionAnimation() { return state() != State.IDLE && state() != State.CHASE && state() != State.BURROW_MOVE; }
	public int animationAge() {
		return stateAge() + switch (state()) {
			case CRACK_EXECUTE -> CRACK_WINDUP;
			case PILLAR_EXECUTE -> PILLAR_WINDUP;
			case ROCK_EXECUTE -> ROCK_WINDUP;
			case BURROW_ENTER -> BURROW_WINDUP;
			default -> 0;
		};
	}
	public String animationName(boolean moving) {
		return switch (state()) {
			case SPAWN -> "spawn";
			case ALERT -> "alert";
			case MELEE_SWING -> switch (swingVariant()) { case 0 -> "melee_right"; case 1 -> "melee_left"; default -> "melee_horn"; };
			case CRACK_TELEGRAPH, CRACK_EXECUTE -> "crack";
			case PILLAR_TELEGRAPH, PILLAR_EXECUTE -> "pillar";
			case ROCK_TELEGRAPH, ROCK_EXECUTE -> "rock";
			case BURROW_TELEGRAPH, BURROW_ENTER -> "burrow";
			case BURROW_MOVE -> "burrow_move";
			case EMERGE -> "emerge";
			case STAGGER -> "stagger";
			case DEATH -> "death";
			case ENRAGE -> "enrage";
			default -> moving ? "walk" : "idle";
		};
	}
	/** Look is faded out before each strike, so the attack direction remains readable. */
	public float lookWeight(float partialTick) {
		float age = stateAge() + partialTick;
		return switch (state()) {
			case IDLE, CHASE, ALERT -> 1;
			case MELEE_SWING -> Mth.clamp((meleeHit() - 3 - age) / 3f, 0, 1);
			case CRACK_TELEGRAPH, PILLAR_TELEGRAPH, ROCK_TELEGRAPH -> Mth.clamp((windupLength() - 5 - age) / 4f, 0, 1);
			default -> 0;
		};
	}
	@Override protected void registerGoals() {
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.65) {
			@Override public boolean canUse() { return DaiGuiEntity.this.getTarget() == null && super.canUse(); }
			@Override public boolean canContinueToUse() {
				return DaiGuiEntity.this.getTarget() == null && super.canContinueToUse();
			}
		});
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 18) {
			@Override public boolean canUse() { return state() == State.IDLE && super.canUse(); }
			@Override public boolean canContinueToUse() { return state() == State.IDLE && super.canContinueToUse(); }
		});
		goalSelector.addGoal(9, new RandomLookAroundGoal(this) {
			@Override public boolean canUse() { return state() == State.IDLE && super.canUse(); }
			@Override public boolean canContinueToUse() { return state() == State.IDLE && super.canContinueToUse(); }
		});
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
		if (tickCount == 1 && freshSpawn) {
			enter(State.SPAWN);
			level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 18, 0.7, 0.1, 0.7, 0.04);
			playSound(DaiGuiSounds.SPAWN,1.2f,1);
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
		if (getHealth() < MAX_HEALTH / 2 && !enraged()) enragePending = true;
		if ((state()==State.IDLE||state()==State.CHASE)&&onGround()&&tickCount%12==0&&getDeltaMovement().horizontalDistanceSqr()>.003)
			playSound(DaiGuiSounds.STEP,.8f,.94f+getRandom().nextFloat()*.12f);
		if (tickCount >= nextTargetScan) {
			nextTargetScan = tickCount + 15;
			chooseTarget(level);
		}
		LivingEntity target = getTarget();
		if (enragePending && (state() == State.CHASE || state() == State.IDLE)) {
			enragePending = false;
			entityData.set(ENRAGED, true);
			enter(State.ENRAGE);
			playSound(DaiGuiSounds.ENRAGE,1.35f,1);
		}
		int elapsed = tickCount - stateStart;
		if (state() != State.IDLE && state() != State.CHASE && state() != State.BURROW_MOVE) {
			getNavigation().stop();
			Vec3 motion = getDeltaMovement();
			setDeltaMovement(motion.x * 0.45, motion.y, motion.z * 0.45);
			updateAttackFacing(target, elapsed);
		}
		switch (state()) {
			case SPAWN -> { if (elapsed >= SPAWN_LENGTH) enter(target == null ? State.IDLE : State.ALERT); }
			case IDLE -> { if (target != null) enter(State.ALERT); }
			case ALERT -> { if (elapsed >= ALERT_LENGTH) finishAction(); }
			case STAGGER -> { if (elapsed >= STAGGER_LENGTH) finishAction(); }
			case ENRAGE -> { if (elapsed == 16) {groundImpact(level,1.8);playSound(DaiGuiSounds.STOMP,1.2f,1);} if (elapsed >= ENRAGE_LENGTH) finishAction(); }
			case MELEE_SWING -> tickMelee(level, target, elapsed);
			case CRACK_TELEGRAPH -> { telegraph(level, elapsed); if (elapsed >= CRACK_WINDUP) enter(State.CRACK_EXECUTE); }
			case PILLAR_TELEGRAPH -> { telegraph(level, elapsed); if (elapsed >= PILLAR_WINDUP) enter(State.PILLAR_EXECUTE); }
			case ROCK_TELEGRAPH -> { if (elapsed % 4 == 0) heldRock(level); if (elapsed >= ROCK_WINDUP) enter(State.ROCK_EXECUTE); }
			case BURROW_TELEGRAPH -> { if (elapsed >= BURROW_WINDUP) enter(State.BURROW_ENTER); }
			case BURROW_ENTER -> {
				if (elapsed % 3 == 0) groundImpact(level, 1.3);
				if (elapsed >= BURROW_ENTER_LENGTH) { burrowSafePosition = position(); noPhysics = true; enter(State.BURROW_MOVE); }
			}
			case BURROW_MOVE -> {
				if (target == null) { finishBurrow(level); break; }
				Vec3 to = target.position().subtract(position());
				Vec3 step = to.horizontalDistanceSqr() > 0.001 ? new Vec3(to.x, 0, to.z).normalize().scale(0.85) : Vec3.ZERO;
				var surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					net.minecraft.core.BlockPos.containing(getX() + step.x, getY(), getZ() + step.z));
				setPos(getX() + step.x, surface.getY(), getZ() + step.z);
				level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.15, getZ(), 8, 0.7, 0, 0.7, 0.04);
				if (elapsed%10==0)playSound(DaiGuiSounds.BURROW_MOVE,.72f,.96f+getRandom().nextFloat()*.08f);
				if (to.horizontalDistanceSqr() < 5 || elapsed > 35) finishBurrow(level);
			}
			case EMERGE -> { if (elapsed == EMERGE_HIT) executeEmerge(level); if (elapsed >= EMERGE_LENGTH) finishAction(); }
			case CRACK_EXECUTE -> {
				if (elapsed == CRACK_HIT - CRACK_WINDUP) { executeCrack(level); groundImpact(level, 2); }
				if (elapsed >= CRACK_LENGTH - CRACK_WINDUP) finishAction();
			}
			case PILLAR_EXECUTE -> {
				if (elapsed == PILLAR_HIT - PILLAR_WINDUP) executePillar(level);
				if (elapsed >= PILLAR_LENGTH - PILLAR_WINDUP) finishAction();
			}
			case ROCK_EXECUTE -> {
				if (elapsed < ROCK_HIT - ROCK_WINDUP && elapsed % 2 == 0) heldRock(level);
				if (elapsed == ROCK_HIT - ROCK_WINDUP) executeRock(level);
				if (elapsed >= ROCK_LENGTH - ROCK_WINDUP) finishAction();
			}
			case CHASE -> { if (target == null) { enter(State.IDLE); getNavigation().stop(); } else combatChoice(level, target); }
			case DEATH -> { }
		}
	}
	private void finishAction() {
		comboStep = 0;
		enter(getTarget() == null ? State.IDLE : State.CHASE);
	}
	private int meleeHit() { return switch (swingVariant()) { case 0 -> RIGHT_HIT; case 1 -> LEFT_HIT; default -> HORN_HIT; }; }
	private int meleeLength() { return switch (swingVariant()) { case 0 -> RIGHT_LENGTH; case 1 -> LEFT_LENGTH; default -> HORN_LENGTH; }; }
	private int windupLength() { return switch (state()) { case CRACK_TELEGRAPH -> CRACK_WINDUP; case PILLAR_TELEGRAPH -> PILLAR_WINDUP; case ROCK_TELEGRAPH -> ROCK_WINDUP; default -> 0; }; }
	private void updateAttackFacing(LivingEntity target, int elapsed) {
		boolean tracking = state() == State.ALERT || state() == State.MELEE_SWING && elapsed < meleeHit() - 4
			|| telegraphing() && elapsed < windupLength() - 5;
		if (tracking && target != null) {
			Vec3 to = target.position().subtract(position());
			float wanted = (float)(Math.atan2(to.z, to.x) * 180 / Math.PI) - 90;
			attackYaw = Mth.approachDegrees(getYRot(), wanted, 12);
			getLookControl().setLookAt(target, 20, 15);
			// Ground-targeted skills show their final location before the strike.
			if (telegraphing()) attackPoint = target.position();
		}
		setYRot(attackYaw);
		yBodyRot = attackYaw;
		if (!tracking) setYHeadRot(attackYaw);
	}
	private void startMelee(int variant, LivingEntity target) {
		entityData.set(SWING_VARIANT, variant);
		attackTarget = target;
		attackYaw = getYRot();
		enter(State.MELEE_SWING);
	}
	private void tickMelee(ServerLevel level, LivingEntity target, int elapsed) {
		int hit = meleeHit();
		if (elapsed == hit - 2) {
			double radians = Math.toRadians(attackYaw);
			setDeltaMovement(-Math.sin(radians) * 0.38, getDeltaMovement().y, Math.cos(radians) * 0.38);
			playSound(DaiGuiSounds.SWING,.8f,swingVariant()==2?.9f:1);
		}
		if (elapsed == hit) {
			if (target != null && inRange(target, 4) && hasLineOfSight(target)) {
				Vec3 to = target.position().subtract(position());
				double yaw = Math.toRadians(attackYaw);
				Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
				Vec3 flat = new Vec3(to.x, 0, to.z).normalize();
				if (flat.dot(forward) > 0.15 || to.horizontalDistanceSqr() < 0.3) strike(level, target, MELEE_DAMAGE, swingVariant() == 2);
			}
			playSound(swingVariant()==2?DaiGuiSounds.HORN_HIT:DaiGuiSounds.MELEE_HIT,1.1f,1);
		}
		int chain = swingVariant() == 0 ? RIGHT_CHAIN : LEFT_CHAIN;
		if (swingVariant() < 2 && elapsed == chain && target != null && inRange(target, 5)
				&& hasLineOfSight(target) && !enragePending && comboStep < (enraged() ? 2 : 1)) {
			comboStep++;
			if (swingVariant() == 1 && readyAt[0] <= tickCount && enraged()) {
				prepare(State.CRACK_TELEGRAPH, 0, target);
			} else startMelee(swingVariant() + 1, target);
			return;
		}
		if (elapsed >= meleeLength()) {
			nextMelee = tickCount + (enraged() ? 5 : 10);
			finishAction();
		}
	}
	private void telegraph(ServerLevel level, int elapsed) {
		if (elapsed % 3 != 0) return;
		for (int i = 0; i < 12; i++) {
			double a = i * Math.PI / 6, r = state() == State.CRACK_TELEGRAPH ? 2.5 : 1.5;
			level.sendParticles(ParticleTypes.SMOKE, attackPoint.x + Math.cos(a)*r, attackPoint.y + 0.1,
				attackPoint.z + Math.sin(a)*r, 1, 0, 0.02, 0, 0);
		}
	}
	private void heldRock(ServerLevel level) {
		Vec3 hand = throwingHand();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
			hand.x, hand.y, hand.z, 6, 0.2, 0.2, 0.2, 0);
	}
	private Vec3 throwingHand() {
		double a = Math.toRadians(attackYaw);
		return position().add(-Math.sin(a)*0.5 + Math.cos(a)*1.2, 3.7, Math.cos(a)*0.5 + Math.sin(a)*1.2);
	}
	private void groundImpact(ServerLevel level, double radius) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
			getX(), getY()+0.1, getZ(), 24, radius, 0.15, radius, 0.08);
	}
	private void chooseTarget(ServerLevel level) {
		threat.entrySet().removeIf(e -> !e.getKey().isAlive() || e.getKey().level() != level || tickCount - e.getValue().lastHit > 200);
		LivingEntity best = null;
		double score = -1;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(BossPursuit.RANGE),
			e -> e.isAlive() && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : threat.containsKey(e)))) {
			double distance = distanceToSqr(candidate);
			if (distance > BossPursuit.RANGE * BossPursuit.RANGE) continue;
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
        if (blocked || distance > 24*24) { pursuit.move(this,target.position(),1.15); return; }
		int nearby = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(6), Player::isAlive).size();
		if (distance < 18 && tickCount >= readyAt[0]) { prepare(State.CRACK_TELEGRAPH, 0, target); return; }
		if ((blocked || high || distance > 100) && tickCount >= readyAt[2]) { prepare(State.ROCK_TELEGRAPH, 2, target); return; }
		if ((nearby >= 3 || blocked || distance > 144) && tickCount >= readyAt[3]) { prepare(State.BURROW_TELEGRAPH, 3, target); return; }
		if (distance < 196 && target.getDeltaMovement().horizontalDistanceSqr() < 0.012 && tickCount >= readyAt[1]) {
			prepare(State.PILLAR_TELEGRAPH, 1, target); return;
		}
		if (distance < 18 && tickCount >= nextMelee) {
			comboStep = 0;
			startMelee(getRandom().nextFloat() < 0.25f ? 2 : 0, target);
			return;
		}
		getLookControl().setLookAt(target, 20, 15);
		pursuit.move(this,target.position(),1.15);
	}
	private void prepare(State state, int index, LivingEntity target) {
		readyAt[index] = tickCount + (index == 3 && enraged() ? 86 : COOLDOWNS[index]);
		attackTarget = target;
		attackPoint = target.position();
		getNavigation().stop();
		enter(state);
		playSound(switch(state){
			case CRACK_TELEGRAPH->DaiGuiSounds.CRACK_CHARGE;case PILLAR_TELEGRAPH->DaiGuiSounds.PILLAR_CHARGE;
			case ROCK_TELEGRAPH->DaiGuiSounds.ROCK_LIFT;default->DaiGuiSounds.BURROW_CHARGE;},.9f,1);
	}
	private boolean inRange(LivingEntity target, double radius) { return target.isAlive() && distanceToSqr(target) <= radius * radius; }
	private void strike(ServerLevel level, LivingEntity target, float damage, boolean knock) {
		if (target.hurtServer(level, damageSources().mobAttack(this), damage) && knock) {
			Vec3 away = target.position().subtract(position()).normalize().scale(1.15);
			target.push(away.x, 0.5, away.z);
		}
	}
	private void executeCrack(ServerLevel level) {
		soundAt(level,DaiGuiSounds.CRACK,attackPoint,1.3f);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, attackPoint.x, attackPoint.y, attackPoint.z, 18, 2, 0.1, 2, 0.03);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(attackPoint, attackPoint).inflate(2.5, 1, 2.5),
			e -> e != this && (e instanceof Player || threat.containsKey(e)))) {
			strike(level, entity, SKILL_DAMAGE, false);
			rootedUntil.put(entity, tickCount + 22);
		}
	}
	private void executePillar(ServerLevel level) {
		soundAt(level,DaiGuiSounds.PILLAR,attackPoint,1.25f);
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
		rockPosition = throwingHand();
		Vec3 aim = attackPoint.add(0, attackTarget.getBbHeight() * 0.5, 0).subtract(rockPosition);
		rockVelocity = aim.normalize().scale(1.35);
		rockTicks = Math.min(45, (int)Math.ceil(aim.length() / 1.35) + 4);
		soundAt(level,DaiGuiSounds.ROCK_THROW,rockPosition,1.05f);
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
		soundAt(level,DaiGuiSounds.ROCK_IMPACT,rockPosition,1.25f);
	}
	private void executeEmerge(ServerLevel level) {
		playSound(DaiGuiSounds.EMERGE,1.3f,1);
		level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 30, 1.3, 0.4, 1.3, 0.1);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2),
			e -> e != this && (e instanceof Player || threat.containsKey(e)))) strike(level, entity, EMERGE_DAMAGE, true);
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
		++deathTime;
		if (level() instanceof ServerLevel server) {
			if (deathTime % 4 == 0) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
				Blocks.STONE.defaultBlockState()), getX(), getY() + 2.0 - deathTime * 0.08, getZ(),
					14, 1.0, 1.2, 1.0, 0.08);
			if (deathTime == DEATH_IMPACT) {
				server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
					getX(), getY() + 0.2, getZ(), 90, 1.1, 0.25, 1.1, 0.16);
				playSound(DaiGuiSounds.DEATH_IMPACT,1.3f,1);
				for (ItemStack stack : pendingDeathDrops) spawnAtLocation(server, stack);
				pendingDeathDrops.clear();
			}
			if (deathTime >= DEATH_LENGTH && !isRemoved()) {
				KunArenaManager.deathFinished(server,this);
				server.broadcastEntityEvent(this, (byte)60);
				remove(RemovalReason.KILLED);
			}
		}
	}
	private void soundAt(ServerLevel level,SoundEvent sound,Vec3 pos,float volume){level.playSound(null,pos.x,pos.y,pos.z,sound,getSoundSource(),volume,1);}
	@Override protected void playStepSound(BlockPos pos,net.minecraft.world.level.block.state.BlockState block){}
	@Override public int getAmbientSoundInterval(){return 240;}
	@Override protected SoundEvent getAmbientSound() { return state()==State.IDLE&&getTarget()==null?DaiGuiSounds.AMBIENT:null; }
	@Override protected SoundEvent getHurtSound(DamageSource source) { return DaiGuiSounds.HURT; }
	@Override protected SoundEvent getDeathSound() { return DaiGuiSounds.DEATH; }
}
