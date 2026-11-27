"""Rebuild the 128px item sprite and the 13 native equipment texture variants.

Requires Pillow. All artwork is drawn locally with hard pixel edges and alpha.
"""
from pathlib import Path
from shutil import copyfile

from PIL import Image, ImageDraw


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/adventure_long"
INK = "#211c1b"
SHADOW = "#4a2f1d"
GOLD_DARK = "#9b681f"
GOLD = "#e5aa36"
GOLD_LIGHT = "#ffe084"
EMPTY = "#253d58"
LIT = "#20bdd8"


def octagon(cx, cy, radius):
    cut = max(1, round(radius * 0.4))
    return [
        (cx - radius + cut, cy - radius), (cx + radius - cut, cy - radius),
        (cx + radius, cy - radius + cut), (cx + radius, cy + radius - cut),
        (cx + radius - cut, cy + radius), (cx - radius + cut, cy + radius),
        (cx - radius, cy + radius - cut), (cx - radius, cy - radius + cut),
    ]


def case(draw, cx, cy, lit, radius=5, rear=False):
    draw.polygon(octagon(cx, cy + 1, radius + 1), fill=INK)
    draw.polygon(octagon(cx, cy, radius), fill=GOLD_DARK, outline=INK)
    draw.polygon(octagon(cx, cy - 1, radius - 1), fill=GOLD_LIGHT if not rear else GOLD)
    draw.polygon(octagon(cx, cy, radius - 2), fill=SHADOW)
    draw.rectangle((cx - 2, cy - 2, cx + 2, cy + 2), fill=LIT if lit else EMPTY)
    if lit:
        draw.point((cx - 1, cy - 1), fill="#d7faff")
    else:
        draw.point((cx - 1, cy - 1), fill="#5d7591")


def draw_item():
	# The pixel-art-studio source is canonical for the item icon; this script
	# continues to rebuild the 13 wearable equipment variants below.
	source = Path(__file__).resolve().parents[1] / "pixel-art/bandolier-item/bandolier_icon.png"
	copyfile(source, ASSETS / "textures/item/talisman_bandolier.png")


def draw_equipment(count):
    texture = Image.new("RGBA", (256, 128), (0, 0, 0, 0))
    draw = ImageDraw.Draw(texture)
    # Six front-facing cases and six on the back. They occupy the humanoid
    # chest UV islands (front x=20..28, back x=32..40 at 64x32 scale).
    front = [(round((21.15 + i * 1.13) * 4), round((21.0 + i * 1.84) * 4)) for i in range(6)]
    back = [(round((38.85 - i * 1.13) * 4), round((21.0 + i * 1.84) * 4)) for i in range(6)]
    for nodes in (front, back):
        for first, second in zip(nodes, nodes[1:]):
            draw.line((first, second), fill=INK, width=5)
            draw.line((first, second), fill=GOLD_DARK, width=3)
            draw.line((first, second), fill=GOLD_LIGHT, width=1)
    # Short links cross the adjacent torso side UVs; there is no broad strap.
    side_links = [
        ((19 * 4, 21 * 4), front[0]),
        (front[-1], (29 * 4, 31 * 4)),
        ((31 * 4, 31 * 4), back[-1]),
        (back[0], (41 * 4, 21 * 4)),
    ]
    for first, second in side_links:
        draw.line((first, second), fill=INK, width=5)
        draw.line((first, second), fill=GOLD, width=2)
    for index, (x, y) in enumerate(front + back):
        case(draw, x, y, lit=index < count, radius=4)
    texture.save(ASSETS / "textures/entity/equipment/humanoid" / f"talisman_bandolier_{count}.png")


if __name__ == "__main__":
    draw_item()
    for filled_count in range(13):
        draw_equipment(filled_count)
    print("Rebuilt item icon and 13 equipment texture variants")
