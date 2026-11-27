"""Hand-authored native 64x32 armor UVs and 32px item sprites."""
from pathlib import Path
import sys
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image, ImageDraw

HERE=Path(__file__).resolve().parent
ASSETS=HERE.parents[1]/'src/main/resources/assets/adventure_long'
INK,SHADOW,BLUE,LIGHT,GOLD,GLINT='#080f29','#101d4b','#1b3270','#3157a1','#bd8b35','#edc96b'
PAL=[INK,SHADOW,BLUE,LIGHT,GOLD,GLINT]

def face(s,x,y,w,h,light=False):
    s.rect(x,y,x+w-1,y+h-1,BLUE,fill=True)
    if w>2: s.rect(x+w-2,y,x+w-1,y+h-1,SHADOW,fill=True)
    s.line(x,y,x,y+h-1,LIGHT if light else BLUE)
    s.line(x,y,x+w-1,y,LIGHT)

def box(s,u,v,w,h,d):
    for x,y,a,b in [(u+d,v,w,d),(u+d+w,v,w,d),(u,v+d,d,h),
                    (u+d,v+d,w,h),(u+d+w,v+d,d,h),(u+2*d+w,v+d,w,h)]:
        face(s,x,y,a,b,True)

outer=Sprite(64,32,palette=PAL)
box(outer,0,0,8,8,8)
box(outer,16,16,8,12,4)
box(outer,40,16,4,12,4)
box(outer,0,16,4,12,4)
# Hood: opening preserves the player's own face and hair.
outer.rect(9,10,14,15,None,fill=True)
outer.line(8,9,15,9,GOLD)
outer.line(9,9,12,9,GLINT)
outer.px(8,14,GOLD); outer.px(15,14,GOLD)
outer.line(24,14,31,14,GOLD)
outer.line(25,13,25,14,GLINT); outer.line(30,13,30,14,GLINT)
# Gold shoulder piping and cuffs continue around every arm face.
outer.rect(40,21,55,21,GOLD,fill=True)
outer.line(44,21,47,21,GLINT)
outer.rect(40,29,55,29,GOLD,fill=True)
outer.rect(40,31,55,31,None,fill=True)
outer.line(44,29,47,29,GLINT)
# Neck opening, collar, waist belt and a compact golden chest seal.
outer.rect(23,20,24,21,None,fill=True)
outer.line(20,20,22,20,GOLD); outer.line(25,20,27,20,GOLD)
outer.rect(16,30,39,30,GOLD,fill=True)
outer.line(20,30,27,30,GLINT)
outer.polygon([(24,23),(26,25),(24,27),(22,25)],GOLD)
outer.px(24,23,GLINT)
outer.rect(23,24,24,25,BLUE,fill=True)
outer.line(33,21,38,21,GOLD)
# Boots only occupy the lower leg; leave the upper shin transparent.
outer.rect(0,16,15,26,None,fill=True)
outer.rect(0,27,15,27,GOLD,fill=True)
outer.line(4,27,7,27,GLINT)
outer.rect(0,31,15,31,INK,fill=True)
outer.line(4,29,5,29,LIGHT)

inner=Sprite(64,32,palette=PAL)
box(inner,0,16,4,12,4)
box(inner,16,16,8,12,4)
inner.rect(16,16,39,28,None,fill=True)
inner.rect(16,29,39,29,GOLD,fill=True)
inner.line(20,29,27,29,GLINT)
inner.rect(23,29,24,30,GLINT,fill=True)
inner.rect(0,20,15,20,GOLD,fill=True)
inner.line(4,26,7,26,SHADOW)
inner.line(4,27,7,27,BLUE)

for kind,sprite in [('humanoid',outer),('humanoid_leggings',inner)]:
    path=ASSETS/f'textures/entity/equipment/{kind}/immortal.png'
    path.parent.mkdir(parents=True,exist_ok=True)
    sprite.save_png(path)
    sprite.save_png(HERE/f'{kind}.png')
    sprite.preview(HERE/f'{kind}_preview.png',scale=8,labels=False)

def icon(part):
    s=Sprite(32,32,palette=PAL)
    if part=='helmet':
        s.polygon([(7,5),(24,5),(28,10),(28,25),(23,27),(22,15),(9,15),(8,27),(3,25),(3,10)],BLUE)
        s.polygon([(7,6),(23,6),(25,9),(6,9),(4,12),(4,23),(6,23),(6,12),(8,11)],LIGHT)
        s.polygon([(24,10),(27,11),(27,25),(24,26),(23,15)],SHADOW)
        s.line(7,12,24,12,GOLD); s.line(8,12,19,12,GLINT)
        s.line(5,23,7,23,GOLD); s.line(24,23,26,23,GOLD)
    elif part=='chestplate':
        s.polygon([(8,4),(12,6),(19,6),(23,4),(29,9),(27,17),(23,16),(23,28),(8,28),(8,16),(4,17),(2,9)],BLUE)
        s.polygon([(3,10),(8,5),(11,7),(9,9),(7,14),(4,14)],LIGHT)
        s.polygon([(24,8),(28,10),(26,15),(22,14),(22,27),(19,27),(20,10)],SHADOW)
        s.line(4,10,9,10,GOLD); s.line(22,10,27,10,GOLD)
        s.line(5,10,8,10,GLINT)
        s.polygon([(16,12),(19,15),(16,19),(12,15)],GOLD)
        s.polygon([(16,13),(17,15),(16,17),(14,15)],GLINT)
        s.line(9,25,22,25,GOLD); s.line(10,25,17,25,GLINT)
    elif part=='leggings':
        s.polygon([(6,3),(25,3),(25,28),(18,28),(17,15),(14,15),(13,28),(6,28)],BLUE)
        s.rect(7,5,9,25,LIGHT,fill=True)
        s.rect(23,7,24,27,SHADOW,fill=True)
        s.rect(7,5,24,6,GOLD,fill=True)
        s.line(8,5,23,5,GLINT)
        s.rect(14,5,17,8,GLINT,fill=True)
        s.line(7,21,12,21,GOLD); s.line(19,21,24,21,GOLD)
    else:
        for x in [3,18]:
            s.polygon([(x+2,5),(x+9,5),(x+9,24),(x+7,27),(x-1,27),(x-1,22),(x+2,20)],BLUE)
            s.rect(x+3,7,x+4,20,LIGHT,fill=True)
            s.rect(x+8,8,x+9,24,SHADOW,fill=True)
            s.rect(x+2,8,x+9,9,GOLD,fill=True)
            s.line(x+3,8,x+8,8,GLINT)
            s.line(x,25,x+7,25,INK)
    s.outline(INK,where='inside')
    path=ASSETS/f'textures/item/immortal_{part}.png'
    s.save_png(path); s.save_png(HERE/f'immortal_{part}.png')
    s.preview(HERE/f'{part}_preview.png',scale=6,labels=False)
    print(part,s.stats())

for part in ['helmet','chestplate','leggings','boots']: icon(part)

# Front/back UV inspection mannequin, at actual Minecraft pixel density.
front=Image.new('RGBA',(40,36),'#d9d5c9')
back=Image.new('RGBA',(40,36),'#d9d5c9')
o=Image.open(HERE/'humanoid.png'); i=Image.open(HERE/'humanoid_leggings.png')
for canvas,rear in [(front,False),(back,True)]:
    draw=ImageDraw.Draw(canvas)
    draw.rectangle((16,2,23,9),fill='#d49c7c')
    if not rear:
        draw.rectangle((17,4,21,4),fill='#1e1a21')
        draw.rectangle((17,5,18,6),fill='#1e1a21')
        draw.point((18,6),fill='#f2e9db'); draw.point((21,6),fill='#f2e9db')
        draw.line((19,8,20,8),fill='#9c6556')
    draw.rectangle((16,10,23,21),fill='#d49c7c')
    draw.rectangle((12,10,15,21),fill='#d49c7c')
    draw.rectangle((24,10,27,21),fill='#d49c7c')
    for a in [16,20]: draw.rectangle((a,22,a+3,33),fill=BLUE)
    def paste(image,box,pos):canvas.alpha_composite(image.crop(box),pos)
    paste(o,(24 if rear else 8,8,32 if rear else 16,16),(16,2))
    paste(o,(32 if rear else 20,20,40 if rear else 28,32),(16,10))
    for a in [12,24]:paste(o,(52 if rear else 44,20,56 if rear else 48,32),(a,10))
    for a in [16,20]:
        paste(i,(12 if rear else 4,20,16 if rear else 8,32),(a,22))
        paste(o,(12 if rear else 4,20,16 if rear else 8,32),(a,22))
sheet=Image.new('RGBA',(80,36))
sheet.alpha_composite(front,(0,0));sheet.alpha_composite(back,(40,0))
sheet.resize((800,360),Image.Resampling.NEAREST).save(HERE/'outfit_preview.png')
