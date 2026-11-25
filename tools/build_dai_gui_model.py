"""Build Dai Gui's Java cuboid model, 512px palette atlas, and offline three-view preview.

The supplied character image is used as a shape and colour reference. This script
does not trace or redistribute it. Every preview cuboid also exists in the Java model.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import math
import random

ROOT = Path(__file__).resolve().parents[1]
MODEL = ROOT / "src/client/java/com/adventure_long/client/DaiGuiModel.java"
TEXTURE = ROOT / "src/main/resources/assets/adventure_long/textures/entity/dai_gui.png"
PREVIEW = ROOT / "docs/dai_gui_preview.png"

# Material swatches occupy 128x128 atlas cells. Each cube's unwrapped UV fits a cell.
MATERIALS = [
    ("rust_skin", (143, 56, 43)), ("shadow_skin", (104, 40, 35)),
    ("raised_skin", (174, 74, 51)), ("ochre", (178, 124, 42)),
    ("lion_face", (26, 60, 45)), ("horn_green", (28, 68, 44)),
    ("horn_tip", (118, 103, 43)), ("gold", (207, 167, 42)),
    ("skirt", (18, 52, 40)), ("skirt_edge", (47, 83, 52)),
    ("mane", (166, 137, 36)), ("ivory", (222, 216, 167)),
    ("eye", (237, 25, 22)), ("mouth", (24, 21, 22)),
    ("claw", (97, 45, 39)), ("deep_shadow", (50, 34, 29)),
]

parts = {name: {"pivot": pivot, "boxes": []} for name, pivot in [
    ("body", (0, 35, 1)), ("head", (0, 17, -12)),
    ("left_horn", (8, 14, -7)), ("right_horn", (-8, 14, -7)),
    ("left_arm", (14, 27, -1)), ("right_arm", (-14, 27, -1)),
    ("left_leg", (7, 56, 1)), ("right_leg", (-7, 56, 1)),
    ("skirt", (0, 49, 1)),
]}

def box(part, x, y, z, w, h, depth, material):
    assert w > 0 and h > 0 and depth > 0
    assert 0 <= parts[part]["pivot"][1] + y
    assert parts[part]["pivot"][1] + y + h <= 80, (part, y, h)
    parts[part]["boxes"].append((x, y, z, w, h, depth, material))

def pair(part, sign, near, far, y, z, h, depth, material):
    box(part, near if sign > 0 else -far, y, z, far-near, h, depth, material)

# Hunched chest, high back, layered abdomen, exposed brick-red shoulder muscles.
for b in [
    (-12,-14,-7,24,27,16,0), (-15,-17,-10,30,16,20,0),
    (-13,-21,1,26,12,13,1), (-10,-19,-14,20,14,10,2),
    (-10,-3,-9,20,13,5,3), (-8,7,-6,16,8,8,1),
    (-17,-15,-5,5,16,13,2), (12,-15,-5,5,16,13,2),
    (-12,-19,-12,24,4,4,1), (-10,0,7,20,9,3,1),
    (-11,-22,9,22,9,4,10), (-9,-19,12,18,8,3,10),
]: box("body", *b)
for x in range(-8, 9, 4):
    box("body", x, -20 + abs(x)//4, 15, 2, 3, 1, 7)
for x in (-9, 7):
    box("body", x, -16, -10, 2, 8, 2, 3)

# Stone-lion muzzle, separate brow ridges, eyelids, nose, open jaw and individual teeth.
for b in [
    (-10,-8,-8,20,17,17,0), (-9,-5,-11,18,12,7,4),
    (-8,-8,-11,16,5,6,3), (-11,-1,-7,5,9,10,4), (6,-1,-7,5,9,10,4),
    (-8,3,-15,16,8,7,3), (-7,9,-17,14,5,5,13),
    (-8,13,-15,16,4,8,3), (-5,3,-18,10,5,5,4),
    (-4,5,-20,8,4,3,15), (-2,6,-21,4,2,2,3),
    (-11,-7,-1,3,10,7,10), (8,-7,-1,3,10,7,10),
    (-7,-10,-4,14,4,6,10), (-9,7,-11,4,6,5,3), (5,7,-11,4,6,5,3),
]: box("head", *b)
for sign in (-1,1):
    x = -7 if sign < 0 else 4
    box("head", x-1, -2, -16, 5, 5, 2, 15)  # socket
    box("head", x, -1, -18, 3, 3, 2, 7)    # gold rim
    box("head", x+1, 0, -19, 2, 2, 1, 12)  # red pupil
    box("head", x-1, -4, -17, 5, 2, 3, 3)  # heavy brow
    box("head", x, 10, -18, 2, 4, 2, 11)   # fang
for x in (-5,-2,2,5):
    box("head", x, 9, -18, 2, 3, 1, 11)

# Horns are independent bones. Their staggered segments turn outward then backward.
for sign, name in ((1,"left_horn"),(-1,"right_horn")):
    for near, far, y, z, h, depth, mat in [
        (0,6,-3,-2,6,8,6), (2,8,-7,-1,6,7,5),
        (4,10,-11,1,6,6,5), (6,11,-13,4,4,5,5),
        (7,11,-13,7,3,6,6), (8,10,-13,11,2,4,6),
    ]: pair(name, sign, near, far, y, z, h, depth, mat)
    pair(name, sign, 0, 6, -2, -3, 2, 9, 7)

# Long forelimbs end in oversized fists, separate knuckles and thumb claws.
for sign, name in ((1,"left_arm"),(-1,"right_arm")):
    for near, far, y, z, h, depth, mat in [
        (0,9,-2,-5,12,12,2), (1,10,7,-6,12,13,0),
        (2,9,17,-5,8,11,1), (1,10,22,-6,12,12,0),
        (0,11,31,-7,4,14,7), (1,10,35,-7,2,14,10),
        (-1,12,37,-9,10,17,0), (1,11,45,-10,4,17,1),
        (4,9,3,-7,4,3,1), (1,5,14,-7,6,3,2),
        (6,10,25,-8,6,3,2),
    ]: pair(name, sign, near, far, y, z, h, depth, mat)
    for near in (0,4,8):
        pair(name, sign, near, near+3, 43, -11, 6, 4, 14)
        pair(name, sign, near, near+2, 48, -12, 3, 3, 1)
    pair(name, sign, -3, 1, 39, -5, 8, 8, 2)  # thumb
    for z in (-6,-2,2): pair(name, sign, 1, 10, 32, z, 1, 1, 6)

# Short powerful hind legs and split hoof toes.
for name in ("left_leg", "right_leg"):
    for b in [
        (-6,0,-5,12,12,13,0), (-5,9,-6,10,9,12,1),
        (-5,17,-6,10,6,12,0), (-6,20,-10,12,4,17,0),
        (-5,22,-11,5,2,7,14), (1,22,-11,5,2,7,14),
        (-6,12,-8,3,6,5,2), (3,12,-8,3,6,5,2),
    ]: box(name, *b)
    box(name, -6, 16, -7, 12, 2, 12, 7)

# Layered green battle skirt: belt, overlapping front flaps, side panels and gold seam.
for b in [
    (-12,0,-7,24,5,16,8), (-13,0,-8,26,2,17,7),
    (-11,4,-9,10,12,5,8), (1,4,-9,10,12,5,8),
    (-12,4,4,8,13,6,9), (4,4,4,8,13,6,9),
    (-3,4,-10,6,10,4,9), (-11,14,-10,10,2,5,9),
    (1,14,-10,10,2,5,9), (-12,5,-8,2,10,13,10),
    (10,5,-8,2,10,13,10),
]: box("skirt", *b)

def fmt(value):
    return str(int(value)) if int(value) == value else str(value) + "f"

def java_model():
    blocks = []
    for name, part in parts.items():
        px,py,pz = part["pivot"]
        rows = ["\t\t\t{" + ", ".join(fmt(v) for v in b) + "}," for b in part["boxes"]]
        blocks.append(f'\t\taddPart(root, "{name}", {px}, {py}, {pz}, new float[][] {{\n' + "\n".join(rows) + "\n\t\t});")
    return """package com.adventure_long.client;

import com.adventure_long.DaiGuiEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by tools/build_dai_gui_model.py; edits to geometry belong there. */
public final class DaiGuiModel extends EntityModel<DaiGuiRenderState> {
    private final ModelPart rootPart;
    private final ModelPart body, head, leftArm, rightArm, leftLeg, rightLeg, leftHorn, rightHorn, skirt;

    public DaiGuiModel(ModelPart root) {
        super(root);
        rootPart = root;
        body = root.getChild("body"); head = root.getChild("head");
        leftArm = root.getChild("left_arm"); rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg"); rightLeg = root.getChild("right_leg");
        leftHorn = root.getChild("left_horn"); rightHorn = root.getChild("right_horn");
        skirt = root.getChild("skirt");
    }

    private static void addPart(PartDefinition root, String name, int px, int py, int pz, float[][] boxes) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (float[] b : boxes) {
            int material = (int)b[6];
            builder.texOffs((material % 4) * 128, (material / 4) * 128)
                .addBox(b[0], b[1], b[2], b[3], b[4], b[5]);
        }
        root.addOrReplaceChild(name, builder, PartPose.offset(px, py, pz));
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
""" + "\n".join(blocks) + """
        return LayerDefinition.create(mesh, 512, 512);
    }

    @Override public void setupAnim(DaiGuiRenderState s) {
        super.setupAnim(s);
        // Model y=80 is the feet; shift to Minecraft's y=24 model ground plane.
        rootPart.y = -56;
        var state = DaiGuiEntity.State.values()[Math.min(s.state, DaiGuiEntity.State.values().length - 1)];
        float t = s.ageInTicks * (s.enraged ? 1.25f : 1f), move = s.walkAnimationSpeed;
        float blend = Math.min(1f, s.stateAge / 4f);
        if (state == DaiGuiEntity.State.SPAWN) rootPart.y += 38 * (1 - Math.min(1f, s.stateAge / 24f));
        if (state == DaiGuiEntity.State.EMERGE) rootPart.y += 28 * (1 - Math.min(1f, s.stateAge / 12f));
        if (state == DaiGuiEntity.State.DEATH) rootPart.y += 24 * Math.min(1f, s.stateAge / 19f);
        body.xRot = 0.12f + (float)Math.sin(t * 0.10f) * 0.025f + (s.enraged ? 0.06f : 0);
        head.yRot = (float)Math.sin(t * 0.055f) * 0.08f;
        leftHorn.zRot = (float)Math.sin(t * 0.07f) * 0.025f;
        rightHorn.zRot = -leftHorn.zRot;
        leftHorn.y = rightHorn.y = 14;
        leftLeg.xRot = (float)Math.sin(s.walkAnimationPos * 0.7f) * move * 0.65f;
        rightLeg.xRot = -leftLeg.xRot;
        leftArm.xRot = -leftLeg.xRot * 0.65f;
        rightArm.xRot = -rightLeg.xRot * 0.65f;
        if (state == DaiGuiEntity.State.ALERT) {
            head.xRot = 0.3f * blend;
            body.xRot += 0.12f * blend;
        } else if (state == DaiGuiEntity.State.MELEE_SWING) {
            float weight = (float)Math.sin(Math.min(1, s.stateAge / 16f) * Math.PI);
            if (s.swingVariant == 0) rightArm.xRot -= weight * 1.6f;
            else if (s.swingVariant == 1) leftArm.xRot -= weight * 1.6f;
            else { head.xRot = weight * 0.65f; leftHorn.xRot = rightHorn.xRot = -weight * 0.4f; }
            body.yRot = weight * (s.swingVariant == 1 ? -0.18f : 0.18f);
        } else if (state == DaiGuiEntity.State.CRACK_TELEGRAPH) {
            leftArm.xRot = -0.9f * blend; rightArm.xRot = -0.9f * blend;
        } else if (state == DaiGuiEntity.State.PILLAR_TELEGRAPH) {
            rightArm.xRot = -2.2f * blend;
        } else if (state == DaiGuiEntity.State.ROCK_TELEGRAPH) {
            leftArm.xRot = -1.8f * blend; body.yRot = 0.3f * blend;
        } else if (state == DaiGuiEntity.State.BURROW_TELEGRAPH || state == DaiGuiEntity.State.BURROW_ENTER) {
            body.xRot = 0.12f + 0.59f * blend;
        } else if (state == DaiGuiEntity.State.BURROW_MOVE) {
            leftHorn.y = rightHorn.y = 80;
            body.visible = skirt.visible = leftArm.visible = rightArm.visible = false;
            leftLeg.visible = rightLeg.visible = head.visible = false;
        } else if (state == DaiGuiEntity.State.STAGGER) {
            body.xRot = 0.12f + 0.49f * blend; leftLeg.xRot = 0.5f * blend;
        } else if (state == DaiGuiEntity.State.DEATH) {
            body.xRot = Math.min(1.2f, s.stateAge / 15f);
        }
        if (state != DaiGuiEntity.State.BURROW_MOVE) {
            body.visible = skirt.visible = leftArm.visible = rightArm.visible = true;
            leftLeg.visible = rightLeg.visible = head.visible = true;
        }
    }
}
"""

def atlas():
    random.seed(86026)
    image = Image.new("RGBA", (512,512), (0,0,0,0))
    draw = ImageDraw.Draw(image)
    for index, (name, color) in enumerate(MATERIALS):
        ox,oy = (index%4)*128, (index//4)*128
        draw.rectangle((ox,oy,ox+127,oy+127), fill=(*color,255))
        for _ in range(240):
            x,y = ox+random.randrange(128),oy+random.randrange(128)
            tone = random.choice((-20,-12,10,18))
            c=tuple(max(0,min(255,v+tone)) for v in color)
            draw.rectangle((x,y,x+random.randrange(1,5),y+random.randrange(1,4)), fill=(*c,255))
        if name in ("mane", "gold", "horn_tip"):
            for y in range(oy+8,oy+126,19):
                for x in range(ox+8,ox+126,23):
                    draw.arc((x,y,x+15,y+12), 10, 260, fill=(112,77,22,255), width=2)
                    draw.line((x+4,y+11,x+11,y+11), fill=(235,194,67,255), width=2)
        if name in ("skirt", "skirt_edge"):
            for y in range(oy+10,oy+128,20):
                draw.line((ox+2,y,ox+126,y+7), fill=(61,99,66,255), width=2)
        if name in ("rust_skin", "raised_skin", "shadow_skin"):
            for _ in range(18):
                x,y = ox+random.randrange(110),oy+random.randrange(110)
                draw.line((x,y,x+random.randrange(4,16),y-random.randrange(1,6)),
                          fill=(83,39,34,255), width=1)
    TEXTURE.parent.mkdir(parents=True,exist_ok=True)
    image.save(TEXTURE)

def preview():
    width,height=1440,820
    canvas=Image.new("RGB",(width,height),(239,232,212))
    draw=ImageDraw.Draw(canvas)
    font_file=Path("C:/Windows/Fonts/msyh.ttc")
    title=ImageFont.truetype(str(font_file),34) if font_file.exists() else ImageFont.load_default()
    label=ImageFont.truetype(str(font_file),22) if font_file.exists() else ImageFont.load_default()
    small=ImageFont.truetype(str(font_file),17) if font_file.exists() else ImageFont.load_default()
    draw.text((34,18),"地魁 Dai Gui · 当前模型三视图",font=title,fill=(70,49,38))
    for panel, (name, eye) in enumerate([
        ("正面",(0.0,0.12,-1.0)), ("斜视",(0.55,0.24,-0.80)), ("侧面",(1.0,0.12,0.0)),
    ]):
        left=20+panel*474
        draw.rounded_rectangle((left,80,left+450,748),radius=12,fill=(248,243,226),outline=(116,98,74),width=2)
        draw.text((left+18,93),name,font=label,fill=(72,51,38))
        norm=math.sqrt(sum(v*v for v in eye)); cam=tuple(v/norm for v in eye)
        right=( -cam[2], 0, cam[0] )
        rn=math.sqrt(sum(v*v for v in right)); right=tuple(v/rn for v in right)
        up=(-cam[1]*right[2],cam[0]*right[2]-cam[2]*right[0],cam[1]*right[0])
        un=math.sqrt(sum(v*v for v in up)); up=tuple(v/un for v in up)
        dot=lambda a,b:sum(x*y for x,y in zip(a,b))
        def project(v):return (left+225+5.8*dot(v,right), 670-5.8*dot(v,up))
        draw.ellipse((left+55,671,left+395,719),fill=(198,185,158))
        surfaces=[]
        for part in parts.values():
            px,py,pz=part["pivot"]
            for x,y,z,w,h,dep,mat in part["boxes"]:
                a,b=80-(py+y+h),80-(py+y)
                x0,x1=px+x,px+x+w
                z0,z1=pz+z,pz+z+dep
                faces=[
                    ([(x0,a,z0),(x1,a,z0),(x1,b,z0),(x0,b,z0)],(0,0,-1),1.0),
                    ([(x1,a,z1),(x0,a,z1),(x0,b,z1),(x1,b,z1)],(0,0,1),.70),
                    ([(x0,a,z1),(x0,a,z0),(x0,b,z0),(x0,b,z1)],(-1,0,0),.76),
                    ([(x1,a,z0),(x1,a,z1),(x1,b,z1),(x1,b,z0)],(1,0,0),.80),
                    ([(x0,b,z0),(x1,b,z0),(x1,b,z1),(x0,b,z1)],(0,1,0),1.16),
                ]
                for pts,normal,light in faces:
                    if dot(normal,cam) > 0.02:
                        center=tuple(sum(p[i] for p in pts)/4 for i in range(3))
                        color=tuple(max(0,min(255,round(v*light))) for v in MATERIALS[mat][1])
                        surfaces.append((dot(center,cam),pts,color))
        for _,pts,color in sorted(surfaces,key=lambda s:s[0]):
            draw.polygon([project(p) for p in pts],fill=color,outline=(58,43,36),width=1)
    count=sum(len(p["boxes"]) for p in parts.values())
    draw.text((32,773),f"{count} 个模型块 · 5 格高 · 使用当前工程几何数据生成；游戏内光照与动画以实际运行效果为准",font=small,fill=(91,72,56))
    PREVIEW.parent.mkdir(parents=True,exist_ok=True)
    canvas.save(PREVIEW)

if __name__=="__main__":
    MODEL.write_text(java_model(),encoding="utf-8")
    atlas()
    preview()
    print(f"{sum(len(p['boxes']) for p in parts.values())} cuboids; {TEXTURE}; {PREVIEW}")
