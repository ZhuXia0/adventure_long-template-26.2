package com.adventure_long;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;

final class ZhongSuAnimationController extends AnimationController<ZhongSuEntity> {
    private static final Map<String,RawAnimation> ACTIONS=new HashMap<>();
    private long lastStart=Long.MIN_VALUE;
    ZhongSuAnimationController(){
        super("body",3,test->{
            var boss=test.animatable();String name=boss.animationName();
            boolean loop=boss.loopingAnimation();
            test.controller().setTransitionTicks(name.equals("chase")?3:3);
            test.setControllerSpeed(name.equals("walk")
                ?(float)Math.clamp(boss.getDeltaMovement().horizontalDistance()/.16,.55,1.6)
                :loop&&boss.enraged()?1.18f:1.0f);
            return test.setAndContinue(ACTIONS.computeIfAbsent(name,key->loop
                ?RawAnimation.begin().thenLoop("animation.zhong_su."+key)
                :RawAnimation.begin().thenPlayAndHold("animation.zhong_su."+key)));
        });
    }
    @Override protected boolean checkControllerState(ZhongSuEntity entity,GeoRenderState state,
            AnimatableManager<ZhongSuEntity> manager,GeoModel<ZhongSuEntity> model){
        if(lastStart!=entity.animationStart()){lastStart=entity.animationStart();reset();}
        boolean active=super.checkControllerState(entity,state,manager,model);
        if(active&&timeline!=null&&!entity.loopingAnimation()){
            double seconds=(entity.stateAge()+state.getPartialTick())/20.0;

            double duration=entity.state()==ZhongSuEntity.State.SKILL_TELEGRAPH?entity.windup(entity.skill())/20.:0;
            timelineTime=Math.min(timeline.totalTime(),duration>0?seconds*timeline.totalTime()/duration:seconds);
            animationPoint=timeline.createAnimationPoint(timelineTime,animationPoint,easingOverride);
        }
        return active;
    }
}

