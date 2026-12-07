"""Reference1-only monochrome pixel tracing, preserves linework and its negative spaces."""
import sys,json
from pathlib import Path
from PIL import Image
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent
ref=Image.open(O/'reference.png').convert('RGB')
# Only the red ink of the first drawing. Reject background, caption and the colored second mask.
box=(17,25,160,270);crop=ref.crop(box)
mask=Image.new('L',crop.size);pixels=mask.load()
for y in range(crop.height):
 for x in range(crop.width):
  r,g,b=crop.getpixel((x,y));pixels[x,y]=255 if r>145 and r>g*1.45 and r>b*1.35 else 0
# One pixel grid, modest resolution reduction. Do not vector-smooth or fill enclosed white areas.
w,h=70,120;coverage=mask.resize((w,h),Image.Resampling.BOX)
s=Sprite(128,128,palette=['#18151c']);ink='#18151c'
for y in range(h):
 for x in range(w):
  if coverage.getpixel((x,y))>=78:s.px(x+29,y+4,ink)
s.save_png(str(O/'demon_tattoo.png'));s.save_png(str(R/'src/main/resources/assets/adventure_long/textures/item/demon_tattoo.png'))
s.preview(str(O/'preview.png'),scale=5);s.save_silhouette(str(O/'silhouette.png'));s.stats()
root=R/'src/main/resources'
(root/'assets/adventure_long/items/demon_tattoo.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':'adventure_long:item/demon_tattoo'}},indent=2)+'\n',encoding='utf-8')
(root/'assets/adventure_long/models/item/demon_tattoo.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/demon_tattoo'}},indent=2)+'\n',encoding='utf-8')
p=root/'data/adventure_long/loot_table/entities/shadow_ninja.json';a=json.loads(p.read_text(encoding='utf-8'));a['pools']=[pool for pool in a['pools'] if not any(e.get('name')=='adventure_long:demon_tattoo' for e in pool.get('entries',[]))];a['pools'].append({'rolls':1,'conditions':[{'condition':'minecraft:random_chance','chance':.01}],'entries':[{'type':'minecraft:item','name':'adventure_long:demon_tattoo'}]});p.write_text(json.dumps(a,indent=2)+'\n',encoding='utf-8')
