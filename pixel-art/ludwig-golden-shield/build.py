"""Pixel Art Studio source for the circular golden shield."""
from pathlib import Path
import sys

sys.path.insert(0, str(Path.home() / ".codex/skills/pixel-art-studio/scripts"))
from pixelstudio import Sprite

OUT = Path(__file__).resolve().parent
INK, DARK, GOLD, LIGHT, IVORY = "#493016", "#80540f", "#b98713", "#dcac2c", "#f0d47c"


def build():
    s = Sprite(64, 64)
    s.ellipse(2, 2, 61, 61, INK)
    s.ellipse(3, 2, 60, 59, DARK)
    s.ellipse(4, 3, 59, 58, GOLD)
    s.ellipse(6, 5, 57, 56, LIGHT)
    s.ellipse(7, 6, 56, 55, GOLD)
    # The four broad ivory blades and curved outer sections follow the show prop.
    for points in (
        [(32, 6), (27, 12), (26, 21), (30, 28), (34, 28), (38, 20), (36, 11)],
        [(7, 28), (13, 25), (23, 25), (30, 30), (29, 34), (21, 38), (11, 36)],
        [(57, 28), (51, 25), (41, 25), (34, 30), (35, 34), (43, 38), (53, 36)],
        [(29, 35), (26, 43), (27, 53), (32, 58), (37, 53), (38, 43), (35, 35)],
        [(8, 24), (12, 15), (20, 9), (28, 8), (25, 12), (17, 14), (11, 21)],
        [(36, 8), (44, 9), (52, 15), (56, 24), (53, 21), (47, 14), (39, 12)],
        [(8, 40), (12, 48), (20, 54), (28, 56), (25, 52), (17, 49), (11, 42)],
        [(56, 40), (52, 48), (44, 54), (36, 56), (39, 52), (47, 49), (53, 42)],
    ):
        s.polygon(points, IVORY)
    # The empty socket is a plain stone square until a talisman is installed.
    s.polygon([(32, 22), (42, 32), (32, 42), (22, 32)], IVORY)
    s.rect(27, 26, 37, 37, INK)
    s.rect(28, 27, 36, 36, "#77716b")
    s.save_png(str(OUT / "shield_face.png"))
    s.preview(str(OUT / "shield_face_preview.png"), scale=6, bg="#343036")

    # The rooster variant adds only the red crest inside the same socket.
    s.polygon([(30, 32), (29, 30), (31, 31), (32, 29), (34, 30),
               (33, 32), (36, 33), (34, 35), (31, 34)], "#a32d29")
    s.polygon([(31, 30), (32, 28), (33, 29), (34, 28), (34, 31)], "#ce4b36")
    s.px(34, 31, INK)
    s.line(31, 34, 30, 36, "#ce4b36")
    s.line(33, 34, 34, 36, "#ce4b36")
    s.save_png(str(OUT / "shield_face_rooster.png"))
    s.preview(str(OUT / "shield_face_rooster_preview.png"), scale=6, bg="#343036")
    return s


if __name__ == "__main__":
    build().stats()
