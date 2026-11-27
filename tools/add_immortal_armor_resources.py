"""Add only the four new armor items; preserve existing user resources."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/adventure_long'
DATA = RES / 'data/adventure_long'
PARTS = {'helmet': '头盔', 'chestplate': '胸甲', 'leggings': '裤腿', 'boots': '战靴'}

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')

def extend_tag(path, values):
    value = json.loads(path.read_text(encoding='utf-8')) if path.exists() else {'replace':False, 'values':[]}
    for item in values:
        if item not in value['values']: value['values'].append(item)
    write(path, value)

for part in PARTS:
    name = 'immortal_'+part
    write(ASSETS / f'items/{name}.json', {'model':{'type':'minecraft:model','model':f'adventure_long:item/{name}'}})
    write(ASSETS / f'models/item/{name}.json', {'parent':'minecraft:item/generated', 'textures':{'layer0':f'adventure_long:item/{name}'}})

write(ASSETS / 'equipment/immortal.json', {'layers':{
    'humanoid':[{'texture':'adventure_long:immortal'}],
    'humanoid_leggings':[{'texture':'adventure_long:immortal'}]}})
write(DATA / 'tags/item/repairs_immortal_armor.json', {'replace':False,'values':['minecraft:lapis_lazuli']})
for part, tag in [('helmet','head_armor'),('chestplate','chest_armor'),('leggings','leg_armor'),('boots','foot_armor')]:
    extend_tag(RES / f'data/minecraft/tags/item/{tag}.json', [f'adventure_long:immortal_{part}'])

recipes = {
    'helmet': (['BHB','L L'], {'B':'minecraft:lapis_block','H':'adventure_long:dai_gui_horn','L':'minecraft:lapis_lazuli'}, 'adventure_long:dai_gui_horn'),
    'chestplate': (['G G','LCL','LBL'], {'G':'minecraft:gold_block','L':'minecraft:lapis_lazuli','C':'adventure_long:earth_core_crystal','B':'minecraft:lapis_block'}, 'adventure_long:earth_core_crystal'),
    'leggings': (['IGI','L L','L L'], {'I':'minecraft:gold_ingot','G':'minecraft:gold_block','L':'minecraft:lapis_lazuli'}, 'minecraft:gold_block'),
    'boots': (['L L','O O'], {'L':'minecraft:lapis_lazuli','O':'minecraft:obsidian'}, 'minecraft:obsidian')}
for part,(pattern,key,unlock) in recipes.items():
    name='immortal_'+part
    write(DATA / f'recipe/{name}.json', {'type':'minecraft:crafting_shaped','category':'equipment',
        'pattern':pattern,'key':key,'result':{'id':'adventure_long:'+name,'count':1}})
    write(DATA / f'advancement/recipes/equipment/{name}.json', {
        'parent':'minecraft:recipes/root',
        'criteria':{'has_material':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':unlock}]}},
                    'has_the_recipe':{'trigger':'minecraft:recipe_unlocked','conditions':{'recipe':'adventure_long:'+name}}},
        'requirements':[['has_material','has_the_recipe']], 'rewards':{'recipes':['adventure_long:'+name]}})

for lang in ['zh_cn','en_us']:
    path=ASSETS / f'lang/{lang}.json'
    text=path.read_text(encoding='utf-8')
    existing=json.loads(text)
    additions={f'item.adventure_long.immortal_{part}': ('不死神明'+cn if lang=='zh_cn' else 'Immortal '+part.title()) for part,cn in PARTS.items()}
    additions['tooltip.adventure_long.immortal_set'] = ('整套穿戴：抗性提升 III、跳跃提升 II；脱下任意一件撤销套装效果' if lang=='zh_cn' else 'Full set: Resistance III and Jump Boost II; set bonuses end when any piece is removed')
    additions['tag.item.adventure_long.repairs_immortal_armor'] = '不死神明装备修复材料' if lang=='zh_cn' else 'Immortal Armor Repair Materials'
    for key,value in additions.items():
        if key not in existing:
            end=text.rfind('}')
            text=text[:end].rstrip()+',\n  '+json.dumps(key)+': '+json.dumps(value,ensure_ascii=False)+'\n}\n'
    json.loads(text)
    path.write_text(text,encoding='utf-8')
print('Four armor recipes, item models, equipment definition, tags and translations added.')
