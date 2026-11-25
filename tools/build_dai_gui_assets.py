from pathlib import Path
import json
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / 'src/main/resources'
assets = root / 'assets/adventure_long'
textures = assets / 'textures'

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

palette = {
    'dai_gui_horn': ('#344b32', '#bf9a46'),
    'kun_rune_fragment': ('#9d704c', '#e0ba66'),
    'earth_core_crystal': ('#67533e', '#e1bd72'),
    'dai_gui_thick_hide': ('#853629', '#bd7450'),
    'dai_gui_skirt_fragment': ('#244438', '#c19d4d'),
    'dai_gui_core': ('#503d2c', '#dcb25a'),
    'dai_gui_spawn_egg': ('#773a30', '#3a4d34'),
}
for name, (base, bright) in palette.items():
    im = Image.new('RGBA', (16, 16))
    brush = ImageDraw.Draw(im)
    if name.endswith('_spawn_egg'):
        brush.ellipse((2, 1, 13, 15), fill=base, outline='#43261f')
        for x, y in [(5, 4), (9, 5), (6, 9), (11, 11), (8, 13)]:
            brush.rectangle((x, y, x + 1, y + 1), fill=bright)
    elif name.endswith('_horn'):
        brush.polygon([(2, 14), (7, 12), (11, 8), (12, 4), (10, 1), (14, 3), (15, 8), (11, 12), (5, 15)], fill=base, outline=bright)
    else:
        brush.polygon([(3, 3), (11, 2), (14, 6), (12, 13), (4, 14), (1, 9)], fill=base, outline='#3e2b22')
        brush.line((4, 5, 8, 4, 11, 7), fill=bright, width=2)
        brush.point((7, 9), fill=bright)
    (textures / 'item').mkdir(parents=True, exist_ok=True)
    im.save(textures / f'item/{name}.png')
    write(assets / f'models/item/{name}.json', {'parent': 'minecraft:item/generated',
        'textures': {'layer0': f'adventure_long:item/{name}'}})
    write(assets / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'adventure_long:item/{name}'}})

translations = {
    'zh_cn': {
        'entity.adventure_long.dai_gui': '地魁',
        'item.adventure_long.dai_gui_spawn_egg': '地魁刷怪蛋',
        'item.adventure_long.dai_gui_horn': '地魁之角',
        'item.adventure_long.kun_rune_fragment': '坤卦符石碎片',
        'item.adventure_long.earth_core_crystal': '土核结晶',
        'item.adventure_long.dai_gui_thick_hide': '砖红厚皮',
        'item.adventure_long.dai_gui_skirt_fragment': '墨绿战裙残片',
        'item.adventure_long.dai_gui_core': '地魁之核',
    },
    'en_us': {
        'entity.adventure_long.dai_gui': 'Dai Gui',
        'item.adventure_long.dai_gui_spawn_egg': 'Dai Gui Spawn Egg',
        'item.adventure_long.dai_gui_horn': 'Dai Gui Horn',
        'item.adventure_long.kun_rune_fragment': 'Kun Rune Fragment',
        'item.adventure_long.earth_core_crystal': 'Earth Core Crystal',
        'item.adventure_long.dai_gui_thick_hide': 'Brick-Red Thick Hide',
        'item.adventure_long.dai_gui_skirt_fragment': 'Dark Green Skirt Fragment',
        'item.adventure_long.dai_gui_core': 'Dai Gui Core',
    }
}
for lang, entries in translations.items():
    path = assets / f'lang/{lang}.json'
    data = json.loads(path.read_text(encoding='utf-8-sig'))
    data.update(entries)
    write(path, data)

# Regenerate the entity geometry, UV atlas and three-view preview together.
# Keep this last so the item asset script cannot restore an old entity texture.
import runpy
runpy.run_path(str(Path(__file__).with_name('build_dai_gui_model.py')), run_name='__main__')
