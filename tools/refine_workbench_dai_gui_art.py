"""Regenerate the 128px workbench tiles, Dai Gui icons, and smithing-style GUI."""

from pathlib import Path
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path.home() / ".codex/skills/pixel-art-studio/scripts"))
from pixelstudio import Sprite


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/adventure_long"
ITEMS = ASSETS / "textures/item"
BLOCKS = ASSETS / "textures/block"
GUI = ASSETS / "textures/gui"
for folder in (ITEMS, BLOCKS, GUI):
    folder.mkdir(parents=True, exist_ok=True)

INK = "#201b1d"
DEEP = "#392a29"
GOLD_D = "#79501e"
GOLD = "#bd8837"
GOLD_L = "#f5d47a"
STONE_D = "#49434b"
STONE = "#85818a"
STONE_L = "#c5c2bf"
EARTH_D = "#3e372f"
EARTH = "#866b4d"
EARTH_L = "#d8bb83"
JADE_D = "#1e4038"
JADE = "#42816a"
JADE_L = "#a4c795"
RED_D = "#682c30"
RED = "#ad5150"
RED_L = "#df9270"


def sprite(name, draw):
    s = Sprite(128, 128)
    draw(s)
    s.save_png(str(ITEMS / f"{name}.png"))
    return s


def horn(s):
    s.polygon([(18, 111), (38, 103), (61, 88), (81, 69), (93, 48), (96, 20),
               (104, 9), (110, 29), (111, 52), (103, 76), (86, 96), (58, 113), (32, 119)], INK)
    s.polygon([(24, 110), (47, 100), (68, 84), (88, 60), (98, 31), (103, 18),
               (106, 43), (101, 64), (84, 88), (56, 109)], EARTH)
    s.polygon([(30, 106), (53, 95), (73, 77), (89, 55), (98, 25), (99, 45),
               (90, 71), (71, 94), (49, 107)], EARTH_L)
    s.polygon([(20, 108), (32, 102), (44, 102), (55, 111), (48, 121), (28, 120)], GOLD_D)
    s.line(26, 108, 48, 114, GOLD_L)
    for x, y in [(62, 95), (74, 83), (85, 69), (92, 51)]:
        s.line(x, y, x + 9, y + 3, DEEP)


def rune(s):
    s.polygon([(22, 33), (77, 14), (106, 42), (98, 94), (47, 113), (17, 84)], INK)
    s.polygon([(26, 36), (76, 20), (100, 44), (93, 90), (47, 106), (23, 82)], EARTH)
    s.polygon([(25, 36), (76, 20), (100, 44), (94, 50), (76, 30), (31, 45)], EARTH_L)
    s.polygon([(23, 82), (47, 106), (93, 90), (97, 82), (48, 97), (28, 75)], EARTH_D)
    s.polygon([(54, 40), (74, 35), (86, 48), (76, 74), (55, 85), (41, 68)], GOLD_D)
    s.line(55, 45, 73, 40, GOLD_L)
    s.line(73, 40, 79, 49, GOLD_L)
    s.line(79, 49, 69, 69, GOLD_L)
    s.line(69, 69, 55, 77, GOLD_L)
    s.line(55, 77, 48, 65, GOLD_L)
    s.line(48, 65, 61, 52, GOLD_L)
    s.line(61, 52, 70, 59, GOLD_L)


def crystal(s):
    s.polygon([(64, 7), (89, 22), (111, 59), (86, 106), (63, 121), (35, 105),
               (15, 62), (37, 22)], INK)
    s.polygon([(64, 12), (85, 26), (104, 61), (82, 101), (64, 114), (40, 101),
               (22, 62), (42, 26)], GOLD_D)
    s.polygon([(64, 12), (42, 26), (22, 62), (49, 54)], EARTH_L)
    s.polygon([(64, 12), (85, 26), (104, 61), (78, 55)], GOLD_L)
    s.polygon([(22, 62), (49, 54), (64, 114), (40, 101)], EARTH)
    s.polygon([(49, 54), (64, 12), (78, 55), (64, 114)], GOLD)
    s.polygon([(78, 55), (104, 61), (82, 101), (64, 114)], RED_D)
    s.line(49, 54, 78, 55, "#fff0aa")
    s.line(64, 12, 64, 37, "#fff0aa")


def hide(s):
    s.polygon([(30, 13), (60, 23), (91, 12), (107, 36), (97, 57), (112, 83),
               (92, 112), (65, 103), (38, 117), (15, 91), (28, 65), (15, 39)], INK)
    s.polygon([(31, 20), (60, 30), (89, 19), (100, 37), (89, 60), (104, 83),
               (90, 105), (64, 96), (38, 109), (23, 89), (36, 64), (22, 40)], RED_D)
    s.polygon([(36, 26), (62, 36), (85, 25), (94, 40), (81, 62), (96, 81),
               (85, 97), (62, 87), (39, 100), (30, 86), (43, 60), (29, 43)], RED)
    s.polygon([(39, 30), (60, 39), (79, 29), (88, 40), (70, 60), (43, 54)], RED_L)
    s.line(40, 69, 59, 74, RED_L)
    s.line(61, 83, 78, 78, RED_L)
    s.line(44, 89, 56, 84, GOLD_D)
    s.line(83, 66, 91, 78, GOLD_D)


def skirt(s):
    s.polygon([(28, 13), (97, 13), (106, 36), (95, 56), (109, 109), (79, 115),
               (64, 103), (49, 116), (18, 107), (32, 57), (19, 37)], INK)
    s.polygon([(33, 19), (92, 19), (100, 36), (88, 56), (100, 103), (81, 108),
               (64, 95), (48, 109), (27, 101), (40, 56), (26, 37)], JADE_D)
    s.polygon([(39, 38), (59, 44), (49, 98), (31, 98)], JADE)
    s.polygon([(62, 44), (80, 41), (78, 99), (64, 91), (51, 103)], "#326655")
    s.polygon([(82, 42), (93, 39), (88, 59), (98, 99), (82, 101)], JADE)
    s.rect(29, 22, 95, 33, GOLD_D)
    s.line(32, 23, 92, 23, GOLD_L)
    s.rect(57, 23, 69, 34, GOLD)
    s.line(61, 25, 65, 25, GOLD_L)
    s.line(37, 56, 29, 92, JADE_L)
    s.line(58, 49, 51, 86, JADE_L)
    s.line(83, 47, 88, 81, JADE_L)
    for x, y in [(38, 69), (80, 70), (55, 92)]:
        s.line(x, y, x + 6, y + 2, GOLD)


def core(s):
    s.polygon([(64, 9), (92, 24), (112, 55), (105, 88), (76, 114), (48, 119),
               (19, 95), (14, 59), (34, 27)], INK)
    s.polygon([(64, 15), (87, 29), (104, 56), (98, 84), (73, 107), (48, 111),
               (25, 91), (21, 59), (39, 32)], EARTH_D)
    s.polygon([(41, 32), (64, 15), (84, 30), (73, 43), (49, 45)], EARTH_L)
    s.polygon([(25, 60), (48, 46), (72, 44), (87, 61), (80, 86), (54, 99), (30, 88)], RED_D)
    s.polygon([(37, 61), (55, 50), (73, 52), (83, 65), (75, 82), (55, 91), (35, 79)], GOLD_D)
    s.polygon([(45, 61), (58, 55), (72, 58), (77, 67), (69, 78), (55, 83), (43, 75)], GOLD)
    s.polygon([(53, 62), (64, 58), (72, 65), (64, 75), (53, 73)], GOLD_L)
    for a, b, c, d in [(47, 48, 37, 38), (80, 52, 93, 42), (88, 83, 96, 91),
                       (43, 91, 35, 102), (60, 90, 61, 105)]:
        s.line(a, b, c, d, GOLD)


def egg(s):
    s.ellipse(24, 8, 103, 118, INK)
    s.ellipse(29, 13, 98, 112, RED_D)
    s.ellipse(32, 16, 90, 100, RED)
    s.ellipse(34, 19, 69, 63, RED_L)
    s.polygon([(30, 76), (47, 69), (56, 82), (73, 73), (94, 82), (96, 102),
               (72, 112), (43, 106)], JADE_D)
    s.polygon([(38, 74), (48, 72), (54, 81), (44, 84)], JADE_L)
    s.polygon([(71, 46), (84, 41), (91, 53), (83, 65), (70, 59)], JADE)
    s.polygon([(42, 36), (52, 28), (61, 39), (52, 50)], GOLD_L)
    s.polygon([(56, 88), (66, 84), (73, 93), (63, 102)], GOLD)
    s.line(41, 109, 76, 113, GOLD_D)


def tile_textures():
    # Detailed 128px tiles preserve the vanilla 16px feature grid while adding
    # smaller carved and shaded clusters inside each feature.
    top = Image.new("RGBA", (128, 128), "#6d4a34")
    d = ImageDraw.Draw(top)
    for x in range(0, 128, 16):
        d.rectangle((x + 1, 0, x + 12, 127), fill="#8b6040")
        d.line((x + 2, 0, x + 2, 127), fill="#a8764d", width=2)
        d.line((x + 12, 0, x + 12, 127), fill="#483327", width=2)
        for y in (17, 58, 101):
            d.line((x + 4, y, x + 10, y - 2), fill="#6b4a35", width=2)
    d.rectangle((0, 0, 127, 127), outline="#2b2424", width=5)
    d.rectangle((6, 6, 121, 121), outline="#bd8d53", width=3)
    d.polygon([(64, 12), (106, 28), (116, 64), (103, 103), (64, 116),
               (25, 103), (12, 64), (25, 25)], fill="#332c2c", outline="#f0cb76", width=4)
    d.polygon([(64, 24), (95, 34), (105, 64), (94, 95), (64, 104), (34, 94),
               (23, 64), (34, 34)], fill="#55515a", outline="#aa7937", width=3)
    d.polygon([(64, 31), (86, 41), (97, 64), (85, 86), (64, 97), (42, 86),
               (31, 64), (42, 42)], fill="#756d70", outline="#30282a", width=2)
    # Four empty talisman sockets and a central ward glyph.
    for x, y in ((64, 36), (94, 64), (64, 93), (35, 64)):
        d.ellipse((x - 6, y - 6, x + 6, y + 6), fill="#382b2d", outline="#d5ae62", width=2)
        d.point((x - 2, y - 2), fill="#f8df9a")
    d.line([(52, 64), (64, 48), (76, 64), (64, 80), (52, 64)], fill="#e9bf68", width=4)
    d.line([(64, 49), (64, 79)], fill="#f4dd9b", width=3)
    d.line([(52, 64), (76, 64)], fill="#f4dd9b", width=3)
    top.save(BLOCKS / "talisman_workbench_top.png")

    side = Image.new("RGBA", (128, 128), "#553a2b")
    d = ImageDraw.Draw(side)
    d.rectangle((0, 0, 127, 20), fill="#aa7644")
    d.rectangle((0, 0, 127, 5), fill="#e0b26d")
    d.rectangle((0, 16, 127, 23), fill="#35282a")
    d.rectangle((7, 28, 120, 101), fill="#725139", outline="#30272a", width=4)
    for x in (18, 46, 74, 102):
        d.rectangle((x, 34, x + 13, 91), fill="#4c3a31")
        d.line((x + 2, 35, x + 2, 88), fill="#a17349", width=2)
        d.line((x + 11, 36, x + 11, 89), fill="#2f292b", width=2)
    d.rectangle((35, 47, 92, 80), fill="#3c3130", outline="#d4a457", width=3)
    d.line([(48, 65), (64, 52), (80, 65), (64, 76), (48, 65)], fill="#f0cf79", width=3)
    d.rectangle((0, 105, 127, 116), fill="#3c2e29")
    d.rectangle((0, 117, 21, 127), fill="#291f20")
    d.rectangle((106, 117, 127, 127), fill="#291f20")
    d.line((4, 108, 123, 108), fill="#bb8a4f", width=2)
    side.save(BLOCKS / "talisman_workbench_side.png")


def smithing_gui():
    image = Image.new("RGBA", (176, 166), "#c6c6c6")
    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, 175, 165), outline="#373737", width=2)
    d.line((2, 2, 173, 2), fill="#ffffff", width=2)
    d.line((2, 2, 2, 163), fill="#ffffff", width=2)
    d.line((4, 81, 171, 81), fill="#777777")
    d.line((4, 82, 171, 82), fill="#ffffff")
    # The smithing table's central work area: recessed panel, input flow,
    # bright result slot, and a small forge motif in the free upper corner.
    d.rectangle((7, 17, 168, 67), fill="#aaa9a8", outline="#555555", width=2)
    d.line((9, 19, 166, 19), fill="#777777")
    d.line((9, 66, 166, 66), fill="#eeeeee")
    d.rectangle((11, 21, 32, 44), fill="#777777", outline="#4e4e4e")
    d.polygon([(14, 38), (20, 25), (25, 38)], fill="#e3b95e")
    d.line((18, 38, 28, 38), fill="#f5d884", width=2)
    for x, y in ((44, 35), (80, 35), (134, 35)):
        d.rectangle((x - 1, y - 1, x + 16, y + 16), fill="#555555")
        d.rectangle((x, y, x + 15, y + 15), fill="#8b8b8b")
        d.line((x + 1, y + 1, x + 14, y + 1), fill="#343434")
        d.line((x + 1, y + 1, x + 1, y + 14), fill="#343434")
        d.line((x + 1, y + 15, x + 15, y + 15), fill="#ffffff")
        d.line((x + 15, y + 1, x + 15, y + 15), fill="#ffffff")
    d.line((105, 42, 121, 42), fill="#414141", width=3)
    d.polygon([(122, 42), (116, 37), (116, 47)], fill="#414141")
    # Vanilla-style inventory slots. Position matches addStandardInventorySlots.
    for row in range(3):
        for col in range(9):
            x, y = 8 + col * 18, 84 + row * 18
            d.rectangle((x - 1, y - 1, x + 16, y + 16), fill="#555555")
            d.rectangle((x, y, x + 15, y + 15), fill="#8b8b8b")
            d.line((x + 1, y + 15, x + 15, y + 15), fill="#ffffff")
            d.line((x + 15, y + 1, x + 15, y + 15), fill="#ffffff")
    for col in range(9):
        x, y = 8 + col * 18, 142
        d.rectangle((x - 1, y - 1, x + 16, y + 16), fill="#555555")
        d.rectangle((x, y, x + 15, y + 15), fill="#8b8b8b")
        d.line((x + 1, y + 15, x + 15, y + 15), fill="#ffffff")
        d.line((x + 15, y + 1, x + 15, y + 15), fill="#ffffff")
    image.save(GUI / "talisman_workbench.png")


def main():
    for name, drawer in (
        ("dai_gui_horn", horn), ("kun_rune_fragment", rune),
        ("earth_core_crystal", crystal), ("dai_gui_thick_hide", hide),
        ("dai_gui_skirt_fragment", skirt), ("dai_gui_core", core),
    ):
        sprite(name, drawer)
    tile_textures()
    smithing_gui()


if __name__ == "__main__":
    main()
