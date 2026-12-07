"""Original 16px mob egg and 32px thunder castanets. Never scale source pixels."""
import sys,json
from pathlib import Path
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent;A=R/'src/main/resources/assets/adventure_long'
# Egg uses the same small stepped silhouette and upper-left light as vanilla eggs.
P=['#10131d','#222936','#39414d','#56606a','#89969a','#c2c8ba','#701e35','#c93043','#ff5960']
def egg():
 s=Sprite(16,16,palette=P)
 s.polygon([(6,1),(9,1),(11,3),(12,5),(13,9),(13,12),(11,14),(4,14),(2,12),(2,9),(3,5),(4,3)],P[0])
 s.polygon([(6,2),(9,2),(11,5),(12,9),(12,12),(10,13),(4,13),(3,11),(3,9),(4,5)],P[1])
 s.polygon([(6,2),(8,2),(8,4),(5,5),(4,8),(3,10),(4,5)],P[2]);s.line(5,3,7,2,P[3])
 # V-shaped exposed gray skin with red eyes INSIDE, continuous across nose bridge.
 s.polygon([(4,5),(7,6),(8,7),(10,6),(11,5),(11,8),(8,10),(4,8)],P[3])
 s.line(4,5,6,6,P[4]);s.line(4,7,6,8,P[7]);s.line(9,8,11,7,P[7]);s.px(4,7,P[8]);s.px(10,7,P[8])
 s.rect(6,9,9,10,P[0]);s.line(4,11,11,11,P[6]);s.line(4,11,7,11,P[7]);s.px(8,12,P[7]);s.line(4,12,5,12,P[2])
 return s
e=egg();e.save_png(str(A/'textures/item/shadow_ninja_spawn_egg.png'));e.save_png(str(O/'shadow_ninja_spawn_egg.png'));e.preview(str(O/'egg-preview.png'),scale=20);e.save_silhouette(str(O/'egg-silhouette.png'));e.stats()
# Paired wooden clappers, front plate leans left, back plate to the right.
P=['#241c29','#493038','#704437','#a3623c','#d5924c','#8a682d','#c2a252','#ffe28a','#fff7ce','#5c7184']
s=Sprite(32,32,palette=P)
s.polygon([(19,3),(24,4),(29,25),(27,28),(22,29),(18,27),(14,7)],P[0])
s.polygon([(19,4),(23,5),(27,25),(26,27),(22,28),(19,26),(15,7)],P[2])
s.line(20,5,24,25,P[4]);s.line(22,9,23,14,P[6]);s.px(23,15,P[7]);s.line(24,8,27,24,P[1]);s.line(20,26,24,27,P[3])
s.polygon([(8,4),(14,3),(17,5),(19,26),(16,29),(10,29),(7,26),(5,8)],P[0])
s.polygon([(8,5),(14,4),(16,6),(18,25),(15,28),(10,28),(8,26),(6,8)],P[5])
s.polygon([(9,7),(14,6),(16,24),(14,26),(10,26),(8,9)],P[2])
s.line(8,6,13,5,P[7]);s.line(7,8,9,24,P[6]);s.line(10,27,14,27,P[4]);s.line(15,8,16,20,P[1])
# Electric yellow angular sigil, unmistakable at inventory scale.
s.polygon([(12,9),(10,16),(13,15),(12,22),(16,13),(13,14),(14,9)],P[7]);s.line(12,10,11,14,P[8]);s.px(12,20,P[8])
# Binding cords and one joining tassel, kept separate from the plate silhouette.
s.line(9,6,18,4,P[0]);s.line(10,5,18,3,P[3]);s.rect(17,2,19,4,P[4]);s.px(18,2,P[7]);s.line(18,4,20,7,P[1])
s.save_png(str(A/'textures/item/clapper_demon_chi.png'));s.save_png(str(O/'clapper_demon_chi.png'));s.preview(str(O/'clapper-preview.png'),scale=10);s.save_silhouette(str(O/'clapper-silhouette.png'));s.stats()
(A/'items/clapper_demon_chi.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':'adventure_long:item/clapper_demon_chi'}},indent=2)+'\n',encoding='utf-8')
(A/'models/item/clapper_demon_chi.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/clapper_demon_chi'}},indent=2)+'\n',encoding='utf-8')
canvas=Image.new('RGB',(560,340),'#ddd5c4');canvas.paste(Image.open(O/'shadow_ninja_spawn_egg.png').resize((240,240),Image.Resampling.NEAREST),(20,45),Image.open(O/'shadow_ninja_spawn_egg.png').resize((240,240),Image.Resampling.NEAREST));canvas.paste(Image.open(O/'clapper_demon_chi.png').resize((256,256),Image.Resampling.NEAREST),(286,37),Image.open(O/'clapper_demon_chi.png').resize((256,256),Image.Resampling.NEAREST));d=ImageDraw.Draw(canvas);d.text((30,15),'Shadow Ninja egg - 16x16',fill='#241c29');d.text((300,15),'Thunder Clappers - 32x32',fill='#241c29');canvas.save(O/'preview.png')
