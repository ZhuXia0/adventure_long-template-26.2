package com.adventure_long;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HsiWuEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Boolean> TAIL_SEVERED =
            SynchedEntityData.defineId(HsiWuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double RANGE = 56;
    private static final float MAX_HEALTH = 360;
    private static final int CARRY_TICKS = 40;
    private static final RawAnimation FLIGHT = RawAnimation.begin().thenLoop("animation.hsi_wu.flight");
    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("animation.hsi_wu.hover");
    private enum Flight { CIRCLE, AIM_DIVE, DIVE, CLIMB, AIM_THROW, AIM_GRAB, GRAB, CARRY }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ServerBossEvent bossBar = createBossBar();
    private final Set<UUID> diveHits = new HashSet<>();
    private Flight flight = Flight.CIRCLE;
    private BlockPos home;
    private int actionTicks;
    private int attackDelay = 25;
    private boolean throwNext;
    private boolean grabNext = true;
    private Vec3 diveEnd = Vec3.ZERO;
    private Vec3 carryDirection = Vec3.ZERO;
    private Vec3 carryEnd = Vec3.ZERO;
    private Vec3 lastPosition;
    private Vec3 stuckStart;
    private int stuckTicks;
    private Vec3 escapeDestination;
    private int escapeTicks;
    private int tailFallTicks;

    public HsiWuEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        xpReward = 90;
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.FOLLOW_RANGE, RANGE).add(Attributes.ATTACK_DAMAGE, 18);
    }

    void setHome(BlockPos position) { home = position.immutable(); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TAIL_SEVERED, false);
    }

    public boolean tailSevered() { return entityData.get(TAIL_SEVERED); }

    private ServerBossEvent createBossBar() {
        return new ServerBossEvent(getUUID(), getDisplayName(),
                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    }

    void severTail(ServerLevel level) {
        if (tailSevered()) return;
        entityData.set(TAIL_SEVERED, true);
        spawnAtLocation(level, HsiWuContent.SEVERED_TAIL);
        setNoGravity(false);
        resetFallDistance();
        tailFallTicks = 24;
        setDeltaMovement(getDeltaMovement().multiply(1.0 / 3, 0, 1.0 / 3));
        escapeTicks = 0;
        ejectPassengers();
        begin(Flight.CLIMB);
        playSound(SoundEvents.PHANTOM_HURT, 1.4f, .8f);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!tailSevered() && (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.getDirectEntity() instanceof Projectile || source.is(PigAbility.LASER)
                || source.is(PigAbility.PIERCING_LASER) || source.is(DragonAbility.BLAST))) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return tailSevered() && super.causeFallDamage(distance, multiplier, source);
    }
    @Override protected void registerGoals() {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<HsiWuEntity>("wings", 4, test -> {
            double speed = test.animatable().getDeltaMovement().horizontalDistanceSqr();
            return test.setAndContinue(speed > .12 ? FLIGHT : HOVER);
        }));
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        if (home == null) home = blockPosition();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            HsiWuSummoning.finish(level, home, getUUID(), 0);
            discard();
            return;
        }
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (flight == Flight.CARRY) {
            carryPlayer(level);
            return;
        }
        if (isVehicle()) ejectPassengers();
        if (tailFallTicks > 0) {
            tailFallTicks = onGround() ? 0 : tailFallTicks - 1;
            return;
        }
        if (tickCount % 10 == 1) selectTarget(level);
        LivingEntity target = getTarget();
        if (!validTarget(target) || position().distanceToSqr(Vec3.atCenterOf(home)) > RANGE * RANGE) {
            setTarget(null);
            target = null;
            flight = Flight.CIRCLE;
        }
        Vec3 positionBeforeFlight = position();
        Vec3 previousPosition = lastPosition;
        lastPosition = positionBeforeFlight;
        if (escapeTicks > 0) {
            escapeTicks--;
            steer(escapeDestination, 1.05);
            return;
        }
        if (escapeObstruction(level)) return;
        actionTicks++;
        if (attackDelay > 0) attackDelay--;
        Vec3 center = target == null ? Vec3.atCenterOf(home) : target.position();
        switch (flight) {
            case CIRCLE -> {
                double angle = tickCount * .067;
                steer(center.add(Math.cos(angle) * 12, 9 + Math.sin(angle * 2) * 2, Math.sin(angle) * 12), .60);
                if (target != null && attackDelay == 0 && distanceToSqr(target) < 32 * 32 && hasLineOfSight(target)) {
                    if (grabNext && target instanceof Player && getHealth() <= getMaxHealth() / 2) {
                        grabNext = false;
                        begin(Flight.AIM_GRAB);
                    } else {
                        begin(throwNext ? Flight.AIM_THROW : Flight.AIM_DIVE);
                        if (throwNext) grabNext = true;
                        throwNext = !throwNext;
                    }
                    playSound(SoundEvents.PHANTOM_SWOOP, 1.4f, .83f);
                }
            }
            case AIM_DIVE, AIM_GRAB -> {
                Vec3 away = position().subtract(center).multiply(1, 0, 1).normalize();
                steer(center.add(away.x * 11, 8, away.z * 11), .48);
                if (actionTicks >= 15) {
                    Vec3 hit = target.getBoundingBox().getCenter();
                    Vec3 through = hit.subtract(position()).multiply(1, 0, 1).normalize();
                    diveEnd = hit.subtract(0, getBbHeight() * .5, 0).add(through.scale(6));
                    diveHits.clear();
                    begin(flight == Flight.AIM_GRAB ? Flight.GRAB : Flight.DIVE);
                }
            }
            case DIVE, GRAB -> {
                if (previousPosition != null) strikeAcross(level, previousPosition);
                if (flight == Flight.CARRY) return;
                if (actionTicks % 2 == 0) trail(level);
                if (actionTicks >= (tailSevered() ? 66 : 22) || position().distanceToSqr(diveEnd) < 2 || horizontalCollision || verticalCollision) {
                    begin(Flight.CLIMB);
                } else {
                    steer(diveEnd, 1.65);
                }
            }
            case CLIMB -> {
                Vec3 forward = getDeltaMovement().multiply(1, 0, 1).normalize();
                steer(position().add(forward.scale(8)).add(0, 9, 0), .93);
                if (actionTicks >= 14) {
                    attackDelay = getHealth() <= MAX_HEALTH / 2 ? 14 : 25;
                    begin(Flight.CIRCLE);
                }
            }
            case AIM_THROW -> {
                Vec3 away = position().subtract(center).multiply(1, 0, 1).normalize();
                steer(center.add(away.x * 14, 9, away.z * 14), .42);
                if (actionTicks == 14 || actionTicks == 23 && getHealth() <= MAX_HEALTH / 2) {
                    if (hasLineOfSight(target)) throwTrident(level, target);
                }
                if (actionTicks >= 27) begin(Flight.CLIMB);
            }
            case CARRY -> { }
        }
    }

    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, .15 * scale, 0);
    }

    private void carryPlayer(ServerLevel level) {
        if (!(getFirstPassenger() instanceof Player player) || !player.isAlive()
                || player.isCreative() || player.isSpectator()) {
            ejectPassengers();
            begin(Flight.CLIMB);
            return;
        }
        if (++actionTicks >= CARRY_TICKS) {
            player.stopRiding();
            player.resetFallDistance();
            player.setDeltaMovement(carryDirection.scale(1.1).add(0, -.35, 0));
            player.hurtMarked = true;
            playSound(SoundEvents.PHANTOM_SWOOP, 1.2f, 1.1f);
            begin(Flight.CLIMB);
            return;
        }
        steer(carryEnd, 1.06);
        if (actionTicks % 2 == 0) trail(level);
    }

    private void selectTarget(ServerLevel level) {
        if (validTarget(getTarget())) return;
        Player closest = null;
        double best = RANGE * RANGE;
        for (ServerPlayer player : level.players()) {
            double distance = distanceToSqr(player);
            if (validTarget(player) && distance < best) {
                closest = player;
                best = distance;
            }
        }
        setTarget(closest);
    }

    private boolean validTarget(LivingEntity target) {
        return target != null && target.isAlive() && target.level() == level()
                && (!(target instanceof Player player) || !player.isSpectator() && !player.isCreative())
                && target.distanceToSqr(Vec3.atCenterOf(home)) <= RANGE * RANGE;
    }

    private void begin(Flight phase) {
        flight = phase;
        actionTicks = 0;
    }

    private void steer(Vec3 destination, double speed) {
        speed *= tailSevered() ? 1.0 / 3 : 1;
        double y = Mth.clamp(destination.y, level().getMinY() + 3, level().getMaxY() - 4);
        Vec3 wish = new Vec3(destination.x, y, destination.z).subtract(position());
        Vec3 velocity = getDeltaMovement().lerp(wish.normalize().scale(Math.min(speed, wish.length())), .35);
        setDeltaMovement(velocity);
        if (velocity.horizontalDistanceSqr() > .001) {
            float yaw = (float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z));
            setYRot(Mth.approachDegrees(getYRot(), yaw, 22));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
        }
    }

    private void strikeAcross(ServerLevel level, Vec3 previousPosition) {
        Vec3 from = previousPosition.add(0, getBbHeight() * .5, 0);
        Vec3 to = getBoundingBox().getCenter();
        boolean grab = flight == Flight.GRAB;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(2.3),
                entity -> entity != this && (entity instanceof Player || !grab && entity == getTarget()) && validTarget(entity))) {
            if (victim.getBoundingBox().inflate(1.15).clip(from, to).isEmpty()
                    && !victim.getBoundingBox().inflate(1.15).contains(to)) continue;
            if (hasLineOfSight(victim) && diveHits.add(victim.getUUID())
                    && victim.hurtServer(level, damageSources().mobAttack(this), grab ? 10 : 18)) {
                Vec3 direction = to.subtract(from).multiply(1, 0, 1).normalize();
                if (grab && !victim.isPassenger() && victim.startRiding(this, true, true)) {
                    carryDirection = position().subtract(Vec3.atCenterOf(home)).multiply(1, 0, 1).normalize();
                    if (carryDirection.lengthSqr() == 0) carryDirection = direction;
                    carryEnd = position().add(carryDirection.scale(32)).add(0, 23, 0);
                    begin(Flight.CARRY);
                    steer(carryEnd, 1.06);
                    return;
                }
                victim.push(direction.x * .58, .18, direction.z * .58);
            }
        }
    }

    private void throwTrident(ServerLevel level, LivingEntity target) {
        var trident = new ThrownTrident(level, this, new ItemStack(Items.TRIDENT));
        trident.pickup = AbstractArrow.Pickup.DISALLOWED;
        Vec3 aim = target.getBoundingBox().getCenter().add(target.getDeltaMovement().scale(4))
                .subtract(trident.position());
        trident.shoot(aim.x, aim.y + aim.horizontalDistance() * .07, aim.z, 2.35f, .65f);
        if (level.addFreshEntity(trident)) playSound(SoundEvents.TRIDENT_THROW.value(), 1.35f, .82f);
    }

    private void trail(ServerLevel level) {
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.1, getZ(), 4, .7, .16, .7, .035);
    }

    private boolean escapeObstruction(ServerLevel level) {
        if (stuckStart == null || position().distanceToSqr(stuckStart) > 4) {
            stuckStart = position();
            stuckTicks = 0;
        }
        if (++stuckTicks < 40) return false;
        stuckStart = position();
        stuckTicks = 0;
        begin(Flight.CLIMB);
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) breakOverhead(level);
        escapeDestination = position().add(0, 8, 0);
        escapeTicks = 14;
        setDeltaMovement(new Vec3(0, tailSevered() ? .7 / 3 : .7, 0));
        return true;
    }

    void breakOverhead(ServerLevel level) {
        AABB body = getBoundingBox().deflate(.01);
        BlockPos first = BlockPos.containing(body.minX, body.maxY, body.minZ);
        BlockPos last = BlockPos.containing(body.maxX, body.maxY + 4, body.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (!level.hasChunkAt(pos)) continue;
            var block = level.getBlockState(pos);
            if (block.isAir() || block.getCollisionShape(level, pos).isEmpty() || block.getDestroySpeed(level, pos) < 0
                    || block.is(BlockTags.WITHER_IMMUNE) || block.is(ZhenQianStoneContent.QIAN_STONE)
                    || level.getBlockEntity(pos) != null || !block.getFluidState().isEmpty()) continue;
            if (level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL))
                level.levelEvent(2001, pos, Block.getId(block));
        }
    }

    @Override public void die(DamageSource source) {
        ejectPassengers();
        super.die(source);
        bossBar.setProgress(0);
        setDeltaMovement(Vec3.ZERO);
        if (home != null && level() instanceof ServerLevel server)
            HsiWuSummoning.finish(server, home, getUUID(), HsiWuSummoning.COOLDOWN);
    }

    @Override public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED && home != null && level() instanceof ServerLevel server)
            HsiWuSummoning.finish(server, home, getUUID(), 0);
        super.remove(reason);
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (home != null) output.store("QianHome", BlockPos.CODEC, home);
        output.putBoolean("TailSevered", tailSevered());
        output.putInt("TailFallTicks", tailFallTicks);
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        // The entity UUID is restored after construction and identifies its cyan bar on the client.
        if (!bossBar.getId().equals(getUUID())) bossBar = createBossBar();
        home = input.read("QianHome", BlockPos.CODEC).orElse(null);
        entityData.set(TAIL_SEVERED, input.getBooleanOr("TailSevered", false));
        tailFallTicks = input.getIntOr("TailFallTicks", 0);
        setNoGravity(!tailSevered());
    }
}
