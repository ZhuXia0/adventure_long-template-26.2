package com.adventure_long;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
public final class ShurikenItem extends Item {
    ShurikenItem(Properties p){super(p);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
        if(level instanceof ServerLevel server){
            var star=ShadowNinjaContent.SHURIKEN_ENTITY.create(level,EntitySpawnReason.TRIGGERED);
            if(star==null)return InteractionResult.FAIL;
            star.setOwner(player);star.setPos(player.getX(),player.getEyeY()-.15,player.getZ());
            star.shootFromRotation(player,player.getXRot(),player.getYRot(),0,1.8f,.5f);server.addFreshEntity(star);
            player.getCooldowns().addCooldown(stack,6);
            if(!player.isCreative())stack.shrink(1);
            level.playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.SNOWBALL_THROW,net.minecraft.sounds.SoundSource.PLAYERS,.5f,.8f);
        }
        return InteractionResult.SUCCESS;
    }
}
