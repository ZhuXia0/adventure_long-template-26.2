"""32px red demon flower, ochre centre; no surrounding blue aura."""
from pathlib import Path
import sys
sys.path.insert(0, 'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
INK, SHADE, RED, LIGHT, GOLD, OCHRE = '#512c30', '#9f3140', '#d44b4a', '#f57761', '#e8b85e', '#ac773d'
s = Sprite(32, 32, palette=[INK, SHADE, RED, LIGHT, GOLD, OCHRE])
# Hand-placed notches separate eight rounded, irregular petals.
shape = [(12,3),(17,3),(18,5),(20,3),(24,5),(25,8),(23,10),
         (27,9),(29,13),(29,16),(25,17),(28,19),(27,24),(24,25),
         (22,24),(21,28),(17,29),(14,28),(14,25),(11,28),(7,26),
         (6,23),(8,21),(3,21),(2,17),(3,14),(6,14),(3,11),
         (5,7),(9,6),(11,9),(10,5)]
s.polygon(shape, INK)
s.polygon([(x, y) for x,y in shape], RED)
s.outline(INK, where='inside')
s.polygon([(22,6),(24,8),(21,12),(20,10)], SHADE)
s.polygon([(26,19),(26,23),(23,24),(20,21)], SHADE)
s.polygon([(17,24),(20,23),(20,27),(17,28),(15,27)], SHADE)
s.polygon([(5,18),(8,18),(9,21),(6,20),(4,20)], SHADE)
s.polygon([(12,5),(16,5),(16,7),(13,7)], LIGHT)
s.polygon([(6,8),(8,8),(10,11),(7,11),(5,10)], LIGHT)
s.polygon([(4,15),(7,15),(7,17),(4,17)], LIGHT)
s.ellipse(12,12,21,21, INK)
s.ellipse(13,13,20,20, OCHRE)
s.ellipse(13,13,19,19, GOLD)
s.ellipse(15,14,18,18, OCHRE)
s.line(15,15,15,17, GOLD)
s.save_png(HERE / 'flower_demon_chi.png')
s.preview(HERE / 'preview.png', scale=10, labels=False)
s.save_silhouette(HERE / 'silhouette.png')
s.save_png(ROOT / 'src/main/resources/assets/adventure_long/textures/item/flower_demon_chi.png')
print(s.stats())
