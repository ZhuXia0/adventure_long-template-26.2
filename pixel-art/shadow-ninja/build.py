"""Vanilla-density64px ninja skin,16px consumable shuriken,16px egg. Top-left light."""
import sys,json
from pathlib import Path
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
ROOT=Path(__file__).resolve().parents[2];OUT=Path(__file__).resolve().parent;TEX=ROOT/'src/main/resources/assets/adventure_long/textures'
P=['#101218','#1b1e25','#2b3036','#40494e','#476165','#698487','#8caaaa','#511d26','#83313b','#b44b50','#b5c5ca','#e5e9df','#bd2639','#ed4b53','#303c50','#78949e']
D,S,M,H,SK0,SK1,SK2,R0,R1,R2,E0,E1,RED,REDH,STEEL0,STEEL1=P
s=Sprite(64,64,palette=P)
def rect(x,y,w,h,col):s.rect(x,y,x+w-1,y+h-1,col)
def face(x,y,w,h,kind,front=False,back=False):
 rect(x,y,w,h,S);s.line(x,y,x+w-1,y,M);s.line(x,y,x,y+h-1,M)
 if kind=='head':
  if front:
   # One continuous gray-skin V opening, with the eyes fully inside it.
   # Rows: outer corners -> inner red eyes -> gray lower V -> gray central tip.
   for yy,lo,hi in [(2,0,7),(3,0,7),(4,1,6),(5,2,5),(6,3,4)]:
    s.rect(x+lo,y+yy,x+hi,y+yy,SK1)
   s.line(x,y+2,x+2,y+3,SK2);s.line(x+5,y+3,x+7,y+2,SK2)
   s.px(x+3,y+2,S);s.px(x+4,y+2,S)
   s.rect(x+1,y+3,x+2,y+3,RED);s.rect(x+5,y+3,x+6,y+3,RED)
   s.line(x+2,y+5,x+5,y+5,SK0);s.rect(x+3,y+6,x+4,y+6,SK0)
  else:
   s.line(x+1,y+2,x+w-2,y+2,D)
   s.line(x+1,y+3,x+1,y+6,M)
 elif kind=='body':
  s.line(x+1,y+2,x+w-2,y+2,D);s.line(x+1,y+3,x+1,y+h-4,H)
  rect(x,y+9,w,2,R0);rect(x,y+9,w-1,1,R1)
  if front:
   for yy in range(9):
    xx=x+w-2-yy//2;s.rect(xx-1,y+yy,xx,y+yy,R0);s.px(xx,y+yy,R1)
   s.rect(x+2,y+9,x+5,y+10,R1)
  if back:s.line(x+2,y+4,x+2,y+8,D)
 elif kind=='arm':
  s.line(x+1,y+2,x+w-2,y+3,D);rect(x,y+7,w,2,H);rect(x,y+9,w,3,SK0)
  s.line(x,y+9,x+w-2,y+9,SK1);s.px(x+1,y+11,SK1)
 elif kind=='leg':
  s.line(x+1,y+2,x+1,y+7,D);rect(x,y+9,w,3,SK0);s.line(x,y+9,x+w-2,y+9,SK1)
  s.line(x,y+11,x+w-1,y+11,D)
# Standard humanoid UV cuboids,64x64 modern layout.
for x,y,w,h,front,back in [(0,8,8,8,False,False),(8,8,8,8,True,False),(16,8,8,8,False,False),(24,8,8,8,False,True),(8,0,8,8,False,False),(16,0,8,8,False,False)]:face(x,y,w,h,'head',front,back)
for x,y,w,h,front,back in [(16,20,4,12,False,False),(20,20,8,12,True,False),(28,20,4,12,False,False),(32,20,8,12,False,True),(20,16,8,4,False,False),(28,16,8,4,False,False)]:face(x,y,w,h,'body',front,back) if h==12 else rect(x,y,w,h,S)
for u,v,kind in [(40,16,'arm'),(32,48,'arm'),(0,16,'leg'),(16,48,'leg')]:
 for xx,yy,w,h,front in [(u,v+4,4,12,False),(u+4,v+4,4,12,True),(u+8,v+4,4,12,False),(u+12,v+4,4,12,False)]:face(xx,yy,w,h,kind,front)
 rect(u+4,v,4,4,M);rect(u+8,v,4,4,D)
# Opaque hood shell and its two small ear tips.
for x,y,w,h in [(32,8,8,8),(40,8,8,8),(48,8,8,8),(56,8,8,8),(40,0,8,8),(48,0,8,8)]:
 if (x,y)==(40,8):continue
 rect(x,y,w,h,S);s.line(x,y,x+w-1,y,M)
rect(56,0,8,4,S)
rect(0,32,18,12,S);s.line(2,33,2,41,M);s.line(6,36,6,42,D)
s.save_png(str(TEX/'entity/shadow_ninja.png'));s.save_png(str(OUT/'shadow_ninja.png'));s.preview(str(OUT/'skin-preview.png'),scale=8)
# Four-point steel star with central hole.
star=Sprite(16,16,palette=[D,M,E0,E1,STEEL0,STEEL1]);star.polygon([(7,1),(9,6),(14,7),(10,9),(8,14),(6,10),(1,8),(6,6)],D)
star.polygon([(7,2),(8,7),(13,7),(9,8),(8,13),(7,9),(2,8),(7,7)],STEEL1)
star.line(7,3,7,6,E1);star.line(3,8,6,8,E0);star.rect(7,7,8,8,D)
star.save_png(str(TEX/'item/shadow_shuriken.png'));star.preview(str(OUT/'shuriken-preview.png'),scale=12)
# The egg has its own vanilla-density 16x16 source; keep regeneration consistent.
import runpy
runpy.run_path(str(ROOT/'pixel-art/clapper-and-egg/build.py'))
for obj in [s,star]:obj.stats()
# Exactly3% dust.41 descending weights for count5..45 (41..1): lower counts dominate.
pools=[{'rolls':1,'entries':[{'type':'minecraft:item','name':'adventure_long:demon_tattoo'}],'conditions':[{'condition':'minecraft:random_chance','chance':.01}]},
 {'rolls':1,'entries':[{'type':'minecraft:item','name':'adventure_long:magic_dust'}],'conditions':[{'condition':'minecraft:random_chance','chance':.03}]},
 {'rolls':1,'entries':[{'type':'minecraft:item','name':'adventure_long:shadow_shuriken','weight':46-n,'functions':[{'function':'minecraft:set_count','count':n}]} for n in range(5,46)]}]
p=ROOT/'src/main/resources/data/adventure_long/loot_table/entities/shadow_ninja.json';p.write_text(json.dumps({'type':'minecraft:entity','pools':pools},indent=2)+'\n',encoding='utf-8')
