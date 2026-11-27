from pathlib import Path
import json,zipfile,hashlib,math,io
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]
properties=dict(line.split('=',1) for line in (R/'gradle.properties').read_text().splitlines()
                if '=' in line and not line.startswith('#'))
jar=R/f'build/libs/adventure_long-{properties["version"]}.jar'
with zipfile.ZipFile(jar) as z:
 names=z.namelist()
 required=['assets/adventure_long/blockstates/kun_stone.json','assets/adventure_long/textures/block/kun_stone_top.png','assets/adventure_long/textures/block/kun_door.png','assets/adventure_long/textures/block/kun_door.png.mcmeta','com/adventure_long/arena/KunSummonPortal.class']
 assert all(n in names for n in required)
 assert not any('KunArenaTests' in n or 'adventure_long_test/' in n for n in names)
 m=json.loads(z.read('fabric.mod.json'));assert m['depends']['geckolib']=='>=5.5.8 <5.6'
 texture=Image.open(io.BytesIO(z.read('assets/adventure_long/textures/block/kun_door.png')))
 meta=json.loads(z.read('assets/adventure_long/textures/block/kun_door.png.mcmeta'))['animation']
 assert texture.size==(64,96*24) and meta['width']==64 and meta['height']==96
 assert texture.crop((0,0,64,96)).tobytes()!=texture.crop((0,96,64,192)).tobytes()
 dirt=Image.open(io.BytesIO(z.read('assets/adventure_long/textures/block/kun_stone_top.png')))
 for y in (5,14,23):
  assert dirt.getpixel((7,y))==(40,30,20) and dirt.getpixel((22,y))==(40,30,20)
 for name in ['00_void','01_ground','02_core','03_ruins','04_courtyard','05_halls','06_gate','07_walls']:
  assert 'data/adventure_long/structure/kun_palace/'+name+'.nbt' in names
 preview=Image.new('RGB',(650,420),(25,28,30))
 preview.paste(dirt.resize((160,160),Image.Resampling.NEAREST),(25,30))
 for i,t in enumerate([0,24,40,60]):
  v=max(0,min(1,(t-16)/40));width=max(3,int(150*(.055+5.145*v*v*(3-2*v))/5.2))
  frame=texture.crop((0,(i*5)*96,64,(i*5+1)*96)).resize((width,230),Image.Resampling.NEAREST)
  x=230+i*100+(90-width)//2
  preview.paste(frame,(x,30))
 preview.save(R/'docs/kun_summon_assets_preview.png')
print('Verified release:',jar.resolve())
print('Size:',jar.stat().st_size,'SHA256:',hashlib.sha256(jar.read_bytes()).hexdigest())
print('8 palace templates, dedicated Kun Stone, 24 moving texture frames, no test resources, required GeckoLib unchanged.')

