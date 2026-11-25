"""Repaint the full size talisman sprites from a previous mod JAR."""

import argparse
import io
import random
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw


TEXTURES = "assets/adventure_long/textures/item"
ANIMALS = "rat ox tiger rabbit dragon snake horse goat monkey rooster dog pig".split()


def repaint(source):
    stone = source.crop(source.getbbox()).resize((52, 50), Image.Resampling.LANCZOS)
    face = Image.new("RGBA", (72, 72))
    for x in range(face.width):
        for y in range(face.height):
            sy = y - 12 + round((x - 5) * 0.13)
            sx = x - 5 - round(sy * 0.04)
            if 0 <= sx < stone.width and 0 <= sy < stone.height:
                r, g, b, a = stone.getpixel((sx, sy))
                if a >= 128:
                    face.putpixel((x, y), (r, g, b, 255))

    # Keep the lower left bevel on one line through to the bottom corner.
    for x in range(6, 43):
        bottom = round(46 + (x - 6) * 12 / 16) if x <= 22 else round(58 - (x - 22) * 2 / 20)
        last = max(y for y in range(face.height) if face.getpixel((x, y))[3])
        if last < bottom:
            for y in range(last + 1, bottom + 1):
                face.putpixel((x, y), face.getpixel((x, last)))
        elif last > bottom:
            for y in range(bottom + 1, last + 1):
                face.putpixel((x, y), (0, 0, 0, 0))

    # A shallow wedge starts at the left corner and joins the thicker right side.
    sprite = Image.new("RGBA", face.size)
    sides = ImageDraw.Draw(sprite)
    sides.polygon([(6, 46), (22, 57), (43, 55), (57, 38), (57, 20),
                   (64, 25), (64, 44), (49, 61), (29, 63)], fill=(29, 31, 38, 255))
    sides.polygon([(9, 47), (22, 57), (42, 55), (48, 60), (29, 62)],
                  fill=(73, 75, 85, 255))
    sides.polygon([(42, 55), (56, 39), (63, 44), (48, 60)], fill=(57, 60, 69, 255))
    sides.polygon([(56, 20), (63, 25), (63, 43), (56, 39)], fill=(49, 52, 61, 255))
    mask = face.getchannel("A")
    rng = random.Random(26)

    for x in range(2, face.width - 2):
        for y in range(2, face.height - 2):
            r, g, b, a = face.getpixel((x, y))
            if not a:
                sr, sg, sb, sa = sprite.getpixel((x, y))
                if sa and sr > 29:
                    grit = rng.choice((-3, -1, 0, 1, 3))
                    if rng.randrange(28) == 0:
                        grit -= 12
                    sprite.putpixel((x, y), (sr + grit, sg + grit, sb + grit, sa))
                continue
            outer_top = (y <= 46 and not mask.getpixel((x - 1, y))) or not mask.getpixel((x, y - 1))
            inner_top = (y <= 46 and not mask.getpixel((x - 2, y))) or not mask.getpixel((x, y - 2))
            outer_bottom = not mask.getpixel((x + 1, y)) or not mask.getpixel((x, y + 1))
            if outer_top:
                color = (119, 125, 140)
            elif inner_top:
                color = (163, 169, 184)
            elif outer_bottom:
                color = (53, 56, 66)
            else:
                color = (r, g, b)
            sprite.putpixel((x, y), (*color, a))

    sprite = sprite.crop(sprite.getbbox())
    assert 58 <= sprite.width <= 63 and 56 <= sprite.height <= 63, sprite.size
    output = Image.new("RGBA", (128, 128))
    output.paste(sprite, ((128 - sprite.width) // 2, (128 - sprite.height) // 2))
    return output


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source_jar", type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    target = root / "src/main/resources" / TEXTURES
    preview = Image.new("RGB", (6 * 108, 2 * 124), (37, 41, 49))
    draw = ImageDraw.Draw(preview)
    with ZipFile(args.source_jar) as jar:
        for index, animal in enumerate(ANIMALS):
            name = f"{animal}_talisman.png"
            src = Image.open(io.BytesIO(jar.read(f"{TEXTURES}/{name}"))).convert("RGBA")
            if src.getbbox() != (4, 4, 124, 126):
                raise ValueError(f"{name}: expected the original full size sprite")
            art = repaint(src)
            art.save(target / name, optimize=True)
            x, y = index % 6 * 108 + 54, index // 6 * 124 + 52
            cropped = art.crop(art.getbbox())
            preview.paste(cropped, (x - cropped.width // 2, y - cropped.height // 2), cropped)
            draw.text((x, y + 42), animal.title(), anchor="mt", fill=(223, 226, 234))
    (root / "build").mkdir(exist_ok=True)
    preview.save(root / "build/talisman-preview.png")


if __name__ == "__main__":
    main()
