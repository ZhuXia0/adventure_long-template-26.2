package com.adventure_long;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;

/** Drives one-shot animations from the server state clock so hit frames stay aligned. */
final class PoKongAnimationController extends AnimationController<PoKongEntity> {
    private static final Map<String, RawAnimation> ACTIONS = new HashMap<>();

    PoKongAnimationController() {
        super("body", PoKongTimings.TRANSITION, test -> {
            PoKongEntity boss = test.animatable();
            String name = boss.animationName(test.isMoving());
            boolean loop = name.equals("idle") || name.equals("walk");
            test.controller().setTransitionTicks(name.equals("walk") ? 3 : PoKongTimings.TRANSITION);
            test.setControllerSpeed(boss.enraged() ? 1.13f : 1.0f);
            return test.setAndContinue(ACTIONS.computeIfAbsent(name, key -> loop
                    ? RawAnimation.begin().thenLoop("animation.po_kong." + key)
                    : RawAnimation.begin().thenPlayAndHold("animation.po_kong." + key)));
        });
    }

    @Override
    protected boolean checkControllerState(PoKongEntity entity, GeoRenderState state,
            AnimatableManager<PoKongEntity> manager, GeoModel<PoKongEntity> model) {
        boolean active = super.checkControllerState(entity, state, manager, model);
        if (active && timeline != null && entity.hasActionAnimation()) {
            timelineTime = Math.min(timeline.totalTime(),
                    (entity.animationAge() + state.getPartialTick()) / 20.0);
            animationPoint = timeline.createAnimationPoint(timelineTime, animationPoint, easingOverride);
        }
        return active;
    }
}
