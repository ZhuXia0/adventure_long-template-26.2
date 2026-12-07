package com.adventure_long.client.mixin;

import com.adventure_long.XiaoFungEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
abstract class XiaoFungBossBarMixin {
    @Inject(method="extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",at=@At("HEAD"),cancellable=true)
    private void adventureLong$grayBar(GuiGraphicsExtractor graphics,int x,int y,BossEvent event,CallbackInfo ci){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        boolean matches=false;
        for(var entity:level.entitiesForRendering())
            if(entity instanceof XiaoFungEntity&&entity.getUUID().equals(event.getId())){matches=true;break;}
        if(!matches)return;
        graphics.fill(x,y,x+182,y+5,0xFF202126);
        graphics.fill(x+1,y+1,x+181,y+4,0xFF45474C);
        int width=Math.max(0,Math.min(180,Math.round(event.getProgress()*180)));
        if(width>0){
            graphics.fill(x+1,y+1,x+1+width,y+4,0xFF9B9EA3);
            graphics.fill(x+1,y+1,x+1+width,y+2,0xFFD0D2D5);
        }
        ci.cancel();
    }
}
