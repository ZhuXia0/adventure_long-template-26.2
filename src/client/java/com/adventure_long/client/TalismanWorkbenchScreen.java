package com.adventure_long.client;

import com.adventure_long.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Parchment, jade and dark wood; all controls share the actual menu slot positions. */
public final class TalismanWorkbenchScreen extends AbstractContainerScreen<TalismanWorkbenchMenu> {
    private static final Identifier BACKGROUND=Adventure_long.id("textures/gui/talisman_workbench.png");
    private static final int BUTTON_Y=29,BUTTON_HEIGHT=18,BUTTON_WIDTH=82;
    private static final int[] BUTTON_X={16,110};
    public TalismanWorkbenchScreen(TalismanWorkbenchMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title,208,214);
        titleLabelX=12;titleLabelY=11;inventoryLabelX=24;inventoryLabelY=116;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mouseX,int mouseY,float partialTick){
        g.blit(RenderPipelines.GUI_TEXTURED,BACKGROUND,leftPos,topPos,0,0,208,214,208,214);
        for(int mode=0;mode<2;mode++){
            int x=BUTTON_X[mode];boolean selected=menu.mode()==mode;
            boolean hover=inside(mouseX,mouseY,x,BUTTON_Y,BUTTON_WIDTH,BUTTON_HEIGHT);
            panel(g,x,BUTTON_Y,BUTTON_WIDTH,BUTTON_HEIGHT,0xFF453D37,selected?0xFF406E63:hover?0xFFAFB9A2:0xFFB5A689);
            if(selected)g.fill(leftPos+x+3,topPos+BUTTON_Y+BUTTON_HEIGHT-3,leftPos+x+BUTTON_WIDTH-3,topPos+BUTTON_Y+BUTTON_HEIGHT-2,0xFFB4D5A0);
        }
        for(int i=0;i<4;i++){
            var slot=menu.getSlot(i);if(!slot.isActive())continue;
            if(i>=2)panel(g,slot.x-4,slot.y-4,24,24,0xFF517C6B,0xFFC2CBB0);
            panel(g,slot.x-1,slot.y-1,18,18,0xFF655B49,0xFF938B75);
            g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+1,0xFF635F53);
        }
        if(menu.mode()==0){
            g.text(font,"+",leftPos+62,topPos+63,0xFF577565,false);
            arrow(g,105,65,37);
        }else arrow(g,66,65,43);
    }
    private void panel(GuiGraphicsExtractor g,int x,int y,int w,int h,int border,int fill){
        g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,border);
        g.fill(leftPos+x+1,topPos+y+1,leftPos+x+w-1,topPos+y+h-1,fill);
    }
    private void arrow(GuiGraphicsExtractor g,int x,int y,int width){
        int color=menu.getSlot(2).hasItem()?0xFF447764:0xFF928770;
        g.fill(leftPos+x,topPos+y,leftPos+x+width-3,topPos+y+2,color);
        for(int i=0;i<4;i++)g.fill(leftPos+x+width-4+i,topPos+y-3+i,leftPos+x+width-3+i,topPos+y+5-i,color);
    }
    private boolean inside(double x,double y,int localX,int localY,int w,int h){
        return x>=leftPos+localX&&x<leftPos+localX+w&&y>=topPos+localY&&y<topPos+localY+h;
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mouseX,int mouseY){
        g.text(font,title,titleLabelX,titleLabelY,0xFFEEE2C5,false);
        g.text(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,0xFF675C48,false);
        for(int mode=0;mode<2;mode++){
            var label=Component.translatable(mode==0?"gui.adventure_long.workbench_assemble":"gui.adventure_long.workbench_disassemble");
            g.text(font,label,BUTTON_X[mode]+(BUTTON_WIDTH-font.width(label))/2,34,menu.mode()==mode?0xFFF0E9CF:0xFF463E32,false);
        }
        g.text(font,Component.translatable("gui.adventure_long.workbench_inputs"),28,83,0xFF6B6652,false);
        g.text(font,Component.translatable("gui.adventure_long.workbench_result"),143,83,0xFF53705D,false);
        int reason=menu.status();
        var message=Component.translatable(reason!=0?"gui.adventure_long.workbench_reject_"+reason
            :menu.getSlot(2).hasItem()?"gui.adventure_long.workbench_ready":"gui.adventure_long.workbench_hint_"+menu.mode());
        int y=98;for(var line:font.split(message,178)){
            g.text(font,line,16,y,reason==0?0xFF526856:0xFF9C493E,false);y+=9;if(y>108)break;
        }
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        for(int mode=0;mode<2;mode++)if(inside(event.x(),event.y(),BUTTON_X[mode],BUTTON_Y,BUTTON_WIDTH,BUTTON_HEIGHT)){
            if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,mode);
            return true;
        }
        return super.mouseClicked(event,doubleClick);
    }
	@Override protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		super.extractTooltip(g, mouseX, mouseY);
		var carried = menu.getCarried();
		if (carried.isEmpty()) return;
		for (int i = 0; i < 2; i++) {
			var slot = menu.getSlot(i);
			if (mouseX < leftPos + slot.x || mouseX >= leftPos + slot.x + 16
				|| mouseY < topPos + slot.y || mouseY >= topPos + slot.y + 16) continue;
            int reason = !slot.mayPlace(carried)?(i==0?1:2):0;
			if (reason != 0) g.setComponentTooltipForNextFrame(font,
				java.util.List.of(Component.translatable("gui.adventure_long.workbench_reject_" + reason)), mouseX, mouseY);
			return;
		}
	}
}
