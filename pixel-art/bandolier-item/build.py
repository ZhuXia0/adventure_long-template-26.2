"""Regenerate the bandolier inventory icon and square HUD slot texture."""
from pathlib import Path
from shutil import copyfile
import sys

sys.path.insert(0, str(Path.home() / ".codex/skills/pixel-art-studio/scripts"))
from pixelstudio import Sprite

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/adventure_long"
OUT = Path(__file__).resolve().parent

INK = "#211711"
DEEP = "#39261b"
LEATHER = "#70482a"
LEATHER_LIGHT = "#a57949"
GOLD_DARK = "#9d6d25"
GOLD = "#d0a34c"
GOLD_LIGHT = "#f0d58a"
STONE = "#b9b3a1"
RED = "#b84635"
BLUE = "#527e9c"
GREEN = "#638c4b"


def build_bandolier_icon():
    s = Sprite(128, 128)
    # Broad diagonal leather strap with an inset seam.
    s.polygon([(16, 4), (38, 4), (124, 93), (111, 119)], INK)
    s.polygon([(20, 7), (35, 7), (119, 94), (109, 113)], DEEP)
    s.polygon([(23, 8), (32, 8), (115, 95), (107, 108)], LEATHER)
    s.line(25, 8, 110, 96, LEATHER_LIGHT)
    # Three square talisman cases make the belt read clearly at inventory size.
    for cx, cy, stone in ((35, 28, RED), (64, 57, BLUE), (92, 86, GREEN)):
        s.rect(cx - 16, cy - 16, cx + 16, cy + 16, INK)
        s.rect(cx - 14, cy - 14, cx + 14, cy + 14, GOLD_DARK)
        s.rect(cx - 12, cy - 12, cx + 12, cy + 12, GOLD)
        s.rect(cx - 9, cy - 9, cx + 9, cy + 9, LEATHER)
        s.rect(cx - 6, cy - 6, cx + 6, cy + 6, DEEP)
        s.rect(cx - 4, cy - 4, cx + 4, cy + 4, stone)
        s.line(cx, cy - 3, cx, cy + 3, GOLD_LIGHT)
        s.line(cx - 3, cy, cx + 3, cy, GOLD_LIGHT)
        s.px(cx - 2, cy - 2, STONE)
        s.px(cx + 2, cy + 2, INK)
    # Reinforced ends and square brass strap buckles.
    for cx, cy in ((21, 9), (113, 110)):
        s.rect(cx - 7, cy - 6, cx + 7, cy + 6, INK)
        s.rect(cx - 5, cy - 4, cx + 5, cy + 4, GOLD_DARK)
        s.rect(cx - 2, cy - 2, cx + 2, cy + 2, GOLD_LIGHT)
    master = OUT / "bandolier_icon.png"
    s.save_png(str(master))
    copyfile(master, ASSETS / "textures/item/talisman_bandolier.png")
    s.preview(str(OUT / "bandolier_preview.png"), scale=3, bg="#302b2a")
    return s


def build_slot():
    s = Sprite(22, 22)
    s.rect(0, 0, 21, 21, INK)
    s.rect(1, 1, 20, 20, GOLD_DARK)
    s.rect(2, 2, 19, 19, DEEP)
    s.rect(3, 3, 18, 18, LEATHER)
    s.line(3, 3, 18, 3, LEATHER_LIGHT)
    s.line(3, 18, 18, 18, INK)
    s.px(2, 2, GOLD_LIGHT)
    s.px(19, 19, GOLD)
    s.save_png(str(ASSETS / "textures/gui/bandolier_selector_slot.png"))
    s.preview(str(OUT / "slot_preview.png"), scale=8, bg="#302b2a")
    return s


if __name__ == "__main__":
    (ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "textures/gui").mkdir(parents=True, exist_ok=True)
    build_bandolier_icon().stats()
    build_slot().stats()
