package com.adventure_long.client;
import com.adventure_long.ZhongSuEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
public final class ZhongSuRenderer extends GeoEntityRenderer<ZhongSuEntity,LivingEntityRenderState>{
 public static final com.geckolib.constant.dataticket.DataTicket<Integer> CHARGE_SKIN=com.geckolib.constant.dataticket.DataTicket.create("zhong_su_charge_skin",Integer.class);
 @Override public void captureDefaultRenderState(ZhongSuEntity entity,Void related,LivingEntityRenderState state,float partial){
  int skin=entity.state()==ZhongSuEntity.State.DEATH?4:entity.charge()==ZhongSuEntity.Charge.OVERLOAD?3:entity.electricity()>=.7?2:entity.electricity()>=.3?1:0;
  ((GeoRenderState)state).addGeckolibData(CHARGE_SKIN,skin);
  super.captureDefaultRenderState(entity,related,state,partial);
  if(skin>0&&skin<4)state.lightCoords=15728880;
 }
 public ZhongSuRenderer(EntityRendererProvider.Context context){super(context,new ZhongSuGeoModel());shadowRadius=1.2f;}
 @Override protected float getDeathMaxRotation(GeoRenderState state){return 0;}
}
