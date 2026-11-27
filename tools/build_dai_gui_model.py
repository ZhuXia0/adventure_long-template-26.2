"""Authoring pipeline for the Dai Gui boss model.

  geometry (this file)  ->  docs/dai_gui.bbmodel  ->  DaiGuiModel.java
                                    ^
                          Blockbench edits land here

Workflow when reshaping the boss: open docs/dai_gui.bbmodel in Blockbench (Java Entity format),
move/add cubes, save, then run `python tools/bbmodel_to_java.py` to regenerate the Java model and
`python tools/build_dai_gui_model.py --preview-only` to refresh the previews.
"""
import argparse
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFont

import bbmodel_io

ROOT = Path(__file__).resolve().parents[1]
MODEL = ROOT / "src/client/java/com/adventure_long/client/DaiGuiModel.java"
TEXTURE = ROOT / "src/main/resources/assets/adventure_long/textures/entity/dai_gui.png"
BBMODEL = ROOT / "docs/dai_gui.bbmodel"
PREVIEW = ROOT / "docs/dai_gui_preview.png"
FONT_FILE = Path("C:/Windows/Fonts/msyh.ttc")

# Material swatches occupy 128x128 atlas cells (4 columns).
MATERIALS = [
    ("skin_red", (150, 80, 62)), ("stone_dark", (146, 120, 78)),
    ("skin_deep", (112, 58, 44)), ("stone", (198, 174, 128)),
    ("head_brown", (122, 64, 50)), ("horn_green", (46, 84, 56)),
    ("horn_dark", (28, 56, 38)), ("gold", (206, 168, 64)),
    ("skirt", (58, 78, 54)), ("skirt_edge", (36, 52, 38)),
    ("mask_tan", (196, 158, 98)), ("ivory", (226, 220, 178)),
    ("eye", (232, 32, 28)), ("mouth", (66, 26, 34)),
    ("hoof", (104, 100, 92)), ("deep", (38, 26, 24)),
]

parts = {name: {"pivot": pivot, "boxes": []} for name, pivot in [
    ("body", (0, 35, 1)), ("head", (0, 17, -12)),
    ("left_horn", (5, 14, -7)), ("right_horn", (-5, 14, -7)),
    ("left_arm", (12, 27, -1)), ("right_arm", (-12, 27, -1)),
    ("left_leg", (8, 56, 1)), ("right_leg", (-8, 56, 1)),
    ("skirt", (0, 49, 1)),
]}


def box(part, x, y, z, w, h, depth, material):
    assert w > 0 and h > 0 and depth > 0
    # 80 model units = the 5-block collision box; horns are allowed to peek above it.
    assert parts[part]["pivot"][1] + y + h <= 88, (part, y, h)
    parts[part]["boxes"].append((x, y, z, w, h, depth, material))


def pair(part, sign, near, far, y, z, h, depth, material):
    box(part, near if sign > 0 else -far, y, z, far - near, h, depth, material)


def build():
    # ---- torso: inverted triangle wearing carved stone plates, per the concept sheets.
    #      Stone (3) is the armour, red-brown hide (0) is the arms and legs, black is the sash.
    box("body", -13, -14, -9, 26, 12, 18, 3)      # upper chest, world 21..33
    box("body", -11, -2, -8, 22, 8, 16, 3)        # mid chest, world 33..41
    box("body", -7, 6, -7, 14, 10, 14, 1)         # waist, world 41..51
    box("body", -11, -17, 3, 22, 9, 9, 1)         # hunched upper back
    box("body", -9, -16, 10, 18, 12, 7, 1)        # hump: adds depth so the profile is round, not a slab
    box("body", -7, -7, 13, 14, 10, 5, 1)         # lower hump
    box("body", -5, 3, 11, 10, 7, 4, 1)           # small of the back
    # pauldrons: carved stone plates over the inner half of each deltoid, rim stepping out
    box("body", 12, -16, -9, 8, 7, 20, 3)         # left pauldron cap
    box("body", 12, -10, -9, 8, 5, 19, 1)         # left pauldron under-plate
    box("body", 19, -14, -7, 3, 9, 17, 3)         # left pauldron rim
    box("body", -20, -16, -9, 8, 7, 20, 3)        # right pauldron cap
    box("body", -20, -10, -9, 8, 5, 19, 1)        # right pauldron under-plate
    box("body", -22, -14, -7, 3, 9, 17, 3)        # right pauldron rim
    box("body", 13, -13, -8, 5, 13, 16, 0)        # left shoulder (hide showing under the plate)
    box("body", -18, -13, -8, 5, 13, 16, 0)       # right shoulder
    box("body", -11, -12, -14, 9, 9, 5, 3)        # left pec plate
    box("body", 2, -12, -14, 9, 9, 5, 3)          # right pec plate
    box("body", -1, -12, -15, 2, 9, 3, 1)         # sternum groove
    box("body", -13, -13, -8, 3, 11, 16, 1)       # left chest side shadow
    box("body", 10, -13, -8, 3, 11, 16, 1)        # right chest side shadow
    box("body", -11, -3, -13, 22, 2, 4, 1)        # shadow under the pecs
    for x in (-6, 1):                             # six abdominal plates
        for y in (6, 11, 16):
            box("body", x, y, -11, 5, 4, 4, 3)
    # broken-rock patchwork across the shoulder blades (red and green in the sheet)
    box("body", -9, -18, 6, 8, 7, 6, 2)
    box("body", 1, -18, 6, 6, 7, 6, 9)
    box("body", -13, -12, 8, 5, 6, 4, 9)
    box("body", 8, -12, 8, 5, 6, 4, 2)
    box("body", -8, 16, -10, 16, 5, 19, 10)       # wide black waist sash
    box("body", -8, 21, -7, 16, 4, 14, 8)         # hips under the skirt
    for x in (-6, -2, 2, 5):                      # sash studs
        box("body", x, 17, -11, 1, 1, 1, 1)

    # golden mane collar spilling over the chest and back
    box("body", -14, -16, -13, 28, 7, 5, 10)      # collar over the chest
    box("body", -13, -17, 5, 26, 10, 6, 10)       # collar over the back
    box("body", 14, -15, -9, 6, 17, 20, 10)       # left shoulder mane
    box("body", -20, -15, -9, 6, 17, 20, 10)      # right shoulder mane
    box("body", 14, -17, -4, 5, 6, 10, 10)        # upper mane pads
    box("body", -19, -17, -4, 5, 6, 10, 10)
    for x in (-17, -10, 7, 14):
        box("body", x, -21, -5, 3, 6, 4, 10)      # crest spikes

    # ---- head: wolf skull geometry, painted from the character sheets: red-brown hide,
    # a carved tan lion mask over the brow and muzzle, jade horns, red eyes.
    box("head", -7, -8, -12, 14, 11, 10, 4)        # cranium, world 9..20, z -12..-2
    box("head", -6, -10, -10, 12, 2, 8, 4)         # occiput step, world 7..9, z -10..-2
    box("head", -4, 2, -18, 8, 7, 7, 10)           # muzzle mask, world 19..26, z -18..-11
    box("head", -3, 8, -17, 6, 2, 5, 4)            # underside of the jaw, world 25..27
    box("head", -3, 2, -19, 6, 2, 1, 10)           # nose plate, world 19..21
    box("head", -2, 3, -20, 1, 1, 1, 15)           # nostrils
    box("head", 1, 3, -20, 1, 1, 1, 15)
    # mask band: tan carving only across the brow, forehead above stays red-brown hide
    box("head", -7, -4, -13, 14, 3, 3, 10)         # brow mask band, world 13..16
    box("head", -5, -9, -12, 10, 5, 1, 4)          # forehead plate, world 8..13, red-brown
    box("head", -7, -3, -14, 14, 1, 1, 7)          # bright gold rim
    box("head", -7, -2, -13, 14, 1, 1, 15)         # brow shadow, world 15..16
    box("head", -1, -8, -14, 2, 5, 1, 10)          # central ridge
    box("head", -1, -10, -14, 2, 2, 1, 7)          # forehead gem, world 7..9
    # eyes: slanted red almonds in dark sockets, at the cranium/muzzle junction
    for x in (-7, 3):
        box("head", x, -1, -13, 4, 3, 1, 15)       # sockets, world 16..19
    box("head", -6, -1, -14, 3, 1, 1, 12)          # left eye, outer top
    box("head", -6, 0, -14, 4, 1, 1, 12)           # left eye, lower row
    box("head", -3, 1, -14, 1, 1, 1, 12)
    box("head", 3, -1, -14, 3, 1, 1, 12)           # right eye, outer top
    box("head", 2, 0, -14, 4, 1, 1, 12)            # right eye, lower row
    box("head", 2, 1, -14, 1, 1, 1, 12)
    # maw: small and low on the muzzle front, as requested
    box("head", -3, 4, -19, 6, 4, 1, 13)           # cavity, world 21..25
    box("head", -4, 3, -20, 8, 1, 1, 4)            # top lip, world 20..21
    box("head", -4, 8, -20, 8, 1, 1, 4)            # bottom lip, world 25..26
    box("head", -4, 4, -20, 1, 4, 1, 4)            # lip edges
    box("head", 3, 4, -20, 1, 4, 1, 4)
    for x in (-2, -1, 0, 1):
        box("head", x, 4, -20, 1, 1, 1, 11)        # upper incisors
    box("head", -4, 3, -20, 2, 3, 1, 11)           # left canine: thicker and longer than the rest
    box("head", 2, 3, -20, 2, 3, 1, 11)            # right canine
    for x in (-1, 0, 1):
        box("head", x, 7, -20, 1, 1, 1, 11)        # lower teeth
    box("head", -4, 7, -20, 1, 2, 1, 11)           # lower tusks pointing up at the corners
    box("head", 3, 7, -20, 1, 2, 1, 11)

    # neck: dark-green mass joining the skull to the trapezius, so the face is not a floating plate
    box("head", -6, 3, -6, 12, 12, 7, 4)           # skull back, world 20..32
    box("head", -5, 8, -11, 10, 5, 9, 4)           # throat, world 25..30

    # gold mane ruff behind the cranium: wider than the head, jagged at the edge, running
    # back into the trapezius so the gold reads as fur around a wolf skull, not a helmet
    box("head", -9, -9, -2, 18, 16, 10, 10)        # mane mass, world 8..24, z -2..8
    box("head", -7, -7, 7, 14, 14, 6, 10)          # nape, z 7..13
    for sign in (1, -1):
        box("head", 9 if sign > 0 else -12, -6, -1, 3, 6, 7, 10)     # tufts at the outer edge
        box("head", 10 if sign > 0 else -13, 0, 0, 3, 7, 6, 10)
        box("head", 9 if sign > 0 else -12, 7, 1, 3, 6, 5, 10)

    # trapezius: golden muscle sloping from the skull down to the shoulders (body bone,
    # so a head nod does not drag the whole shoulder girdle with it)
    box("body", -8, -11, -11, 16, 11, 8, 10)       # under-chin neck, world 24..35
    for sign in (1, -1):
        box("body", 10 if sign > 0 else -17, -17, -11, 7, 15, 10, 10)
        box("body", 14 if sign > 0 else -20, -12, -9, 6, 10, 9, 10)
        box("body", 17 if sign > 0 else -22, -8, -7, 5, 6, 8, 10)
        box("body", 10 if sign > 0 else -16, -21, -10, 6, 4, 8, 15)

    # ---- horns: tall dark-green crescents rising from the top of the crest, leaning out
    # from the base and curling back in at the tip; about four fifths of a face above the dome
    for sign, name in ((1, "left_horn"), (-1, "right_horn")):
        for near, far, y, z, h, depth, mat in [
            (-2, 3, -4, -3, 6, 7, 5),   # base, sunk into the dome, world 10..16
            (-1, 4, -9, -3, 5, 7, 5),   # world 5..10
            (0, 4, -14, -2, 5, 6, 5),   # world 0..5
            (0, 3, -19, -1, 5, 4, 5),   # world -5..0
            (-1, 1, -23, 0, 4, 3, 5),   # tip, world -9..-5
        ]:
            pair(name, sign, near, far, y, z, h, depth, mat)

    # ---- arms: long forelimbs hanging to the knees, oversized fists, knuckle claws
    for sign, name in ((1, "left_arm"), (-1, "right_arm")):
        for near, far, y, z, h, depth, mat in [
            (1, 13, -5, -9, 16, 20, 0),   # deltoid, kept below the jaw so the head reads above it
            (2, 12, 4, -7, 15, 15, 0),    # upper arm
            (2, 11, 17, -8, 4, 18, 0),    # elbow band
            (2, 11, 19, -7, 17, 15, 0),   # forearm, narrower: the arm tapers toward the fist
            (1, 12, 32, -8, 4, 17, 7),    # gold armlet
            (0, 13, 35, -9, 13, 19, 0),   # fist
            (1, 15, 41, -8, 5, 17, 0),    # knuckle shelf
        ]:
            pair(name, sign, near, far, y, z, h, depth, mat)
        for near in (-1, 3, 7):                      # knuckle plates
            pair(name, sign, near, near + 3, 44, -13, 4, 4, 14)
        for near in (0, 4, 8):                       # claws
            pair(name, sign, near, near + 2, 47, -14, 3, 3, 14)
        pair(name, sign, -4, 0, 36, -8, 6, 6, 2)     # thumb
        pair(name, sign, 3, 10, 4, -8, 7, 17, 2)     # bicep bulge
        pair(name, sign, 0, 2, 22, -7, 12, 14, 2)    # forearm sheen
        for z in (-6, 0, 6):                         # arm veins
            pair(name, sign, 3, 10, 10, z, 1, 1, 2)
        pair(name, sign, 0, 14, 24, -10, 9, 19, 7)   # gold scale bracer over the lower forearm
        pair(name, sign, 0, 14, 23, -11, 2, 21, 1)   # bracer rim

    # ---- legs: short, thick, planted, dark three-clawed feet
    for name in ("left_leg", "right_leg"):
        for b in [
            (-5, 2, -7, 10, 11, 14, 0),
            (-5, 13, -8, 10, 4, 16, 2),
            (-4, 17, -6, 8, 2, 13, 1),
            (-6, 19, -9, 12, 5, 18, 0),
            (-5, 22, -13, 10, 2, 4, 14),
        ]:
            box(name, *b)
        for cx in (-6, -2, 2):                       # three claws per foot
            box(name, cx, 21, -16, 4, 3, 3, 15)
        box(name, -6, 18, -7, 12, 2, 14, 7)          # gold anklet

    # ---- skirt: short dark-green battle skirt with gold trim, torn hem, thighs left visible
    for b in [
        (-9, 6, -8, 18, 3, 15, 9),
        (-3, 5, -9, 6, 4, 3, 7),
        (-8, 9, -9, 7, 8, 4, 8), (1, 9, -9, 7, 8, 4, 8),
        (-11, 9, -5, 3, 9, 11, 9), (8, 9, -5, 3, 9, 11, 9),
        (-8, 9, 3, 16, 9, 4, 8),
        (-8, 16, -9, 7, 2, 4, 7), (1, 16, -9, 7, 2, 4, 7),
    ]:
        box("skirt", *b)
    for x, w, h in [(-9, 4, 3), (-4, 3, 2), (0, 4, 3), (5, 4, 2)]:   # ragged hem
        box("skirt", x, 17, -8, w, h, 4, 9)
    for x, w in [(-8, 5), (2, 5)]:                                    # torn back hem
        box("skirt", x, 18, 3, w, 2, 3, 9)


# ---------------------------------------------------------------- texture atlas

def atlas():
    import random
    random.seed(86026)
    image = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    for index, (name, color) in enumerate(MATERIALS):
        ox, oy = (index % 4) * 128, (index // 4) * 128
        draw.rectangle((ox, oy, ox + 127, oy + 127), fill=(*color, 255))
        for _ in range(240):
            x, y = ox + random.randrange(128), oy + random.randrange(128)
            tone = random.choice((-20, -12, 10, 18))
            c = tuple(max(0, min(255, v + tone)) for v in color)
            draw.rectangle((x, y, x + random.randrange(1, 5), y + random.randrange(1, 4), ), fill=(*c, 255))
        if name in ("stone", "stone_dark", "mask_tan"):
            # carved 回 key-fret carving: one hook motif per tile, plus hairline cracks
            carve = (58, 40, 24) if name != "mask_tan" else (116, 62, 26)
            for gy in range(oy + 8, oy + 128, 90):
                for gx in range(ox + 8, ox + 128, 90):
                    draw.rectangle((gx, gy, gx + 74, gy + 74), outline=(*carve, 255), width=2)
                    draw.rectangle((gx + 16, gy + 16, gx + 58, gy + 58), outline=(*carve, 255), width=2)
                    draw.line((gx + 16, gy + 37, gx + 37, gy + 16), fill=(*carve, 255), width=2)
                    draw.line((gx + 37, gy + 37, gx + 58, gy + 37), fill=(*carve, 255), width=2)
        if name == "gold":
            # hexagonal scale mail, as on the bracer in the sheet
            for y in range(oy - 4, oy + 132, 18):
                for x in range(ox - 6, ox + 140, 24):
                    shift = 12 if (y - oy) % 36 else 0
                    draw.polygon([(x + shift, y + 6), (x + shift + 10, y), (x + shift + 20, y + 6),
                                  (x + shift + 20, y + 14), (x + shift + 10, y + 20), (x + shift, y + 14)],
                                 outline=(118, 82, 24, 255))
        if name == "horn_green":
            # jade horns: horizontal growth rings
            for y in range(oy + 12, oy + 128, 26):
                draw.line((ox + 4, y, ox + 124, y + 8), fill=(20, 44, 30, 255), width=3)
        if name in ("skirt", "skirt_edge"):
            for y in range(oy + 10, oy + 128, 20):
                draw.line((ox + 2, y, ox + 126, y + 7), fill=(30, 46, 30, 255), width=2)
        if name in ("skin_red", "skin_deep"):
            for _ in range(18):
                x, y = ox + random.randrange(110), oy + random.randrange(110)
                draw.line((x, y, x + random.randrange(4, 16), y - random.randrange(1, 6)),
                          fill=(76, 34, 28, 255), width=1)
        if name == "hoof":
            for _ in range(30):
                x, y = ox + random.randrange(120), oy + random.randrange(120)
                draw.rectangle((x, y, x + random.randrange(6, 22), y + random.randrange(2, 7)),
                               fill=(74, 71, 66, 255))
    TEXTURE.parent.mkdir(parents=True, exist_ok=True)
    image.save(TEXTURE)
    return image


# ---------------------------------------------------------------- preview

LIGHT = {"north": 1.0, "south": 0.70, "west": 0.76, "east": 0.80, "up": 1.16, "down": 0.58}
INK = (58, 43, 36)
PAGE = (239, 232, 212)
PANEL = (248, 243, 226)


def _font(size):
    return ImageFont.truetype(str(FONT_FILE), size) if FONT_FILE.exists() else ImageFont.load_default()


def _normalize(v):
    n = math.sqrt(sum(x * x for x in v)) or 1.0
    return tuple(x / n for x in v)


def _basis(eye):
    cam = _normalize(eye)
    right = _normalize((-cam[2], 0.0, cam[0]))
    up = _normalize((-cam[1] * right[2], cam[0] * right[2] - cam[2] * right[0], cam[1] * right[0]))
    return cam, right, up


def _dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def _paste_quad(base, atlas_img, quad, rect, light):
    xs = [p[0] for p in quad]
    ys = [p[1] for p in quad]
    bx0, by0 = math.floor(min(xs)), math.floor(min(ys))
    bw, bh = max(1, math.ceil(max(xs)) - bx0), max(1, math.ceil(max(ys)) - by0)
    p0 = (quad[0][0] - bx0, quad[0][1] - by0)
    p1 = (quad[1][0] - bx0, quad[1][1] - by0)
    p3 = (quad[3][0] - bx0, quad[3][1] - by0)
    e1 = (p1[0] - p0[0], p1[1] - p0[1])
    e2 = (p3[0] - p0[0], p3[1] - p0[1])
    det = e1[0] * e2[1] - e1[1] * e2[0]
    if abs(det) < 1e-6:
        return
    f1 = (rect[2] - rect[0], 0.0)
    f2 = (0.0, rect[3] - rect[1])
    inv = ((e2[1] / det, -e2[0] / det), (-e1[1] / det, e1[0] / det))
    m00 = f1[0] * inv[0][0] + f2[0] * inv[1][0]
    m01 = f1[0] * inv[0][1] + f2[0] * inv[1][1]
    m10 = f1[1] * inv[0][0] + f2[1] * inv[1][0]
    m11 = f1[1] * inv[0][1] + f2[1] * inv[1][1]
    c = rect[0] - (m00 * p0[0] + m01 * p0[1])
    f = rect[1] - (m10 * p0[0] + m11 * p0[1])
    patch = atlas_img.convert("RGB").transform((bw, bh), Image.AFFINE,
                                               (m00, m01, c, m10, m11, f), resample=Image.BILINEAR)
    if light != 1.0:
        patch = ImageEnhance.Brightness(patch).enhance(light)
    mask = Image.new("L", (bw, bh), 0)
    ImageDraw.Draw(mask).polygon([(q[0] - bx0, q[1] - by0) for q in quad], fill=255)
    base.paste(patch, (bx0, by0), mask)


def _scene(draw, base, atlas_img, eye, rect, scale, shift, names, ground=True):
    """Render one panel. Model y counts downward from the crown (y=0) to the feet (y=80),
    so every vertex is lifted into a y-up render space as 80 - y."""
    left, top, right_edge, bottom = rect
    cam, rv, uv = _basis(eye)
    cx = (left + right_edge) / 2
    cy = (top + bottom) / 2
    project = (lambda v: (cx + scale * (_dot(v, rv) - _dot(shift, rv)),
                          cy - scale * (_dot(v, uv) - _dot(shift, uv))))
    if ground:
        baseline = bottom - 46
        lift = baseline - cy
        project = (lambda v: (cx + scale * (_dot(v, rv) - _dot(shift, rv)),
                              cy + lift - scale * (_dot(v, uv) - _dot(shift, uv))))
        rx = scale * 30
        draw.ellipse((cx - rx, baseline - 2, cx + rx, baseline + 26), fill=(198, 185, 158))
    faces = []
    for name in names:
        part = parts[name]
        px, py, pz = part["pivot"]
        for x, y, z, w, h, dep, mat in part["boxes"]:
            x0, x1 = px + x, px + x + w
            a, b = 80 - (py + y), 80 - (py + y + h)  # a = top edge, b = bottom edge
            z0, z1 = pz + z, pz + z + dep
            quads = {
                "north": ([(x0, a, z0), (x1, a, z0), (x1, b, z0), (x0, b, z0)], (0, 0, -1)),
                "south": ([(x1, a, z1), (x0, a, z1), (x0, b, z1), (x1, b, z1)], (0, 0, 1)),
                "west": ([(x0, a, z1), (x0, a, z0), (x0, b, z0), (x0, b, z1)], (-1, 0, 0)),
                "east": ([(x1, a, z0), (x1, a, z1), (x1, b, z1), (x1, b, z0)], (1, 0, 0)),
                "up": ([(x0, a, z0), (x1, a, z0), (x1, a, z1), (x0, a, z1)], (0, 1, 0)),
                "down": ([(x0, b, z0), (x0, b, z1), (x1, b, z1), (x1, b, z0)], (0, -1, 0)),
            }
            cell_uv = bbmodel_io.face_uv(w, h, dep, (mat % 4) * 128, (mat // 4) * 128)
            for key, (pts, normal) in quads.items():
                if _dot(normal, cam) <= 0.02:
                    continue
                center = tuple(sum(p[i] for p in pts) / 4 for i in range(3))
                faces.append((_dot(center, cam), pts, cell_uv[key], key))
    for _, pts, (u0, v0, u1, v1), key in sorted(faces, key=lambda item: item[0]):
        screen = [project(p) for p in pts]
        _paste_quad(base, atlas_img, screen, (u0, v0, u1, v1), LIGHT[key])
        draw.polygon(screen, outline=INK, width=1)


def preview(atlas_img):
    width, height = 1980, 880
    canvas = Image.new("RGB", (width, height), PAGE)
    draw = ImageDraw.Draw(canvas)
    draw.text((34, 16), "地魁 Dai Gui · 设定图版三视图与特写", font=_font(34), fill=(64, 45, 36))
    panels = [
        ("正面", (0.0, 0.0, -1.0), 6.4, None, True),
        ("斜前 45°", (0.60, 0.16, -0.80), 6.1, None, True),
        ("侧面", (1.0, 0.0, 0.0), 6.2, None, True),
        ("面部特写", (0.26, 0.05, -0.97), 12.4, "head", False),
    ]
    panel_w = 470
    for index, (label, eye, scale, only, ground) in enumerate(panels):
        left = 26 + index * (panel_w + 14)
        draw.rounded_rectangle((left, 76, left + panel_w, 742), radius=12, fill=PANEL, outline=(116, 98, 74), width=2)
        draw.text((left + 16, 88), label, font=_font(22), fill=(72, 51, 38))
        names = ["head", "left_horn", "right_horn"] if only == "head" else list(parts)
        shift = (0, 0, 0)
        if only == "head":
            _, rv, uv = _basis(eye)
            xs, ys, zs, pts = [], [], [], []
            for name in names:
                pivot = parts[name]["pivot"]
                for x, y, z, w, h, dep, _ in parts[name]["boxes"]:
                    for px_ in (pivot[0] + x, pivot[0] + x + w):
                        for py_ in (80 - (pivot[1] + y), 80 - (pivot[1] + y + h)):
                            for pz_ in (pivot[2] + z, pivot[2] + z + dep):
                                xs.append(px_)
                                ys.append(py_)
                                zs.append(pz_)
                                pts.append((px_, py_, pz_))
            rv_ext = [_dot(p, rv) for p in pts]
            uv_ext = [_dot(p, uv) for p in pts]
            shift = ((min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2, (min(zs) + max(zs)) / 2)
            scale = min((panel_w - 60) / (max(rv_ext) - min(rv_ext)),
                        (652 - 100) / (max(uv_ext) - min(uv_ext)))
        _scene(draw, canvas, atlas_img, eye, (left, 84, left + panel_w, 736), scale, shift, names, ground)
    count = sum(len(p["boxes"]) for p in parts.values())
    draw.text((30, 792), f"{count} 个模型块 · 9 个骨骼 · 按设定图重做：红棕皮 + 石刻回纹胸甲/肩甲 + 石狮面甲 + 翠玉弯角 + 黑腰封 + 绿战裙 + 金鳞护腕 + 三爪蹄足",
              font=_font(18), fill=(91, 72, 56))
    draw.text((30, 822), "docs/dai_gui.bbmodel 可直接在 Blockbench（Modded Entity 格式）打开编辑；改完跑 tools/bbmodel_to_java.py 重新生成 Java 模型",
              font=_font(16), fill=(120, 99, 78))
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(PREVIEW)
    return PREVIEW


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview-only", action="store_true", help="只按现有 bbmodel 重新出图")
    args = parser.parse_args()
    if args.preview_only:
        source_parts, resolution = bbmodel_io.read_bbmodel(BBMODEL)
        parts.clear()
        parts.update(source_parts)
        image = Image.open(TEXTURE)
        print(preview(image), sum(len(p["boxes"]) for p in parts.values()))
        return
    build()
    image = atlas()
    bbmodel_io.write_bbmodel(parts, TEXTURE, BBMODEL)
    source_parts, resolution = bbmodel_io.read_bbmodel(BBMODEL)
    java = bbmodel_io.replace_model_data(MODEL.read_text(encoding="utf-8"),
                                         bbmodel_io.java_block(source_parts, resolution))
    MODEL.write_text(java, encoding="utf-8")
    parts.clear()
    parts.update(source_parts)
    preview(image)
    print(f"{sum(len(p['boxes']) for p in parts.values())} cuboids -> {BBMODEL.name}, {MODEL.name}, {PREVIEW.name}")
    import runpy
    runpy.run_path(str(Path(__file__).resolve().parent / 'build_dai_gui_gecko.py'), run_name='__main__')


if __name__ == "__main__":
    main()
