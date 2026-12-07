package com.adventure_long;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;

final class BaiTzaAnimationController extends AnimationController<BaiTzaEntity> {
    private static final Map<String,RawAnimation> ACTIONS=new HashMap<>();
    private long lastStart=Long.MIN_VALUE;
    BaiTzaAnimationController(){
        super("body",BaiTzaTimings.TRANSITION,test->{
            var boss=test.animatable();String name=boss.animationName(test.isMoving());
            boolean loop=name.equals("idle")||name.equals("coil")||name.equals("chase")||name.equals("slither")||name.startsWith("swim_")||name.equals("tidal_ritual");
            test.controller().setTransitionTicks(name.equals("chase")?3:BaiTzaTimings.TRANSITION);
            test.setControllerSpeed(loop&&boss.enraged()?1.18f:1.0f);
            return test.setAndContinue(ACTIONS.computeIfAbsent(name,key->loop
                ?RawAnimation.begin().thenLoop("animation.bai_tza."+key)
                :RawAnimation.begin().thenPlayAndHold("animation.bai_tza."+key)));
        });
    }
    @Override protected boolean checkControllerState(BaiTzaEntity entity,GeoRenderState state,
            AnimatableManager<BaiTzaEntity> manager,GeoModel<BaiTzaEntity> model){
        if(lastStart!=entity.animationStart()){lastStart=entity.animationStart();reset();}
        boolean active=super.checkControllerState(entity,state,manager,model);
        if(active&&timeline!=null&&entity.hasActionAnimation()){
            double seconds=(entity.animationAge()+state.getPartialTick())/20.0;
            if(entity.state()==BaiTzaEntity.State.TIDAL_RITUAL)seconds=seconds<1?seconds:1+(seconds-1)%2;
            double duration=entity.animationDuration();
            timelineTime=Math.min(timeline.totalTime(),duration>0?seconds*timeline.totalTime()/duration:seconds);
            animationPoint=timeline.createAnimationPoint(timelineTime,animationPoint,easingOverride);
        }
        return active;
    }
}

