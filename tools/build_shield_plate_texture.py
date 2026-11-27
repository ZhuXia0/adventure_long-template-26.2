"""Generate the circular 128x128 shield atlas and matching solid 3D models."""
from pathlib import Path
import json
import runpy

from PIL import Image, ImageDraw

PROJECT = Path(__file__).resolve().parents[1]
ASSETS = PROJECT / "src/main/resources/assets/adventure_long"
ART = PROJECT / "pixel-art/ludwig-golden-shield/build.py"
TEXTURE = ASSETS / "textures/item/ludwig_golden_shield_plate.png"
ROOSTER_TEXTURE = ASSETS / "textures/item/ludwig_golden_shield_plate_rooster.png"


def surface(uv):
    return {"uv": [round(value, 4) for value in uv], "texture": "#shield"}


def display(blocking):
    # The blocking transforms differ from the idle transforms in vanilla.
    # Minecraft's ShieldItem still supplies the use animation and damage rules.
    idle = {
        "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [5, 2, -2], "scale": [1, 1, 1]},
        "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [5, 2, 4], "scale": [1, 1, 1]},
        "firstperson_righthand": {"rotation": [0, 180, 5], "translation": [-10, 1.75, -10], "scale": [1.25, 1.25, 1.25]},
        "firstperson_lefthand": {"rotation": [0, 180, 5], "translation": [10, 0, -10], "scale": [1.25, 1.25, 1.25]},
    }
    if blocking:
        idle.update({
            "thirdperson_righthand": {"rotation": [45, 155, 0], "translation": [-3.49, 7, -2], "scale": [1, 1, 1]},
            "thirdperson_lefthand": {"rotation": [45, 155, 0], "translation": [5.51, 7, 2.5], "scale": [1, 1, 1]},
            "firstperson_righthand": {"rotation": [0, 180, -5], "translation": [-15, 3.25, -11], "scale": [1.25, 1.25, 1.25]},
            "firstperson_lefthand": {"rotation": [0, 180, -5], "translation": [5, 5, -11], "scale": [1.25, 1.25, 1.25]},
        })
    idle["gui"] = {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]}
    idle["fixed"] = {"rotation": [0, 180, 0], "translation": [0, 0, -2], "scale": [0.65, 0.65, 0.65]}
    idle["ground"] = {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.35, 0.35, 0.35]}
    return idle


def build():
    runpy.run_path(str(ART))["build"]()
    front = Image.open(ART.with_name("shield_face.png")).convert("RGBA")
    if front.size != (64, 64):
        raise ValueError(f"Expected a 64x64 shield face, got {front.size}")

    atlas = Image.new("RGBA", (128, 128))
    atlas.alpha_composite(front, (0, 0))
    back = Image.new("RGBA", (64, 64))
    d = ImageDraw.Draw(back)
    d.ellipse((2, 2, 61, 61), fill="#493016")
    d.ellipse((4, 3, 59, 58), fill="#9a6818")
    d.ellipse((7, 6, 56, 55), fill="#4b3626")
    d.line((12, 15, 51, 48), fill="#795432", width=6)
    d.line((51, 15, 12, 48), fill="#795432", width=6)
    d.rectangle((23, 27, 40, 36), fill="#a47131", outline="#d3a04b", width=2)
    atlas.alpha_composite(back, (64, 0))
    d = ImageDraw.Draw(atlas)
    d.rectangle((0, 64, 15, 79), fill="#a66f15")
    d.rectangle((0, 64, 15, 66), fill="#e0b341")
    d.rectangle((16, 64, 31, 79), fill="#674322")
    d.rectangle((19, 64, 28, 79), fill="#9d6931")
    TEXTURE.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(TEXTURE)
    rooster_atlas = atlas.copy()
    rooster_atlas.paste(Image.open(ART.with_name("shield_face_rooster.png")).convert("RGBA"), (0, 0))
    rooster_atlas.save(ROOSTER_TEXTURE)

    # Each row follows the opaque circular silhouette. Rectangular side faces
    # on the old model caused a detached vertical line and a paper-thin edge.
    rows = []
    alpha = front.getchannel("A")
    for y in range(64):
        xs = [x for x in range(64) if alpha.getpixel((x, y)) > 0]
        if not xs:
            continue
        left, right = min(xs), max(xs) + 1
        x0, x1 = left / 4, right / 4
        y0, y1 = (63 - y) / 4, (64 - y) / 4
        u0, u1 = left / 8, right / 8
        v0, v1 = y / 8, (y + 1) / 8
        rows.append({
            "from": [x0, y0, 7.5], "to": [x1, y1, 9.5],
            "faces": {
                "north": surface([8 + u0, v0, 8 + u1, v1]),
                "south": surface([u0, v0, u1, v1]),
                "east": surface([0, 8, 2, 10]),
                "west": surface([0, 8, 2, 10]),
                "up": surface([0, 8, 2, 10]),
                "down": surface([0, 8, 2, 10]),
            },
        })
    grip = {"from": [7, 5, 3.5], "to": [9, 11, 7.5],
            "faces": {face: surface([2, 8, 4, 10]) for face in
                      ("north", "south", "east", "west", "up", "down")}}
    for rooster in (False, True):
        for blocking in (False, True):
            texture_name = "ludwig_golden_shield_plate_rooster" if rooster else "ludwig_golden_shield_plate"
            texture_id = f"adventure_long:item/{texture_name}"
            model = {"gui_light": "front", "ambientocclusion": False,
                     "textures": {"shield": texture_id, "particle": texture_id},
                     "elements": rows + [grip], "display": display(blocking)}
            suffix = ("_rooster" if rooster else "") + ("_blocking" if blocking else "")
            path = ASSETS / f"models/item/ludwig_golden_shield{suffix}.json"
            path.write_text(json.dumps(model, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return TEXTURE


if __name__ == "__main__":
    print(build())
