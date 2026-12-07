package com.adventure_long.client;

import com.adventure_long.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/** Vanilla humanoid silhouette and texture density, with only two small hood tips. */
public final class ShadowNinjaRenderer extends HumanoidMobRenderer<ShadowNinjaEntity,ShadowNinjaRenderer.State,HumanoidModel<ShadowNinjaRenderer.State>> {
    public static final class State extends ZombieRenderState{float sink;}
    public ShadowNinjaRenderer(EntityRendererProvider.Context context){super(context,createNinjaModel(),.5f);}
    private static HumanoidModel<State> createNinjaModel(){
        var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        mesh.getRoot().getChild("head").addOrReplaceChild("hood_tips",CubeListBuilder.create().texOffs(56,0)
            .addBox(-4,-9,-2,1,2,2).texOffs(56,0).addBox(3,-9,-2,1,2,2),PartPose.ZERO);
        mesh.getRoot().getChild("body").addOrReplaceChild("coat_tail",CubeListBuilder.create().texOffs(0,32)
            .addBox(-4,4,2,8,10,1),PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,64,64).bakeRoot());
    }
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State state){return Adventure_long.id("textures/entity/shadow_ninja.png");}
    @Override public void extractRenderState(ShadowNinjaEntity mob,State state,float partial){
        super.extractRenderState(mob,state,partial);var s=state;s.sink=0;
        {
            var ninja=mob;
            int age=ninja.teleportAge();
            if(age>=0){float t=age+partial;s.sink=mob.isDeadOrDying()?Math.min(1,t/18):t<8?Math.min(1,t/7):t<10?1:Math.max(0,1-(t-10)/10);}
        }
    }
    @Override protected void scale(State state,PoseStack pose){super.scale(state,pose);pose.translate(0,2.05*state.sink,0);}
    @Override protected float getShadowRadius(State state){return super.getShadowRadius(state)*(1-state.sink);}
    @Override protected float getFlipDegrees(){return 0;}
}
