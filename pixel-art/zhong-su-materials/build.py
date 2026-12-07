import sys
from pathlib import Path
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[2];A=R/'src/main/resources/assets/adventure_long'
colors=['#111e33','#28465e','#557f97','#a88a3e','#e5bf5b','#f6f6a2']
for name in ['zhong_su_core','zhong_su_conductive_armor','zhen_stone_shard']:
 s=Sprite(128,128,palette=colors)
 if name=='zhong_su_core':
  s.polygon([(64,8),(100,32),(112,76),(80,116),(38,111),(14,70),(27,28)],colors[0]);s.polygon([(63,16),(94,37),(102,75),(76,105),(43,101),(25,68),(35,34)],colors[3]);s.polygon([(62,24),(84,40),(91,73),(72,94),(47,87),(36,64),(43,38)],colors[1]);s.polygon([(67,30),(43,68),(61,67),(52,96),(87,54),(67,58)],colors[5])
 elif name=='zhong_su_conductive_armor':
  s.polygon([(18,32),(56,15),(104,29),(115,70),(85,112),(32,98),(11,61)],colors[0]);s.polygon([(24,37),(57,23),(96,34),(104,69),(81,102),(38,90),(21,59)],colors[2]);s.polygon([(34,43),(59,31),(88,42),(93,68),(76,90),(44,82),(29,59)],colors[1]);s.line(24,37,56,26,colors[4]);s.line(56,26,98,37,colors[4]);s.line(32,85,81,101,colors[3]);s.line(76,40,61,55,colors[4]);s.line(61,55,75,67,colors[4]);s.line(75,67,58,78,colors[5])
 else:
  s.polygon([(19,33),(84,13),(110,43),(100,98),(44,116),(13,75)],colors[0]);s.polygon([(25,39),(81,22),(100,48),(91,91),(46,105),(23,71)],colors[3]);s.polygon([(31,43),(78,30),(92,50),(84,85),(48,95),(31,68)],colors[4]);
  for y in [44,61]:s.rect(39,y,53,y+7,colors[1]);s.rect(68,y,83,y+7,colors[1])
  s.rect(39,79,83,86,colors[1])
 # Final sparse glints keep the material silhouettes readable at inventory size.
 s.line(44,31,54,27,colors[5]);s.line(44,32,48,30,colors[4])
 s.save_png(str(A/f'textures/item/{name}.png'));s.preview(str(R/f'pixel-art/zhong-su-materials/{name}-preview.png'),scale=3)
