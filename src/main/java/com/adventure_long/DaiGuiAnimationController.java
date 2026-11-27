package com.adventure_long;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;

/** Keep the visual strike on the server's action clock, including late tracking. */
final class DaiGuiAnimationController extends AnimationController<DaiGuiEntity> {
    private static final Map<String, RawAnimation> ACTIONS = new HashMap<>();

    DaiGuiAnimationController() {
        super("body", DaiGuiTimings.TRANSITION, test -> {
            DaiGuiEntity entity = test.animatable();
            String name = entity.animationName(test.isMoving());
            boolean loop = name.equals("idle") || name.equals("walk") || name.equals("burrow_move");
            test.controller().setTransitionTicks(name.equals("burrow_move") ? 0 : DaiGuiTimings.TRANSITION);
            test.setControllerSpeed(name.equals("walk") && entity.enraged() ? 1.2f : 1f);
            return test.setAndContinue(ACTIONS.computeIfAbsent(name, key -> loop
                    ? RawAnimation.begin().thenLoop("animation.dai_gui." + key)
                    : RawAnimation.begin().thenPlayAndHold("animation.dai_gui." + key)));
        });
    }

    @Override
    protected boolean checkControllerState(DaiGuiEntity entity, GeoRenderState state,
            AnimatableManager<DaiGuiEntity> manager, GeoModel<DaiGuiEntity> model) {
        boolean active = super.checkControllerState(entity, state, manager, model);
        if (active && timeline != null && entity.hasActionAnimation()) {
            timelineTime = Math.min(timeline.totalTime(),
                    (entity.animationAge() + state.getPartialTick()) / 20.0);
            animationPoint = timeline.createAnimationPoint(timelineTime, animationPoint, easingOverride);
        }
        return active;
    }
}
