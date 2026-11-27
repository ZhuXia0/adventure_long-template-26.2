"""Migrate only requested rewards, item text and egg assets; preserve other loot."""
from pathlib import Path
import json
from kun_palace_loot import premium_reward_pool

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSETS=RES/'assets/adventure_long'
for folder,suffix in [('items','.json'),('models/item','.json'),('textures/item','.png')]:
    (ASSETS/folder/('dai_gui_spawn_egg'+suffix)).unlink(missing_ok=True)

for language in ['zh_cn','en_us']:
    path=ASSETS/f'lang/{language}.json'
    text=''.join(line for line in path.read_text(encoding='utf-8').splitlines(keepends=True)
                 if '"item.adventure_long.dai_gui_spawn_egg"' not in line)
    if language=='zh_cn':
        text=text.replace('右键震地：半径4格，10点伤害，冷却2秒','右键震地：半径10格，30点伤害，冷却2秒')
    else:
        text=text.replace('earthquake, radius 4, damage 10, cooldown 2s','earthquake, radius 10, damage 30, cooldown 2s')
    json.loads(text)
    path.write_text(text,encoding='utf-8')

for path in sorted((RES/'data/adventure_long/loot_table/chests/kun_palace').glob('*.json')):
    table=json.loads(path.read_text(encoding='utf-8'))
    pool=premium_reward_pool()
    if pool not in table['pools']:table['pools'].append(pool)
    path.write_text(json.dumps(table,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

for file in ['tools/build_dai_gui_assets.py','tools/refine_workbench_dai_gui_art.py']:
    path=ROOT/file
    text=''.join(line for line in path.read_text(encoding='utf-8').splitlines(keepends=True)
                 if 'dai_gui_spawn_egg' not in line)
    path.write_text(text,encoding='utf-8')

path=ROOT/'tools/add_flower_demon_chi_resources.py'
text=path.read_text(encoding='utf-8').replace('半径4格，10点伤害','半径10格，30点伤害')
text=text.replace('radius 4, damage 10','radius 10, damage 30').replace('半径4格内','半径10格内').replace('造成10点基础伤害','造成30点基础伤害')
path.write_text(text,encoding='utf-8')

path=ROOT/'README.md'
text=path.read_text(encoding='utf-8')
text=text.replace('半径 4 格、基础伤害 10','半径 10 格、基础伤害 30')
text=text.replace('半径 **4 格**','半径 **10 格**').replace('造成 **10 点基础伤害**','造成 **30 点基础伤害**')
text=text.replace('创造栏提供「地魁刷怪蛋」。','地魁不再提供刷怪蛋，正常游玩需使用潘库宝盒激活坤之石，经开门演出后召唤。')
anchor='14 栋房屋各有一个刷怪笼和一个主题战利品宝箱。'
text=text.replace(anchor,anchor+'每个宝箱另有 80% 概率获得 1 件钻石装备或 1 本随机附魔书，每箱至多额外 1 件；原有主题材料与补给保留。')
anchor='### 1.1 · 地魁出世（2026-11-27）\n'
text=text.replace(anchor,anchor+'\n- 移除地魁刷怪蛋，正常游玩仅通过潘库宝盒与坤之石召唤；花之魔气强化为半径10格、30点基础伤害。\n- 七类地宫宝箱各增加80%概率、至多1件的钻石装备或随机附魔书奖励。\n')
path.write_text(text,encoding='utf-8')

path=ROOT/'docs/DAI_GUI.md'
text=path.read_text(encoding='utf-8')
text=text.replace('当前工程的 Fabric 26.2 可运行实现。创造栏内有“地魁刷怪蛋”；右键地面生成一只，可在命名前使用刷怪蛋自定义名称。地魁是独立敌对 Boss，没有封印、召唤或跨装备联动。',
    '当前工程的 Fabric 26.2 实现。不再提供地魁刷怪蛋；正常游玩需使用潘库宝盒右键坤之石，开门演出结束后召唤地魁。地魁不会自然生成。')
text=text.replace('| 生命 | 100 |','| 生命 | 1000 |').replace('| 单体挥动、角顶 | 10 |','| 单体挥动、角顶 | 20 |')
text=text.replace('| 裂地、岩柱、投石、遁地每目标每次命中 | 6 |','| 裂地、岩柱、投石、遁地每目标每次命中 | 14 |')
text=text.replace('血量低于 50 时','血量低于 50% 时').replace('半径4格内','半径10格内').replace('造成10点基础伤害','造成30点基础伤害')
path.write_text(text,encoding='utf-8')

path=ROOT/'docs/KUN_PALACE.md'
text=path.read_text(encoding='utf-8')
text=text.replace('宝箱首次打开时抽取主题物品和公共补给，可能获得面包、火把、铁锭、金锭、绿宝石和少量钻石，不产出世界唯一符咒。',
    '宝箱首次打开时抽取主题物品和公共补给，可能获得面包、火把、铁锭、金锭、绿宝石和少量钻石，不产出世界唯一符咒。另有80%概率额外获得1件钻石装备或1本随机附魔书，每箱至多额外1件；钻石装备含四件护甲及剑、斧、镐、锹、锄，附魔书随机抽取已注册的附魔类型及合法等级。')
text+='\n更新范围：新生成或尚未开启、仍保留战利品表的地宫宝箱。已经开启并生成物品的宝箱不自动补发奖励。\n'
path.write_text(text,encoding='utf-8')
print('Removed spawn egg assets; updated all 7 palace loot tables, flower text and current documentation.')
