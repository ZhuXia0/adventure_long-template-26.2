package com.adventure_long.client;

import com.adventure_long.GourdDemonChiItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class GourdMiningClient {
    public static boolean mining(Minecraft client){
        return client.player!=null&&client.level!=null&&client.gui.screen()==null
            &&client.player.getMainHandItem().is(GourdDemonChiItem.ITEM)
            &&client.options.keyAttack.isDown()&&client.gameMode!=null&&client.gameMode.isDestroying()
            &&client.hitResult instanceof BlockHitResult;
    }
    public static void register(){ClientTickEvents.END_CLIENT_TICK.register(client->{
        if(!mining(client))return;
        var player=client.player;
        var hit=(BlockHitResult)client.hitResult;
        var state=client.level.getBlockState(hit.getBlockPos());
        if(state.isAir())return;
        Vec3 look=player.getLookAngle();
        int side=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
        Vec3 right=new Vec3(-look.z,0,look.x).normalize().scale(side*.26);
        Vec3 mouth=player.getEyePosition().add(look.scale(1.11)).add(right).add(0,-.208,0);
        Vec3 axis=mouth.subtract(hit.getLocation());
        Vec3 u=axis.normalize().cross(new Vec3(0,1,0));
        if(u.lengthSqr()<.01)u=new Vec3(1,0,0);
        u=u.normalize();Vec3 v=axis.normalize().cross(u);
        // A moving, narrowing helix points inward, with stone fragments at the source.
        for(int i=0;i<9;i++){
            double t=(i+player.getRandom().nextDouble())/9;
            double angle=t*Math.PI*6-player.tickCount*.65;
            Vec3 p=hit.getLocation().add(axis.scale(t)).add(u.scale(Math.cos(angle)*.22*(1-t)))
                .add(v.scale(Math.sin(angle)*.22*(1-t)));
            Vec3 speed=mouth.subtract(p).scale(.22);
            var particle=client.particleEngine.createParticle(i%3==0?new BlockParticleOption(ParticleTypes.BLOCK,state):ParticleTypes.END_ROD,
                p.x,p.y,p.z,speed.x,speed.y,speed.z);
            if(particle!=null){
                particle.setParticleSpeed(speed.x,speed.y,speed.z);particle.setLifetime(5);
                if(particle instanceof net.minecraft.client.particle.SingleQuadParticle quad){
                    quad.scale(i%3==0?.4f:.18f);
                    if(i%3!=0)quad.setColor(.35f,.8f,1);
                }
            }
        }
    });}
}
