"""Draw Hsi Wu's 16-pixel keepsake shirt and scaly tail."""
from pathlib import Path
import sys

sys.path.insert(0, str(Path.home() / ".codex/skills/pixel-art-studio/scripts"))
from pixelstudio import Sprite

root = Path(__file__).resolve().parents[2]
textures = root / "src/main/resources/assets/adventure_long/textures/item"
previews = root / "build/hsi-wu-item-previews"
previews.mkdir(parents=True, exist_ok=True)

shirt = Sprite(16, 16)
shirt.polygon([(5, 2), (7, 2), (8, 3), (9, 2), (11, 2), (14, 6), (12, 9),
               (12, 14), (4, 14), (4, 9), (1, 7), (1, 6)], "#321c2f")
shirt.polygon([(5, 3), (7, 3), (8, 5), (9, 3), (11, 3), (13, 6), (12, 8),
               (11, 7), (11, 13), (5, 13), (5, 7), (4, 8), (2, 6)], "#a7433f")
shirt.polygon([(5, 3), (7, 3), (6, 6), (5, 5), (3, 7), (2, 6)], "#df7753")
shirt.polygon([(9, 3), (11, 3), (12, 4), (10, 6), (8, 5)], "#f1b477")
shirt.line(8, 6, 8, 12, "#713040")
shirt.line(11, 8, 11, 13, "#713040")
shirt.line(6, 13, 10, 13, "#713040")
shirt.px(8, 7, "#f1b477")
shirt.px(8, 10, "#f1b477")
shirt.rect(9, 8, 10, 9, "#df7753")

tail = Sprite(16, 16)
tail.polygon([(1, 3), (3, 2), (6, 3), (8, 6), (8, 10), (10, 11), (12, 10),
              (13, 8), (14, 7), (14, 11), (13, 13), (10, 14), (6, 13), (4, 10),
              (4, 7), (1, 6)], "#1b2338")
tail.polygon([(3, 3), (6, 4), (7, 6), (7, 10), (9, 12), (11, 12), (13, 10),
              (13, 9), (12, 12), (10, 13), (7, 12), (5, 10), (5, 6), (3, 5)], "#375776")
tail.line(6, 5, 6, 8, "#529690")
tail.line(7, 10, 9, 12, "#529690")
tail.line(10, 12, 12, 11, "#529690")
tail.polygon([(2, 4), (3, 3), (5, 4), (5, 5), (3, 6), (2, 5)], "#8a4d65")
tail.line(3, 4, 4, 4, "#d38a8a")
for x, y in ((6, 6), (6, 9), (8, 11), (11, 12)):
    tail.px(x, y, "#222d4b")

for name, sprite in (("hsi_wu_collection", shirt), ("hsi_wu_severed_tail", tail)):
    sprite.save_png(str(textures / f"{name}.png"))
    sprite.preview(str(previews / f"{name}.png"), scale=12)
