"""Blockbench .bbmodel (Java Entity format) <-> the cuboid parts dict used by the Dai Gui tools.

The .bbmodel is the hand-editable source: open docs/dai_gui.bbmodel in Blockbench, move cubes /
rename or split bones, save, then run tools/bbmodel_to_java.py to regenerate DaiGuiModel.java.
Every cube keeps its atlas cell in `uv_offset`, so a cube's "material" survives the round trip.
"""
import base64
import json
import uuid
from pathlib import Path

CELL = 128
COLS = 4
FORMAT = "modded_entity"
# Blockbench entity formats stack Y upward from the floor, while the Java model counts
# y downward from the crown over 80 units, so the two spaces differ by 80 - y.
Y_OFFSET = 80
FACE_ORDER = ("north", "east", "south", "west", "up", "down")


def new_uuid():
    return str(uuid.uuid4())


def face_uv(w, h, d, u, v):
    """Minecraft box-UV layout for one cube inside a CELLxCELL atlas cell."""
    return {
        "north": (u + d, v + d, u + d + w, v + d + h),
        "east": (u + d + w, v + d, u + 2 * d + w, v + d + h),
        "south": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
        "west": (u, v + d, u + d, v + d + h),
        "up": (u + d, v, u + d + w, v + d),
        "down": (u + d, v + d + h, u + d + w, v + 2 * d + h),
    }


def to_bbmodel(parts, texture_path, resolution=(512, 512), name="dai_gui"):
    doc = {
        "meta": {
            "format": FORMAT,
            "format_version": "1.0.0",
            "model_format": FORMAT,
            "box_uv": True,
            "animated": False,
            "angle_snap": 0,
            "variable_placeholders": "",
        },
        "name": name,
        "model_identifier": "adventure_long:dai_gui",
        "visible_box": [1, 1, 0],
        "resolution": {"width": resolution[0], "height": resolution[1]},
        "elements": [],
        "outliner": [],
        "textures": [],
        "animations": [],
        "display": {},
    }
    for part_name, part in parts.items():
        px, py, pz = part["pivot"]
        children = []
        for index, (x, y, z, w, h, dep, mat) in enumerate(part["boxes"]):
            u, v = (mat % COLS) * CELL, (mat // COLS) * CELL
            element = {
                "name": f"{part_name}_{index}",
                "box_uv": True,
                "uv_offset": [u, v],
                "rescale": False,
                "locked": False,
                "light_emission": 0,
                "render_order": "default",
                "allow_mirror_modeling": True,
                "from": [px + x, Y_OFFSET - (py + y + h), pz + z],
                "to": [px + x + w, Y_OFFSET - (py + y), pz + z + dep],
                "origin": [px, Y_OFFSET - py, pz],
                "faces": {
                    face: {"uv": list(face_uv(w, h, dep, u, v)[face]), "texture": 0}
                    for face in FACE_ORDER
                },
                "type": "cube",
                "uuid": new_uuid(),
            }
            doc["elements"].append(element)
            children.append(element["uuid"])
        doc["outliner"].append({
            "name": part_name,
            "origin": [px, Y_OFFSET - py, pz],
            "children": children,
            "uuid": new_uuid(),
            "export": True,
            "mirror_uv": False,
            "is_open": True,
            "locked": False,
        })
    if texture_path and Path(texture_path).exists():
        raw = Path(texture_path).read_bytes()
        doc["textures"].append({
            "path": "",
            "name": Path(texture_path).name,
            "folder": "entity",
            "namespace": "",
            "id": "0",
            "width": resolution[0],
            "height": resolution[1],
            "uv": [0, 0],
            "particle": True,
            "noscale": False,
            "mode": "bitmap",
            "source": "data:image/png;base64," + base64.b64encode(raw).decode("ascii"),
            "uuid": new_uuid(),
        })
    return doc


def write_bbmodel(parts, texture_path, path, **kwargs):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    doc = to_bbmodel(parts, texture_path, **kwargs)
    path.write_text(json.dumps(doc, ensure_ascii=False, indent=2), encoding="utf-8")
    return path


def material_of(u, v):
    return (int(round(v / CELL)) * COLS) + int(round(u / CELL))


def from_bbmodel(doc):
    """Return (parts, resolution) reconstructed from a .bbmodel document."""
    bones = {}
    for bone in doc.get("outliner", []):
        bones[bone["uuid"]] = bone
    parts = {}
    for element in doc.get("elements", []):
        if element.get("type", "cube") != "cube":
            continue
        bone = None
        for candidate in bones.values():
            if element["uuid"] in candidate.get("children", []):
                bone = candidate
                break
        if bone is None:
            continue
        name = bone["name"]
        origin = bone.get("origin", [0, 0, 0])
        pivot = [int(round(origin[0])), int(round(Y_OFFSET - origin[1])), int(round(origin[2]))]
        entry = parts.setdefault(name, {"pivot": tuple(pivot), "boxes": []})
        fx, fy, fz = element["from"]
        tx, ty, tz = element["to"]
        top = Y_OFFSET - ty          # model space counts y downward from the crown
        w, h, dep = tx - fx, ty - fy, tz - fz
        uv = element.get("uv_offset")
        if uv is None:
            uv = element["faces"]["north"]["uv"][:2]
        material = material_of(uv[0], uv[1])
        entry["boxes"].append((fx - pivot[0], top - pivot[1], fz - pivot[2],
                               w, h, dep, material))
    res = doc.get("resolution", {"width": 512, "height": 512})
    return parts, (int(res["width"]), int(res["height"]))


def read_bbmodel(path):
    return from_bbmodel(json.loads(Path(path).read_text(encoding="utf-8")))


def num(value):
    value = round(value, 3)
    return str(int(value)) if value == int(value) else f"{value}f"


def java_block(parts, resolution):
    lines = []
    for name, part in parts.items():
        px, py, pz = part["pivot"]
        rows = ["\t\t\t{" + ", ".join(num(v) for v in box) + "}," for box in part["boxes"]]
        lines.append(f'\t\taddPart(root, "{name}", {px}, {py}, {pz}, new float[][] {{')
        lines.extend(rows)
        lines.append("\t\t});")
    lines.append(f"\t\treturn LayerDefinition.create(mesh, {resolution[0]}, {resolution[1]});")
    return "\n".join(lines)


BEGIN = "\t\t// <<< model-data: docs/dai_gui.bbmodel >>>"
END = "\t\t// <<< end model-data >>>"


def wrap_block(block):
    return f"{BEGIN}\n{block}\n{END}"


def replace_model_data(java_text, block):
    if BEGIN in java_text:
        start = java_text.index(BEGIN)
        stop = java_text.index(END) + len(END)
        return java_text[:start] + wrap_block(block) + java_text[stop:]
    # First adoption: splice the generated data between `var root = ...` and the LayerDefinition line.
    anchor = "var root = mesh.getRoot();"
    head_at = java_text.index(anchor) + len(anchor)
    tail_at = java_text.index("return LayerDefinition.create", head_at)
    line_end = java_text.index("\n", tail_at)
    return java_text[:head_at] + "\n" + wrap_block(block) + java_text[line_end:]
