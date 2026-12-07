package com.adventure_long;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;

final class XiaoFungAnimationController extends AnimationController<XiaoFungEntity> {
    private static final Map<String,RawAnimation> ACTIONS=new HashMap<>();
    private long lastStart=Long.MIN_VALUE;
    XiaoFungAnimationController(){
        super("body",XiaoFungTimings.TRANSITION,test->{
            var boss=test.animatable();String name=boss.animationName(test.isMoving());
            boolean loop=name.equals("idle")||name.equals("crouch");
            test.controller().setTransitionTicks(name.equals("chase")?3:XiaoFungTimings.TRANSITION);
            test.setControllerSpeed(1.0f);
            return test.setAndContinue(ACTIONS.computeIfAbsent(name,key->loop
                ?RawAnimation.begin().thenLoop("animation.xiao_fung."+key)
                :RawAnimation.begin().thenPlayAndHold("animation.xiao_fung."+key)));
        });
    }
    @Override protected boolean checkControllerState(XiaoFungEntity entity,GeoRenderState state,
            AnimatableManager<XiaoFungEntity> manager,GeoModel<XiaoFungEntity> model){
        if(lastStart!=entity.animationStart()) {lastStart=entity.animationStart();reset();}
        boolean active=super.checkControllerState(entity,state,manager,model);
        if(active&&timeline!=null&&entity.hasActionAnimation()){
            double seconds=(entity.animationAge()+state.getPartialTick())/20.0;
            double duration=entity.animationDuration();
            timelineTime=Math.min(timeline.totalTime(),duration>0?seconds*timeline.totalTime()/duration:seconds);
            animationPoint=timeline.createAnimationPoint(timelineTime,animationPoint,easingOverride);
        }
        return active;
    }
}
