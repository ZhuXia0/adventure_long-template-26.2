"""Uncle's jade/wood workbench and magical supplies. Hard pixel palette, top-left light."""
import sys,json
from pathlib import Path
from PIL import Image,ImageDraw
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
ROOT=Path(__file__).resolve().parents[2];OUT=Path(__file__).resolve().parent
TEX=ROOT/'src/main/resources/assets/adventure_long/textures'
P=['#292f2b','#463d35','#665343','#8a7050','#b19769','#e4d4a8','#f5e6c6',
   '#3d6055','#52836a','#88b98c','#bddd9b','#d1f5b1','#416438','#5c943e','#8cce4c','#cefa88',
   '#594334','#9a7047','#ceab6f','#eee0b5','#526052','#938b75','#b5a689','#c9b99a']
D,W,WS,WM,WH,PAPER,LIGHT,JD,JM,JL,JH,JX,G0,G1,G2,G3,F0,F1,F2,F3,INK,SLOT,TAB,FRAME=P

def fish(s,cx,cy,r):
    # Green aura is a stepped pixel ring, with warm dried pufferfish inside.
    s.circle(cx,cy,r+3,G0,fill=True);s.circle(cx,cy,r+2,G1,fill=True);s.circle(cx,cy,r+1,G3,fill=True);s.circle(cx,cy,r,G1,fill=True)
    s.polygon([(cx+r-1,cy),(cx+r+4,cy-3),(cx+r+4,cy+3)],F0)
    s.polygon([(cx+r+1,cy),(cx+r+3,cy-1),(cx+r+3,cy+1)],F2)
    s.circle(cx,cy,r,F0,fill=True);s.circle(cx,cy-1,r-1,F1,fill=True);s.circle(cx-1,cy-2,max(1,r-2),F2,fill=True)
    s.rect(cx-r+2,cy+1,cx+r-2,cy+r-2,F3)
    for dx,dy in [(-r+2,-r+1),(0,-r-1),(r-2,-r+1),(-r-1,0),(0,r+1)]:
        s.line(cx+dx,cy+dy,cx+int(dx*.7),cy+int(dy*.7),F0)
    s.rect(cx-r+2,cy-3,cx-r+4,cy-1,F3);s.rect(cx-r+2,cy-2,cx-r+3,cy-1,D)
    s.px(cx-r+1,cy+1,F0)
    if r>=7:
        for dx,dy in [(-1,-4),(3,-2),(0,1),(3,3),(-3,3)]:s.rect(cx+dx,cy+dy,cx+dx+1,cy+dy+1,F1)

puffer=Sprite(32,32,palette=P);fish(puffer,14,16,8)
puffer.save_png(str(OUT/'dried_pufferfish.png'));puffer.preview(str(OUT/'dried_pufferfish-preview.png'),scale=8)
puffer.save_png(str(TEX/'item/dried_pufferfish.png'))
dust=Sprite(32,32,palette=[D,G0,G1,G2,G3,JX]);dust.polygon([(3,25),(8,20),(10,17),(14,19),(18,12),(22,17),(24,19),(28,24),(27,27),(6,28)],D)
dust.polygon([(5,25),(11,19),(15,21),(19,15),(23,21),(26,24),(24,26),(8,26)],G1)
dust.polygon([(7,23),(11,20),(14,22),(19,16),(19,20),(24,23),(21,25),(10,25)],G2)
for x,y in [(9,22),(15,23),(19,18),(22,23),(7,25)]:dust.rect(x,y,x+2,y+1,G3)
for x,y in [(9,13),(23,10),(16,8)]:
 dust.rect(x,y,x+2,y+2,G1);dust.px(x,y,G3)
dust.save_png(str(TEX/'item/magic_dust.png'));dust.save_png(str(OUT/'magic_dust.png'));dust.preview(str(OUT/'magic_dust-preview.png'),scale=8)
# 24px header badge: dried gecko wand, glowing puffer and a burgundy spellbook.
badge=Sprite(24,24,palette=P)
badge.line(5,3,5,19,WM);badge.line(6,3,6,18,WH)
badge.polygon([(4,3),(3,6),(5,8),(4,11),(6,15),(8,13),(7,10),(8,7),(6,4)],JD)
badge.line(5,5,6,11,JL);badge.line(5,8,1,6,JM);badge.line(6,9,10,6,JM)
badge.line(5,12,2,15,JM);badge.line(6,13,9,16,JL);badge.line(6,14,5,18,JM)
badge.rect(4,3,6,5,JL);badge.px(4,4,D)
fish(badge,16,10,4)
badge.polygon([(3,19),(18,18),(22,20),(20,23),(4,23)],W)
badge.rect(5,19,19,21,PAPER);badge.line(6,20,18,20,WH);badge.line(4,22,20,22,JD)
badge.save_png(str(OUT/'uncle-badge.png'));badge.preview(str(OUT/'uncle-badge-preview.png'),scale=10)
# Parchment workstation with recessed jade task panel and regular inventory grid.
gui=Sprite(208,214,palette=P)
gui.rect(0,0,207,213,D);gui.rect(1,1,206,212,WM);gui.rect(3,3,204,210,PAPER)
gui.rect(4,4,203,25,JD);gui.line(4,4,202,4,JM);gui.line(5,25,202,25,WS)
gui.rect(9,50,198,92,FRAME);gui.line(10,50,197,50,LIGHT)
gui.rect(11,95,196,113,FRAME)
gui.rect(19,123,188,202,WM);gui.rect(20,124,187,201,FRAME)
for row in range(4):
 for col in range(9):
  x=23+col*18;y=125+row*18 if row<3 else 183
  gui.rect(x,y,x+17,y+17,WS);gui.rect(x+1,y+1,x+16,y+16,SLOT)
  gui.line(x+1,y+16,x+16,y+16,LIGHT);gui.line(x+16,y+1,x+16,y+16,LIGHT)
gui.paste_png(str(OUT/'uncle-badge.png'),174,2)
gui.save_png(str(TEX/'gui/talisman_workbench.png'));gui.preview(str(OUT/'gui-preview.png'),scale=4)
# Native 32px block artwork exported at existing128px size.
top=Sprite(32,32,palette=P);top.rect(0,0,31,31,D);top.rect(1,1,30,30,WS)
for x in [2,9,16,23]:
 top.rect(x,2,x+5,29,WM);top.line(x,2,x+5,2,WH);top.line(x+1,4,x+1,27,WS)
top.rect(4,9,25,28,W);top.rect(5,8,24,26,PAPER);top.line(6,9,23,9,LIGHT)
top.circle(14,18,6,JD,fill=False);top.line(8,18,20,18,JD);top.line(14,12,14,24,JD)
top.rect(12,16,16,20,JM);top.px(14,18,LIGHT)
fish(top,24,7,4);top.line(2,2,8,8,JD);top.line(3,2,9,8,JL)
top.save_png(str(TEX/'block/talisman_workbench_top.png'),scale=4);top.preview(str(OUT/'block-top-preview.png'),scale=10)
side=Sprite(32,32,palette=P);side.rect(0,0,31,31,D);side.rect(1,2,30,29,WS)
side.rect(2,1,29,4,WM);side.line(2,1,28,1,WH);side.rect(3,7,28,20,W)
for x,col in [(5,JD),(10,WH),(15,JM),(20,F1)]:
 side.rect(x,9,x+3,18,col);side.line(x,10,x+2,10,PAPER);side.line(x,17,x+2,17,WS)
side.rect(3,22,28,28,WM);side.line(4,22,27,22,WH);side.rect(14,24,17,25,JD)
side.save_png(str(TEX/'block/talisman_workbench_side.png'),scale=4);side.preview(str(OUT/'block-side-preview.png'),scale=10)
for name,s in [('puffer',puffer),('dust',dust),('badge',badge),('gui',gui)]:print(name,s.stats())
