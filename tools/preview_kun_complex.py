"""Render the generated block layout for architectural review, not an in-game screenshot."""
from pathlib import Path
import runpy
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]
d=runpy.run_path(str(ROOT/'tools/build_kun_palace_templates.py'))
world={}
for layer in d['LAYERS']:
    for pos,(state,nbt) in layer.items():
        name=state['Name'][1].split(':')[-1]
        if name in ('structure_block','light'):continue
        if name=='air':world.pop(pos,None)
        else:world[pos]=name
tops={}
for (x,y,z),name in world.items():
    if y<0:continue
    if (x,z) not in tops or tops[x,z][0]<y:tops[x,z]=(y,name)
S=8;im=Image.new('RGB',(145*S+80,105*S+180),'#141c23');draw=ImageDraw.Draw(im)
palette={'sandstone':'#cbb17b','cut_sandstone':'#d4bb8b','smooth_sandstone':'#d3c19d',
 'stone_bricks':'#787c7a','cracked_stone_bricks':'#686c69','polished_andesite':'#92958d',
 'coarse_dirt':'#7d6242','dark_prismarine_stairs':'#28685b','dark_prismarine_slab':'#3f7d68',
 'polished_blackstone_brick_wall':'#272a2d','deepslate_tile_stairs':'#3a4145',
 'deepslate_tiles':'#363e44','white_terracotta':'#b9a390','chiseled_sandstone':'#dfc486',
 'lodestone':'#caab5c','tuff':'#787e69','lantern':'#ffc871','deepslate_tile_slab':'#4e5658'}
for (x,z),(y,name) in tops.items():
    color=palette.get(name,'#777e78')
    rgb=tuple(int(color[i:i+2],16) for i in (1,3,5));shade=.83+min(y,14)*.025
    rgb=tuple(min(255,int(c*shade)) for c in rgb)
    px,pz=40+(x+72)*S,90+(z+52)*S
    draw.rectangle((px,pz,px+S-1,pz+S-1),fill=rgb)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23)
small=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',18)
draw.text((40,18),'坤位地宫 · 中式建筑群平面核对图',font=font,fill='#ecdfbd')
draw.text((40,52),'外廓145×105 | 铺装141×101（原面积10.4倍）| 14栋房屋 / 14刷怪笼 / 14宝箱',font=small,fill='#c5cdd0')
for room in d['complex_info']['rooms']:
    for field,color in [('spawner','#ec6973'),('chest','#ffcc65')]:
        x,y,z=room[field];px,pz=40+(x+72)*S,90+(z+52)*S
        draw.ellipse((px-3,pz-3,px+S+2,pz+S+2),fill=color,outline='#10171c',width=2)
draw.text((40,im.height-50),'红：刷怪笼   黄：战利品宝箱     依据实际生成方块绘制；非游戏截图',font=small,fill='#c5cdd0')
im.save(ROOT/'docs/kun_palace_complex_preview.png')
print('Preview saved.')
