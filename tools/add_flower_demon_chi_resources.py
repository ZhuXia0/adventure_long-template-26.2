"""Localized resource migration; never regenerate existing item artwork."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/adventure_long'
DATA = RES / 'data/adventure_long'

def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

for old in ('dai_gui_thick_hide', 'dai_gui_skirt_fragment'):
    for folder, suffix in [('items','.json'), ('models/item','.json'), ('textures/item','.png')]:
        (ASSETS / folder / (old + suffix)).unlink(missing_ok=True)

for lang, name, tooltip in [
    ('zh_cn', '花之魔气', '右键震地：半径10格，30点伤害，冷却2秒；不消耗，不破坏地形'),
    ('en_us', 'Flower Demon Chi', 'Right-click: earthquake, radius 10, damage 30, cooldown 2s; reusable, no terrain damage')]:
    path = ASSETS / 'lang' / (lang + '.json')
    # Keep every unrelated line and its formatting intact.
    lines = path.read_text(encoding='utf-8').splitlines(keepends=True)
    lines = [line for line in lines if not any('"item.adventure_long.' + old + '"' in line
        for old in ('dai_gui_thick_hide', 'dai_gui_skirt_fragment'))]
    text = ''.join(lines)
    obj = json.loads(text)
    additions = {'item.adventure_long.flower_demon_chi': name,
                 'tooltip.adventure_long.flower_demon_chi': tooltip}
    for key, value in additions.items():
        if key in obj:
            continue
        end = text.rfind('}')
        text = text[:end].rstrip() + ',\n  ' + json.dumps(key) + ': ' + json.dumps(value, ensure_ascii=False) + '\n}\n'
    json.loads(text)
    path.write_text(text, encoding='utf-8')

write(ASSETS / 'items/flower_demon_chi.json', {'model': {'type':'minecraft:model','model':'adventure_long:item/flower_demon_chi'}})
write(ASSETS / 'models/item/flower_demon_chi.json', {'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/flower_demon_chi'}})
write(DATA / 'recipe/flower_demon_chi.json', {
    'type':'minecraft:crafting_shaped','category':'equipment',
    'pattern':['FSF','SCS',' L '],
    'key':{'F':'adventure_long:kun_rune_fragment','S':'#minecraft:flowers',
           'C':'adventure_long:dai_gui_core','L':'#minecraft:logs'},
    'result':{'id':'adventure_long:flower_demon_chi','count':1}})
adv = json.loads((DATA / 'advancement/recipes/misc/panku_box.json').read_text(encoding='utf-8'))
adv['criteria']['has_core'] = adv['criteria'].pop('has_diamond')
adv['criteria']['has_core']['conditions']['items'][0]['items'] = 'adventure_long:dai_gui_core'
adv['criteria']['has_the_recipe']['conditions']['recipe'] = 'adventure_long:flower_demon_chi'
adv['requirements'] = [['has_core','has_the_recipe']]
adv['rewards']['recipes'] = ['adventure_long:flower_demon_chi']
write(DATA / 'advancement/recipes/equipment/flower_demon_chi.json', adv)

path = ROOT / 'tools/build_dai_gui_assets.py'
lines = path.read_text(encoding='utf-8').splitlines(keepends=True)
path.write_text(''.join(line for line in lines if 'dai_gui_thick_hide' not in line
    and 'dai_gui_skirt_fragment' not in line), encoding='utf-8')
path = ROOT / 'docs/DAI_GUI.md'
text = path.read_text(encoding='utf-8')
text = ''.join(line for line in text.splitlines(keepends=True) if not line.startswith(('| 砖红厚皮 |','| 墨绿战裙残片 |')))
text += '\n## 花之魔气\n\n合成：碎片/任意花朵/碎片；任意花朵/地魁之核/任意花朵；空/任意原木/空。\n主副手持有增加10点护甲，双持不叠加。右键震地对半径10格内敌对生物及正在攻击玩家的生物造成30点基础伤害，2秒冷却，不消耗、不破坏方块。\n'
path.write_text(text, encoding='utf-8')
print('Flower recipe, models, languages and removal migration complete.')
