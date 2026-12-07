"""Build inventory icons and extract wearable geometry from the West Demon's model."""

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/adventure_long"
PREVIEWS = ROOT / "build/hsi-wu-equipment"
sys.path.insert(0, str(Path.home() / ".codex/skills/pixel-art-studio/scripts"))
from pixelstudio import Sprite


def wearable_model(name, roots, scale, anchor):
    boss = json.loads((ASSETS / "geckolib/models/entity/hsi_wu.geo.json").read_text(encoding="utf-8"))
    source = boss["minecraft:geometry"][0]
    description = {**source["description"], "identifier": f"geometry.{name}"}
    bones = [{"name": "armorBody", "pivot": [0, 24, 0]}]
    offsets = {}
    for bone in source["bones"]:
        name_in_model = bone["name"]
        root = roots.get(name_in_model)
        if root is not None:
            bone["parent"] = "armorBody"
            offset = [target - original * scale for target, original in zip(anchor(name_in_model), root)]
        elif bone.get("parent") in offsets:
            offset = offsets[bone["parent"]]
        else:
            continue

        def transform(point):
            return [round(value * scale + shift, 5) for value, shift in zip(point, offset)]

        bone["pivot"] = transform(bone["pivot"])
        for cube in bone.get("cubes", []):
            cube["origin"] = transform(cube["origin"])
            cube["size"] = [round(size * scale, 5) for size in cube["size"]]
            if "pivot" in cube:
                cube["pivot"] = transform(cube["pivot"])
            if "inflate" in cube:
                cube["inflate"] *= scale
        bones.append(bone)
        offsets[name_in_model] = offset
    target = ASSETS / f"geckolib/models/armor/{name}.geo.json"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps({"format_version": boss["format_version"],
                                  "minecraft:geometry": [{"description": description, "bones": bones}]},
                                 separators=(",", ":")) + "\n", encoding="utf-8")


INK = "#192337"
DEEP = "#334961"
BLUE = "#57788f"
TEAL = "#489f9e"
MINT = "#93d8c8"
PALE = "#f2dba9"


def wings_icon():
    sprite = Sprite(32, 32, palette=[INK, DEEP, BLUE, TEAL, MINT])
    for side in (-1, 1):
        def points(coords):
            return [(15 + side * x, y) for x, y in coords]

        def line(start, end, color):
            origin, destination = points((start, end))
            sprite.line(*origin, *destination, color)

        sprite.polygon(points([(1, 18), (3, 12), (7, 8), (13, 5), (14, 7), (12, 12),
                               (12, 19), (9, 17), (8, 22), (5, 21), (3, 25)]), INK)
        sprite.polygon(points([(2, 18), (5, 12), (8, 9), (13, 6), (11, 12), (11, 17),
                               (9, 15), (7, 20), (5, 19), (3, 22)]), DEEP)
        sprite.polygon(points([(3, 17), (6, 12), (12, 7), (10, 12), (10, 15), (8, 13),
                               (7, 18), (5, 16), (4, 20)]), TEAL)
        line((3, 18), (8, 10), BLUE)
        line((8, 10), (12, 7), MINT)
        line((7, 12), (7, 17), BLUE)
        line((9, 10), (10, 13), BLUE)
    sprite.rect(14, 16, 16, 21, INK)
    sprite.line(15, 17, 15, 20, BLUE)
    return sprite


def core_icon():
    sprite = Sprite(32, 32, palette=[INK, DEEP, BLUE, TEAL, MINT, PALE])
    sprite.polygon([(16, 3), (20, 6), (22, 10), (26, 12), (27, 17), (24, 23), (18, 28),
                    (13, 28), (7, 24), (4, 18), (5, 13), (10, 10), (11, 6)], INK)
    sprite.polygon([(16, 5), (20, 9), (21, 12), (25, 14), (25, 18), (22, 23), (17, 26),
                    (13, 26), (8, 22), (6, 17), (7, 14), (11, 12), (12, 8)], BLUE)
    sprite.polygon([(16, 7), (19, 11), (22, 15), (22, 19), (17, 23), (13, 23), (9, 19),
                    (9, 15), (13, 12)], TEAL)
    sprite.polygon([(15, 10), (18, 14), (19, 17), (16, 21), (13, 20), (11, 17), (12, 14)], MINT)
    sprite.polygon([(15, 12), (17, 16), (15, 18), (13, 16)], PALE)
    sprite.line(10, 21, 15, 25, DEEP)
    sprite.line(17, 25, 23, 20, DEEP)
    return sprite


def shard_icon():
    sprite = Sprite(32, 32, palette=[INK, DEEP, BLUE, TEAL, MINT, PALE])
    sprite.polygon([(7, 6), (21, 3), (26, 8), (25, 13), (27, 17), (23, 25), (18, 28),
                    (6, 25), (5, 19), (7, 14), (4, 10)], INK)
    sprite.polygon([(8, 7), (21, 5), (24, 9), (23, 14), (25, 17), (21, 24), (17, 26),
                    (8, 23), (7, 19), (9, 14), (6, 10)], BLUE)
    sprite.polygon([(8, 7), (21, 5), (24, 9), (21, 10), (18, 8), (8, 10), (6, 10)], MINT)
    sprite.polygon([(7, 19), (10, 20), (20, 22), (25, 17), (21, 24), (17, 26), (8, 23)], DEEP)
    for y in (12, 15, 18):
        sprite.rect(10, y, 20, y + 1, TEAL)
        sprite.line(10, y, 20, y, PALE)
    return sprite


def flute_icon():
    sprite = Sprite(32, 32, palette=[INK, DEEP, BLUE, TEAL, MINT, PALE])
    sprite.polygon([(3, 22), (6, 19), (8, 20), (20, 8), (20, 6), (24, 2), (28, 3),
                    (30, 7), (26, 11), (24, 11), (12, 23), (12, 25), (8, 29), (4, 27)], INK)
    sprite.polygon([(5, 23), (8, 21), (22, 8), (22, 6), (25, 3), (28, 5), (28, 7),
                    (25, 10), (24, 10), (10, 24), (10, 25), (8, 27), (5, 26)], TEAL)
    sprite.line(9, 24, 23, 10, DEEP)
    sprite.line(7, 22, 25, 4, MINT)
    for x, y in ((11, 20), (14, 17), (17, 14), (20, 11)):
        sprite.rect(x, y, x + 1, y + 1, INK)
    sprite.line(5, 23, 7, 25, PALE)
    sprite.line(8, 21, 10, 23, PALE)
    sprite.line(22, 7, 24, 9, PALE)
    sprite.rect(25, 5, 26, 6, INK)
    return sprite


def main():
    source = json.loads((ASSETS / "geckolib/models/entity/hsi_wu.geo.json").read_text(encoding="utf-8"))
    pivots = {bone["name"]: bone["pivot"] for bone in source["minecraft:geometry"][0]["bones"]}
    wing_names = ("left_wing_root", "right_wing_root")
    wearable_model("hsi_wu_wings", {name: pivots[name] for name in wing_names}, .86,
                   lambda name: (3.05 if name.startswith("left") else -3.05, 22, 2.65))
    wearable_model("hsi_wu_tail", {"tail": pivots["tail"]}, .85, lambda name: (0, 12, 2.2))
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    for name, draw in (("hsi_wu_wings", wings_icon), ("hsi_wu_sky_core", core_icon),
                       ("qian_stone_shard", shard_icon), ("flute_demon_chi", flute_icon)):
        sprite = draw()
        sprite.save_png(str(ASSETS / f"textures/item/{name}.png"))
        sprite.save_png(str(PREVIEWS / f"{name}.png"), scale=6, bg="#40454e")


if __name__ == "__main__":
    main()
