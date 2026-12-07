"""Native 128px Bai Tza materials, 32px gourd relic and spawn icon."""
from pathlib import Path
import json,sys,math
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[2];A=ROOT/'src/main/resources/assets/adventure_long';HERE=Path(__file__).resolve().parent
P=['#14283c','#245d71','#3e9f9b','#83cfba','#d9eed6','#d6cfa0','#e43d4a','#75263d','#74513c','#bb792a','#eda333','#f6d270']
def save(s,name):
    p=A/'textures/item'/f'{name}.png';p.parent.mkdir(parents=True,exist_ok=True);s.save_png(str(p));s.save_png(str(HERE/(name+'-preview.png')),scale=4)
    model={'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/'+name}}
    if name=='gourd_demon_chi':model['parent']='minecraft:item/handheld'
    for path,data in [(A/'models/item'/f'{name}.json',model),(A/'items'/f'{name}.json',{'model':{'type':'minecraft:model','model':'adventure_long:item/'+name}})]:
        path.write_text(json.dumps(data,indent=2))
    return Image.open(p).convert('RGBA')
def membrane():
    s=Sprite(128,128,palette=P)
    s.polygon([(18,20),(43,12),(62,20),(92,13),(112,31),(103,52),(115,75),(101,108),(76,115),(55,107),(29,114),(12,90),(23,67),(11,43)],P[0])
    s.polygon([(24,25),(44,18),(63,27),(90,19),(105,33),(96,52),(108,75),(96,101),(76,108),(56,100),(32,107),(20,88),(31,67),(19,44)],P[2])
    s.polygon([(28,28),(45,24),(62,32),(85,26),(96,37),(87,53),(98,75),(89,92),(74,100),(55,92),(35,98),(28,84),(39,64),(27,44)],P[4])
    for x,y in [(36,38),(65,47),(45,73),(78,80)]:
        pts=[(x,y),(x+17,y),(x+17,y+17),(x+3,y+17),(x+3,y+5),(x+11,y+5),(x+11,y+11)]
        for a,b in zip(pts,pts[1:]):s.line(*a,*b,P[0]);s.line(a[0]+1,a[1],b[0]+1,b[1],P[1])
    return s
def core():
    s=Sprite(128,128,palette=P)
    s.polygon([(64,5),(96,23),(114,51),(106,86),(82,114),(47,119),(19,93),(13,59),(30,26)],P[0])
    s.polygon([(63,12),(90,28),(106,53),(98,83),(77,106),(49,111),(27,89),(21,60),(36,33)],P[1])
    s.polygon([(61,18),(85,32),(98,54),(89,77),(73,96),(49,100),(34,83),(29,59),(41,36)],P[2])
    s.polygon([(49,31),(62,22),(79,34),(81,48),(70,60),(50,57),(39,45)],P[3])
    for r in [31,23]:
        points=[]
        for i in range(65):
            a=i/64*math.pi*1.8;points.append((round(64+r*math.cos(a)),round(67+r*math.sin(a))))
        for a,b in zip(points,points[1:]):s.line(*a,*b,P[4])
    s.polygon([(45,63),(59,53),(77,58),(86,68),(70,77),(53,75)],P[7])
    s.polygon([(49,63),(60,57),(75,62),(79,68),(67,72),(55,71)],P[6]);s.rect(63,59,67,73,P[0],fill=True)
    s.rect(53,62,56,64,P[4],fill=True);return s
def shard():
    s=Sprite(128,128,palette=P)
    s.polygon([(62,7),(93,20),(114,55),(104,91),(76,119),(37,109),(13,79),(20,39)],P[0])
    s.polygon([(62,14),(87,26),(105,57),(96,87),(73,111),(41,102),(21,77),(28,43)],P[1])
    s.polygon([(61,20),(82,32),(95,57),(86,80),(68,100),(43,94),(29,74),(36,46)],P[2])
    s.polygon([(60,23),(79,35),(80,49),(65,66),(42,72),(35,60),(41,45)],P[3])
    for row,y in enumerate([43,62,81]):
        spans=[(33,54),(67,90)] if row==0 else [(33,90)]
        for lo,hi in spans:s.rect(lo,y,hi,y+8,P[0],fill=True);s.rect(lo+2,y+3,hi-2,y+5,P[4],fill=True)
    return s
def gourd():
    s=Sprite(32,32,palette=P)
    s.polygon([(15,1),(21,1),(21,3),(18,3),(17,7),(13,7),(14,3)],P[0]);s.line(16,3,19,2,P[8])
    s.ellipse(9,6,23,18,P[0]);s.ellipse(5,16,27,30,P[0])
    s.ellipse(10,7,22,17,P[9]);s.ellipse(6,17,26,29,P[9])
    s.ellipse(10,7,20,15,P[10]);s.ellipse(7,17,23,26,P[10])
    s.rect(14,8,16,10,P[11],fill=True);s.rect(9,19,11,23,P[11],fill=True)
    s.rect(9,16,23,18,P[8],fill=True);s.rect(13,17,19,19,P[0],fill=True)
    s.line(15,18,13,24,P[0]);s.line(18,18,20,24,P[0]);s.px(24,7,P[3]);s.px(26,11,P[3])
    return s
def egg():
    s=Sprite(32,32,palette=P);s.ellipse(7,3,25,30,P[0]);s.ellipse(9,5,23,28,P[2]);s.ellipse(11,7,20,23,P[3]);s.ellipse(11,11,15,15,P[6]);s.ellipse(17,20,22,25,P[1]);return s
def main():
    images=[save(gourd(),'gourd_demon_chi'),save(membrane(),'bai_tza_water_membrane'),save(core(),'bai_tza_core'),save(shard(),'dui_stone_shard')]
    sheet=Image.new('RGBA',(800,165),(42,50,59,255))
    for i,im in enumerate(images):sheet.alpha_composite(im.resize((128,128),Image.Resampling.NEAREST),(i*160+16,16))
    sheet.save(HERE/'preview.png');print('Bai Tza material masters: 128px; gourd and egg: 32px.')
if __name__=='__main__':main()
