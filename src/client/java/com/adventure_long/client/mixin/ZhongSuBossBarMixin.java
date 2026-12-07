package com.adventure_long.client.mixin;

import com.adventure_long.ZhongSuEntity;
import com.adventure_long.HsiWuEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
abstract class ZhongSuBossBarMixin {
    @Inject(method="extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",at=@At("HEAD"),cancellable=true)
    private void adventureLong$yellowBar(GuiGraphicsExtractor graphics,int x,int y,BossEvent event,CallbackInfo ci){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        var boss = level.getEntity(event.getId());
        boolean cyan = boss instanceof HsiWuEntity;
        if(!cyan && !(boss instanceof ZhongSuEntity))return;
        graphics.fill(x,y,x+182,y+5,cyan?0xFF073034:0xFF302900);
        graphics.fill(x+1,y+1,x+181,y+4,cyan?0xFF126F77:0xFF716000);
        int width=Math.max(0,Math.min(180,Math.round(event.getProgress()*180)));
        if(width>0){
            graphics.fill(x+1,y+1,x+1+width,y+4,cyan?0xFF18DDE3:0xFFFFE600);
            graphics.fill(x+1,y+1,x+1+width,y+2,cyan?0xFF9FFFFF:0xFFFFFF88);
        }
        ci.cancel();
    }
}
