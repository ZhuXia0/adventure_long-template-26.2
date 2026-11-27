"""Build the code-native cube item model and its engraved brass/jade face texture."""
from pathlib import Path
import json
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/adventure_long'
image=Image.new('RGBA',(32,32),(56,96,70,255));d=ImageDraw.Draw(image)
d.rectangle((0,0,31,31),outline=(69,45,20),width=2)
d.rectangle((2,2,29,29),outline=(216,175,74),width=3)
d.rectangle((6,6,25,25),outline=(125,91,30),width=1)
for y in (11,16,21):
    d.rectangle((9,y,13,y+1),fill=(241,209,109));d.rectangle((18,y,22,y+1),fill=(241,209,109))
for x,y in [(4,4),(27,4),(4,27),(27,27)]:d.rectangle((x-1,y-1,x+1,y+1),fill=(249,222,132))
(A/'textures/item').mkdir(parents=True,exist_ok=True)
image.save(A/'textures/item/panku_box.png')
def write(path,obj):path.write_text(json.dumps(obj,indent=2)+'\n',encoding='utf-8')
write(A/'items/panku_box.json',{'model':{'type':'minecraft:model','model':'adventure_long:item/panku_box'}})
write(A/'models/item/panku_box.json',{'parent':'minecraft:block/block',
    'textures':{'all':'adventure_long:item/panku_box','particle':'adventure_long:item/panku_box'},
    'elements':[{'from':[3,3,3],'to':[13,13,13],
                 'faces':{f:{'uv':[0,0,16,16],'texture':'#all'} for f in ['north','south','east','west','up','down']}}],
    'display':{'gui':{'rotation':[25,225,0],'translation':[0,0,0],'scale':[1.2,1.2,1.2]},
               'firstperson_righthand':{'rotation':[0,45,0],'translation':[0,1,0],'scale':[0.8,0.8,0.8]}}})
for lang,updates in [('zh_cn',{'item.adventure_long.panku_box':'潘库宝盒','message.adventure_long.kun_unavailable':'地宫尚未就绪、正在战斗或冷却中（和平难度无法开启）'}),
                     ('en_us',{'item.adventure_long.panku_box':'Pan Ku Box','message.adventure_long.kun_unavailable':'The palace is incomplete, occupied, cooling down, or in Peaceful difficulty.'})]:
    path=A/f'lang/{lang}.json';data=json.loads(path.read_text(encoding='utf-8'));data.update(updates)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
