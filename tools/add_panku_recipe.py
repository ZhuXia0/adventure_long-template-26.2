from pathlib import Path
import json,zipfile
R=Path.cwd();data=R/'src/main/resources/data/adventure_long'
game=R.parent/'.gradle-local/caches/fabric-loom/26.2/minecraft-common.jar'
with zipfile.ZipFile(game) as z:
 vanilla=json.loads(z.read('data/minecraft/recipe/golden_apple.json'))
print('Installed 26.2 shaped recipe reference:',json.dumps(vanilla))
recipe={'type':'minecraft:crafting_shaped','category':'misc','pattern':[' D ','LGL',' D '],
 'key':{'D':'minecraft:diamond','L':'minecraft:lapis_lazuli','G':'minecraft:gold_ingot'},
 'result':{'id':'adventure_long:panku_box','count':1}}
# Match installed game ingredient representation, preserving the user's exact empty slots.
native=next(iter(vanilla['key'].values()))
if isinstance(native,dict):recipe['key']={k:{'item':v} for k,v in recipe['key'].items()}
path=data/'recipe/panku_box.json';path.parent.mkdir(parents=True,exist_ok=True)
path.write_text(json.dumps(recipe,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
advance={'parent':'minecraft:recipes/root',
 'criteria':{'has_diamond':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'minecraft:diamond'}]}},
             'has_the_recipe':{'trigger':'minecraft:recipe_unlocked','conditions':{'recipe':'adventure_long:panku_box'}}},
 'requirements':[['has_diamond','has_the_recipe']],
 'rewards':{'recipes':['adventure_long:panku_box']}}
path=data/'advancement/recipes/misc/panku_box.json';path.parent.mkdir(parents=True,exist_ok=True)
path.write_text(json.dumps(advance,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
p=R/'README.md';s=p.read_text(encoding='utf-8')
s=s.replace('目前未设置生存获取配方','可用 2 个钻石、2 个青金石和 1 个金锭合成')
s=s.replace('目前未设置生存配方','可用 2 个钻石、2 个青金石和 1 个金锭合成')
note='\n\n## 潘库宝盒合成\n\n工作台中按以下形状合成 1 个潘库宝盒；取得钻石后解锁配方书条目。\n\n| 空 | 钻石 | 空 |\n| --- | --- | --- |\n| 青金石 | 金锭 | 青金石 |\n| 空 | 钻石 | 空 |\n'
if '## 潘库宝盒合成' not in s:s+=note
p.write_text(s,encoding='utf-8')
print('Added shaped recipe: 2 diamonds + 2 lapis lazuli + 1 gold ingot -> 1 Pan Ku Box.')

