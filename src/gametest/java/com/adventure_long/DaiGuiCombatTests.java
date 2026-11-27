package com.adventure_long;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import java.lang.reflect.Method;

/** Real server tests for strike timing, interrupted actions and death removal. */
public final class DaiGuiCombatTests {
    private static void call(DaiGuiEntity boss, String name, Class<?>[] types, Object... args) {
        try {
            Method method = DaiGuiEntity.class.getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(boss, args);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    private static void enter(DaiGuiEntity boss, DaiGuiEntity.State state) {
        call(boss, "enter", new Class<?>[]{DaiGuiEntity.State.class}, state);
    }
    private static DaiGuiEntity boss(GameTestHelper test) {
        var boss = DaiGuiContent.DAI_GUI.create(test.getLevel(), EntitySpawnReason.COMMAND);
        boss.setPos(test.absoluteVec(new net.minecraft.world.phys.Vec3(3, 2, 3)));
        boss.setNoAi(true);
        boss.setNoGravity(true);
        boss.tickCount = 10; // Skip initial spawn setup; the tested action is installed below.
        test.getLevel().addFreshEntity(boss);
        return boss;
    }
    private static IronGolem target(GameTestHelper test, DaiGuiEntity boss) {
        var target = EntityTypes.IRON_GOLEM.create(test.getLevel(), EntitySpawnReason.COMMAND);
        target.setPos(boss.position().add(0, 0, 3));
        target.setNoAi(true);
        target.setNoGravity(true);
        test.getLevel().addFreshEntity(target);
        boss.hurtServer(test.getLevel(), boss.damageSources().mobAttack(target), 0.01f);
        boss.setTarget(target);
        return target;
    }
    private static void pulse(GameTestHelper test, DaiGuiEntity boss) {
        test.onEachTick(() -> {
            if (boss.isAlive()) call(boss, "customServerAiStep", new Class<?>[]{ServerLevel.class}, test.getLevel());
        });
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    @GameTest(maxTicks=90, skyAccess=true)
    public void meleeCommitsToDirectionAndChains(GameTestHelper test) {
        var boss = boss(test);
        var target = target(test, boss);
        call(boss, "startMelee", new Class<?>[]{int.class, net.minecraft.world.entity.LivingEntity.class}, 0, target);
        pulse(test, boss);
        float initial = target.getHealth();
        test.runAtTickTime(9, () -> check(target.getHealth() == initial, "Melee damaged before its strike keyframe"));
        test.runAtTickTime(16, () -> check(target.getHealth() < initial, "Melee never hit at its strike keyframe"));
        test.runAtTickTime(26, () -> check(boss.state() == DaiGuiEntity.State.MELEE_SWING && boss.swingVariant() == 1,
                "Right punch did not chain directly to left punch"));
        test.runAtTickTime(45, () -> { check(target.getHealth() <= initial - 20, "Second punch did not deal its damage"); test.succeed(); });
    }
    @GameTest(maxTicks=80, skyAccess=true)
    public void skillsKeepTheirClockAcrossExecute(GameTestHelper test) {
        var boss = boss(test);
        var target = target(test, boss);
        call(boss, "prepare", new Class<?>[]{DaiGuiEntity.State.class, int.class, net.minecraft.world.entity.LivingEntity.class},
                DaiGuiEntity.State.PILLAR_TELEGRAPH, 1, target);
        pulse(test, boss);
        float initial = target.getHealth();
        test.runAtTickTime(20, () -> check(target.getHealth() == initial, "Pillar damaged during its windup"));
        test.runAtTickTime(24, () -> {
            check(boss.state() == DaiGuiEntity.State.PILLAR_EXECUTE, "Pillar did not enter execute");
            check(boss.animationAge() >= DaiGuiTimings.PILLAR_WINDUP, "Animation restarted at execute");
        });
        test.runAtTickTime(30, () -> { check(target.getHealth() < initial, "Pillar did not hit after windup"); test.succeed(); });
    }
    @GameTest(maxTicks=80, skyAccess=true)
    public void targetLossFinishesRecovery(GameTestHelper test) {
        var boss = boss(test);
        enter(boss, DaiGuiEntity.State.STAGGER);
        pulse(test, boss);
        test.runAtTickTime(8, () -> check(boss.state() == DaiGuiEntity.State.STAGGER, "Target loss cut off stagger recovery"));
        test.runAtTickTime(24, () -> { check(boss.state() == DaiGuiEntity.State.IDLE, "Recovery did not return to idle"); test.succeed(); });
    }
    @GameTest(maxTicks=80, skyAccess=true)
    public void deathWaitsForCollapse(GameTestHelper test) {
        var boss = boss(test);
        boss.hurtServer(test.getLevel(), boss.damageSources().genericKill(), 1000);
        test.runAtTickTime(24, () -> check(!boss.isRemoved(), "Boss removed before collapse animation finished"));
        test.runAtTickTime(52, () -> { check(boss.isRemoved(), "Boss did not remove after death animation"); test.succeed(); });
    }
}
