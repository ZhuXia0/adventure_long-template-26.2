"""Package the built mod and its separate, mandatory GeckoLib dependency."""
import argparse
import hashlib
import json
import zipfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('--geckolib-jar',type=Path,default=ROOT/'build/geckolib-reference/geckolib.jar')
args=parser.parse_args()
properties=dict(line.split('=',1) for line in (ROOT/'gradle.properties').read_text().splitlines()
                if '=' in line and not line.startswith('#'))
mod=ROOT/f'build/libs/adventure_long-{properties["version"]}.jar'
dependency=args.geckolib_jar
# Official Fabric 26.2 / 5.5.8 artifact, checked against Modrinth's release hash.
assert hashlib.sha1(dependency.read_bytes()).hexdigest()=='fdd9b7b8657a67c7799011a7e5558bf4f99e261b', 'Unexpected GeckoLib artifact'
with zipfile.ZipFile(mod) as z:
    metadata=json.loads(z.read('fabric.mod.json'))
    assert metadata['depends']['geckolib']=='>=5.5.8 <5.6'
    assert not metadata.get('jars'), 'GeckoLib must stay a separate required mod'
    assert not any('CombatTests' in n or 'KunArenaTests' in n or 'AssetCheck' in n or 'adventure_long_test/' in n for n in z.namelist())
    assert 'assets/adventure_long/geckolib/animations/entity/dai_gui.animation.json' in z.namelist()
    for name in ('00_void','01_ground','02_core','03_ruins'):
        assert f'data/adventure_long/structure/kun_palace/{name}.nbt' in z.namelist()
    assert 'data/adventure_long/worldgen/structure_set/kun_palaces.json' in z.namelist()
    assert 'assets/adventure_long/items/panku_box.json' in z.namelist()
with zipfile.ZipFile(dependency) as z:
    license_text=z.read('LICENSE.txt')
output=ROOT/'build/distributions/adventure_long-geckolib-26.2.zip'
output.parent.mkdir(parents=True,exist_ok=True)
instructions=f'''成龙历险记 {properties["version"]} · 地魁出世（Minecraft 26.2 / Fabric / Java 25）

安装：退出游戏，用 mods 目录内的两个 jar 更新游戏的 mods 目录。
替换旧的 adventure_long jar，避免同时保留多个版本；保留已安装的 Fabric API。
需要 Fabric Loader >=0.20.1、Fabric API 0.161.0+26.2、Java >=25。
客户端与服务器均需安装两个 jar；缺少 GeckoLib 时 Fabric 会拒绝启动。

GeckoLib 为单独的 MIT 许可前置，没有内嵌进本模组。
官方发行页：https://modrinth.com/mod/geckolib/version/615kmd6B

地魁：22 根骨骼、17 组动画；右拳接左拳、暴怒第三段/裂地分支；
前段追踪与后段锁向，完整技能前摇、出招、命中、收势及 48 tick 死亡。
当前生命 1000、普攻 20、技能 14。

坤位地宫：仅在主世界新生成的沙漠出现，使用林地府邸级候选间距。
定位：/locate structure adventure_long:kun_palace
宝盒：创造栏或 /give @s adventure_long:panku_box；当前未设置生存获取规则。
主手用宝盒右键地宫中心磁石，约 4 秒开场后召唤地魁；宝盒不消耗。
需要非和平难度、完整地面/光井和加载中的场地。战后复位，冷却 5 分钟。
异常核查：/kunarena status；管理员恢复：/kunarena reset。
本阶段技能不实际破坏地形。旧区块不自动补建。

已通过：正式包构建、GeckoLib 资源烘焙、服务端 GameTest、缺少前置的启动拒绝验证。
另生成离线姿势图和连招 GIF；尚未进行实际客户端对战观感验收。
'''
with zipfile.ZipFile(output,'w',zipfile.ZIP_DEFLATED) as z:
    z.write(mod,'mods/'+mod.name)
    z.write(dependency,'mods/geckolib-fabric-26.2-5.5.8.jar')
    z.writestr('安装说明.txt',instructions)
    z.writestr('GeckoLib-LICENSE.txt',license_text)
    z.write(ROOT/'docs/KUN_PALACE.md','坤位地宫说明.md')
print(output)
