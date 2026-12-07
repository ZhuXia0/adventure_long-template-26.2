package com.adventure_long;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Shared pursuit, independent of cast range and line of sight. Never teleports or loads chunks. */
final class BossPursuit {
    static final int RANGE = 200;
    private Path path;
    private Vec3 goal = Vec3.ZERO, lastPosition = Vec3.ZERO;
    private int nextPlan, stalled;

    Path route(Mob mob, Vec3 destination) {
        if (mob.tickCount >= nextPlan) {
            stalled = mob.position().distanceToSqr(lastPosition) < .09 ? stalled + 10 : 0;
            lastPosition = mob.position();
            nextPlan = mob.tickCount + 10;
            if (path == null || path.isDone() || goal.distanceToSqr(destination) > 9 || stalled >= 30) {
                goal = destination;
                var navigation = mob.getNavigation();
                navigation.setMaxVisitedNodesMultiplier(1.5f);
                path = navigation.createPath(BlockPos.containing(destination), 0);
                // An unreachable end node must not leave the boss continually facing a wall.
                // Search reachable side approaches, including those temporarily farther from its prey.
                if (path == null || path.getNodeCount() < 2 || stalled >= 30) {
                    Path best = null;
                    double score = Double.MAX_VALUE;
                    Vec3 forward = destination.subtract(mob.position()).multiply(1,0,1).normalize();
                    for (double angle : new double[]{.8,-.8,1.6,-1.6,2.4,-2.4}) {
                        Vec3 offset = new Vec3(forward.x*Math.cos(angle)-forward.z*Math.sin(angle),0,
                            forward.x*Math.sin(angle)+forward.z*Math.cos(angle)).scale(16);
                        BlockPos candidate = BlockPos.containing(mob.position().add(offset));
                        if (!mob.level().hasChunkAt(candidate)) continue;
                        Path alternative = navigation.createPath(candidate, 1);
                        if (alternative == null || !alternative.canReach() || alternative.getNodeCount() < 3) continue;
                        double value = Vec3.atBottomCenterOf(candidate).distanceTo(destination) + alternative.getNodeCount()*.2;
                        if (value < score) { score=value; best=alternative; }
                    }
                    if (best != null) {path=best; stalled=0;}
                }
            }
        }
        return path;
    }

    void move(Mob mob, Vec3 destination, double speed) {
        Path current = route(mob,destination);
        if (current != null && !current.isDone()) mob.getNavigation().moveTo(current,speed);
    }

    /** Used by frog hops and swimming, which apply their own movement rather than walk control. */
    Vec3 waypoint(Mob mob, Vec3 destination) {
        Path current = route(mob,destination);
        if (current == null) return mob.position();
        while (!current.isDone() && mob.position().distanceToSqr(current.getNextEntityPos(mob)) < 1.4)
            current.advance();
        return current.isDone() ? mob.position() : current.getNextEntityPos(mob);
    }
}
