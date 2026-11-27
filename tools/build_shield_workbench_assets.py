from pathlib import Path
import json
import math
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_shield_plate_texture import build as build_shield_plate

root = Path(__file__).resolve().parents[1] / 'src/main/resources'
SHIELD_RECIPE_MATERIAL = 'minecraft:gold_ingot'
assets = root / 'assets/adventure_long'
data = root / 'data/adventure_long'

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

texture = Image.new('RGBA', (16, 16))
d = ImageDraw.Draw(texture)
d.ellipse((0, 0, 15, 15), fill='#9a5b12', outline='#593406')
d.ellipse((1, 1, 14, 14), fill='#d99a27', outline='#67400c')
d.ellipse((3, 3, 12, 12), fill='#ffdc69', outline='#8e5514')
d.ellipse((5, 5, 10, 10), fill='#e6a92e', outline='#bd7a1b')
for angle in range(0, 360, 45):
    a = math.radians(angle)
    x, y = 7.5 + 4 * math.cos(a), 7.5 + 4 * math.sin(a)
    d.point((round(x), round(y)), fill='#fff0a6')
d.ellipse((6, 6, 9, 9), fill='#fff0a6', outline='#a76814')
texture.save(assets / 'textures/item/ludwig_golden_shield.png')
# The shield's plate geometry and its vanilla display transforms are hand authored in
# models/item/ludwig_golden_shield*.json; only the plate texture is generated.
# tools/build_shield_plate_texture.py owns the UV layout those models point at.
build_shield_plate()
def shield_model(blocking):
    suffix = '_blocking' if blocking else ''
    return {
        'type': 'minecraft:condition', 'property': 'minecraft:has_component',
        'component': 'adventure_long:bound_talisman',
        'on_true': {'type': 'minecraft:model', 'model': f'adventure_long:item/ludwig_golden_shield_rooster{suffix}'},
        'on_false': {'type': 'minecraft:model', 'model': f'adventure_long:item/ludwig_golden_shield{suffix}'},
    }

write(assets / 'items/ludwig_golden_shield.json', {'model': {
    'type': 'minecraft:condition', 'property': 'minecraft:using_item',
    'on_true': shield_model(True), 'on_false': shield_model(False),
}})

side = Image.new('RGBA', (16, 16), '#4a3322')
(assets / 'textures/block').mkdir(parents=True, exist_ok=True)
d = ImageDraw.Draw(side)
d.rectangle((0, 0, 15, 3), fill='#b78948')
d.rectangle((1, 4, 14, 12), fill='#785334', outline='#33251c')
d.line((3, 6, 12, 6), fill='#d1a756', width=1)
d.rectangle((2, 13, 4, 15), fill='#4b3528')
d.rectangle((11, 13, 13, 15), fill='#4b3528')
side.save(assets / 'textures/block/talisman_workbench_side.png')
top = Image.new('RGBA', (16, 16), '#8f633a')
d = ImageDraw.Draw(top)
d.rectangle((0, 0, 15, 15), outline='#423023')
d.polygon([(5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5)], fill='#d9ad55', outline='#553926')
d.polygon([(5, 4), (10, 4), (11, 5), (11, 10), (10, 11), (5, 11), (4, 10), (4, 5)], fill='#3d302b', outline='#f1d179')
d.line((0, 8, 3, 8), fill='#e4bc6d')
d.line((12, 8, 15, 8), fill='#e4bc6d')
top.save(assets / 'textures/block/talisman_workbench_top.png')
write(assets / 'blockstates/talisman_workbench.json', {'variants': {'': {'model': 'adventure_long:block/talisman_workbench'}}})
write(assets / 'models/block/talisman_workbench.json', {'parent': 'minecraft:block/cube', 'textures': {
    'up': 'adventure_long:block/talisman_workbench_top',
    'down': 'adventure_long:block/talisman_workbench_side',
    'north': 'adventure_long:block/talisman_workbench_side',
    'south': 'adventure_long:block/talisman_workbench_side',
    'east': 'adventure_long:block/talisman_workbench_side',
    'west': 'adventure_long:block/talisman_workbench_side',
    'particle': 'adventure_long:block/talisman_workbench_side'
}})
write(assets / 'items/talisman_workbench.json', {'model': {'type': 'minecraft:model', 'model': 'adventure_long:block/talisman_workbench'}})
write(data / 'recipe/ludwig_golden_shield.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment',
    'pattern': ['GGG', 'G G', 'GGG'], 'key': {'G': SHIELD_RECIPE_MATERIAL},
    'result': {'id': 'adventure_long:ludwig_golden_shield', 'count': 1}})
write(data / 'loot_table/blocks/talisman_workbench.json', {'type': 'minecraft:block', 'pools': [{
    'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'adventure_long:talisman_workbench'}],
    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

translations = {
    'zh_cn': {
        'item.adventure_long.ludwig_golden_shield': '\u8def\u5fb7\u7ef4\u5e0c\u7684\u9ec4\u91d1\u76fe\u724c',
        'block.adventure_long.talisman_workbench': '\u7b26\u5492\u5de5\u4f5c\u53f0',
        'container.adventure_long.talisman_workbench': '\u7b26\u5492\u5de5\u4f5c\u53f0',
        'tooltip.adventure_long.shield_unbound': '\u672a\u7ed1\u5b9a\u7b26\u5492',
        'tooltip.adventure_long.shield_bound': '\u5df2\u7ed1\u5b9a\uff1a%s',
        'gui.adventure_long.workbench_disassemble': '\u62c6\u5378\u7b26\u5492',
        'gui.adventure_long.workbench_reject_1': '\u5de6\u69fd\u53ea\u63a5\u53d7\u9ec4\u91d1\u76fe\u724c',
        'gui.adventure_long.workbench_reject_2': '\u53f3\u69fd\u53ea\u63a5\u53d7\u5341\u4e8c\u7b26\u5492',
        'gui.adventure_long.workbench_reject_3': '\u76fe\u724c\u5df2\u7ed1\u5b9a\u7b26\u5492',
        'gui.adventure_long.workbench_reject_4': '\u6682\u4e0d\u652f\u6301\u8be5\u7b26\u5492\u7ec4\u5408',
    },
    'en_us': {
        'item.adventure_long.ludwig_golden_shield': "Ludwig's Golden Shield",
        'block.adventure_long.talisman_workbench': 'Talisman Workbench',
        'container.adventure_long.talisman_workbench': 'Talisman Workbench',
        'tooltip.adventure_long.shield_unbound': 'No talisman bound',
        'tooltip.adventure_long.shield_bound': 'Bound: %s',
        'gui.adventure_long.workbench_disassemble': 'Unbind',
        'gui.adventure_long.workbench_reject_1': 'Golden shield required in left slot',
        'gui.adventure_long.workbench_reject_2': 'Talisman required in right slot',
        'gui.adventure_long.workbench_reject_3': 'Shield already has a talisman',
        'gui.adventure_long.workbench_reject_4': 'This talisman combination is not supported yet',
    },
}
for language, entries in translations.items():
    path = assets / f'lang/{language}.json'
    current = json.loads(path.read_text(encoding='utf-8-sig'))
    current.update(entries)
    write(path, current)

# Keep the high-resolution block and smithing-style screen art after the
# legacy metadata/recipe generation above.
import runpy
runpy.run_path(str(Path(__file__).with_name('refine_workbench_dai_gui_art.py')), run_name='__main__')
