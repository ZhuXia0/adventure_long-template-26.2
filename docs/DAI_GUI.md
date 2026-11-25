# 地魁（Dai Gui）

当前工程的 Fabric 26.2 可运行实现。创造栏内有“地魁刷怪蛋”；右键地面生成一只，可在命名前使用刷怪蛋自定义名称。地魁是独立敌对 Boss，没有封印、召唤或跨装备联动。

实体外形由 134 个模型块组成，使用 512×512 像素材质图。可查看[由同一份几何数据生成的三视图](dai_gui_preview.png)。模型与预览的源数据在 `tools/build_dai_gui_model.py`；游戏内光照、透视与动画需以实际客户端为准。

## 数值

| 项目 | 固定值 |
| --- | ---: |
| 生命 | 100 |
| 单体挥动、角顶 | 10 |
| 裂地、岩柱、投石、遁地每目标每次命中 | 6 |
| 碰撞箱 | 宽 2.5 格，高 5 格 |
| 经验 | 150 |
| 追击搜索半径 | 40 格 |
| 普通挥动间隔 | 24 tick；暴怒时 15 tick |
| 裂地 / 岩柱 / 投石 / 遁地冷却 | 100 / 120 / 75 / 180 tick；暴怒时遁地 115 tick |

护甲、抗性、回血、暴击与难度缩放没有自定义数值。血量低于 50 时只加快挥动和遁地节奏，伤害保持不变。

## 目标与选招

每 15 tick 扫描一次。优先考虑可见玩家，以及最近 200 tick 内伤害过它的生物。评分结合距离和近期累计伤害；远处或高处的伤害来源另加威胁分。目标超出 40 格、死亡或失效后回到待机。

战斗选择按顺序检查条件和独立冷却：贴身裂地；视线受阻、高处或远距离投石；被多人包围、隔障碍或需要追近时遁地；站定的目标可被岩柱顶起；贴身时交替左右臂横挥和角顶。技能前摇受到 7 点以上单次伤害时有 28% 概率踉跄。裂地限制移动持续 22 tick。投石有逐 tick 飞行轨迹和一次碰撞结算。遁地穿过低矮障碍，并在出土前寻找无碰撞的地面位置。技能不修改世界方块。

## 掉落

| 掉落物 | 数量与概率 |
| --- | --- |
| 地魁之角 | 必掉 1 |
| 坤卦符石碎片 | 必掉 1–2 |
| 土核结晶 | 必掉 2–4 |
| 砖红厚皮 | 0–2，等概率 |
| 墨绿战裙残片 | 12% 掉 1 |
| 地魁之核 | 4% 掉 1；仅展示材料 |

## 音效资源清单

现版复用 Minecraft 自带的 3D 距离衰减声音，无外部音频文件。事件在服务端按动作节点触发；岩石与土粒子承担可视提示。

| 节点 | 当前声音事件 |
| --- | --- |
| 待机喉音、警觉 | `RAVAGER_AMBIENT` |
| 行走踏地、地下角划地 | `GRAVEL_STEP` |
| 左右挥动破风、命中 | `PLAYER_ATTACK_SWEEP`、`PLAYER_ATTACK_STRONG` |
| 角顶命中 | `STONE_HIT` |
| 裂地合拢、死亡碎裂 | `GRAVEL_BREAK` |
| 岩柱顶起、投石离手与砸地 | `STONE_BREAK` |
| 技能前摇、遁地跃出、暴怒宣示 | `RAVAGER_ROAR` |
| 受击 | `RAVAGER_HURT` |
| 刷怪蛋出土 | `GRAVEL_BREAK` |

## 动画状态机

```mermaid
stateDiagram-v2
    [*] --> spawn
    spawn --> idle
    idle --> alert: 发现目标
    alert --> chase: 9 tick
    chase --> melee_swing: 贴身
    melee_swing --> chase: 收势
    chase --> skill_telegraph: 条件与冷却允许
    skill_telegraph --> skill_execute: 前摇完成
    skill_execute --> chase: 收势
    skill_telegraph --> burrow_enter: 遁地
    burrow_enter --> burrow_move
    burrow_move --> emerge
    emerge --> chase
    skill_telegraph --> stagger: 重击且韧性判定通过
    stagger --> chase
    chase --> idle: 目标失效
    idle --> death
    chase --> death
    melee_swing --> death
    skill_telegraph --> death
    skill_execute --> death
```

`skill_telegraph` 和 `skill_execute` 在代码中按四个技能分别记录。`enrage` 是独立同步的叠加层，不占主状态；它调整动作速率与肩背姿态。双角分别为独立模型部件，遁地移动时仅显示双角。死亡以石屑粒子和塌土粒子收尾。一次只执行一个主状态。
