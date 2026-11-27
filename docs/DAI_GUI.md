# 地魁（Dai Gui）

当前工程的 Fabric 26.2 实现。不再提供地魁刷怪蛋；正常游玩需使用潘库宝盒右键坤之石，开门演出结束后召唤地魁。地魁不会自然生成。

需要额外安装 **GeckoLib 5.5.8（Fabric 26.2）**，缺失或版本不符合 `>=5.5.8 <5.6` 时 Fabric 在加载阶段拒绝启动。本模组没有内嵌 GeckoLib；联机时客户端和服务器均需安装前置。

现有 188 个模型块和 512×512 贴图保留，转换为 22 根骨骼；另复制 10 个角部方块用于遁地表面显示，因此运行时共 198 个方块。躯干、头与角形成父子结构，双臂增加肘和手腕，双腿增加膝和脚部。可查看[动作姿势图](dai_gui_animation_poses.png)与[右拳→左拳→裂地动画演示](dai_gui_combo.gif)。演示是离线骨骼预览，游戏内光照、碰撞与连招条件需以实际客户端为准。

## 数值

| 项目 | 固定值 |
| --- | ---: |
| 生命 | 1000 |
| 单体挥动、角顶 | 20 |
| 裂地、岩柱、投石、遁地每目标每次命中 | 14 |
| 碰撞箱 | 宽 2.5 格，高 5 格 |
| 经验 | 150 |
| 追击搜索半径 | 40 格 |
| 普攻动作长度 | 右拳 28 tick / 左拳 26 tick / 角顶 30 tick |
| 普攻命中节点 | 右拳 12 tick / 左拳 11 tick / 角顶 13 tick |
| 连招后休息 | 普通 14 tick；暴怒 7 tick |
| 裂地 / 岩柱 / 投石 / 遁地冷却 | 100 / 120 / 75 / 180 tick；暴怒时遁地 115 tick |

护甲、抗性、回血、暴击与难度缩放没有自定义数值。血量低于 50% 时，等当前动作收势后进入 36 tick 暴怒宣示，随后缩短连招休息、加快步态、允许第三段连招，并把遁地冷却缩短到 115 tick。伤害数值保持不变。

## 目标与选招

每 15 tick 扫描一次。优先考虑可见玩家，以及最近 200 tick 内伤害过它的生物。评分结合距离和近期累计伤害；远处或高处的伤害来源另加威胁分。目标超出 40 格、死亡或失效后回到待机。

战斗选择按顺序检查条件和独立冷却：贴身裂地；视线受阻、高处或远距离投石；被多人包围、隔障碍或需要追近时遁地；站定的目标可被岩柱顶起；贴身普攻从右拳或角顶起手。右拳第 22 tick 可直接接左拳，暴怒时左拳第 20 tick 可接角顶，或在裂地冷却允许时接双拳砸地。超出 5 格、有遮挡或等待转阶段时停止追加，保留后摇。

普攻先追踪目标，命中前 4 tick 锁定朝向；伤害要求目标处于前方、4 格以内且无遮挡。攻击开始停止寻路，挥击前 2 tick 有短促前踏。技能目标点在前摇末段提前锁定，并显示地面烟尘圈，之后跟随完整的出招、冲击和收势。技能前摇受到 7 点以上单次伤害时有 28% 概率踉跄，恢复持续 20 tick；目标消失也会完成收势。

裂地限制移动持续 22 tick。投石从抬起的左手附近发出，瞄准已锁定的位置，具有逐 tick 飞行轨迹和一次碰撞结算。遁地穿过低矮障碍，并在出土前寻找无碰撞的地面位置。技能不修改世界方块。

## 掉落

| 掉落物 | 数量与概率 |
| --- | --- |
| 地魁之角 | 必掉 1 |
| 坤卦符石碎片 | 必掉 1–2 |
| 土核结晶 | 必掉 2–4 |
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
    alert --> chase: 18 tick
    chase --> melee_swing: 贴身
    melee_swing --> melee_swing: 距离允许时接下一拳或角顶
    melee_swing --> skill_telegraph: 暴怒左拳接裂地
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
    chase --> enrage: 半血且上一招结束
    idle --> enrage: 半血
    enrage --> chase: 36 tick
    idle --> death
    chase --> death
    melee_swing --> death
    skill_telegraph --> death
    skill_execute --> death
```

`skill_telegraph` 和 `skill_execute` 在代码中按四个技能分别记录，但两段共用同一条 GeckoLib 动画，不在执行时复位。状态起始时间使用世界 gameTime 同步，客户端动画按服务器动作时间定位，迟加入追踪的玩家也能看到当前进度。额外的头部追踪控制器以叠加方式运行，在攻击锁定窗口前淡出。一次只执行一个主状态。

动作采用长段正弦缓动与短段快速挥击，包含腰胸反向扭转、肘腕延迟、屈膝支撑与战裙跟随。死亡动画持续 48 tick，第 32 tick 塌地并掉落物品，48 tick 后移除实体。

| 技能 | 前摇结束 | 命中 / 离手 | 完整动作结束 |
| --- | ---: | ---: | ---: |
| 裂地 | 20 | 24 | 42 |
| 岩柱 | 22 | 26 | 42 |
| 投石 | 26 | 30 | 46 |
| 遁地 | 14 | 随后 14 tick 入土 | 地下追踪后出土 |
| 出土 | — | 12 | 26 |

时间均为服务器 tick。动画过渡的 2 tick 已包含在上述时间中。

## 模型管线

运行时使用 GeckoLib JSON 资源，模型与动作由同一脚本生成：

| 文件 | 作用 |
| --- | --- |
| `docs/dai_gui.bbmodel` | 可编辑源文件，Blockbench 的 **Modded Entity** 格式（`modded_entity`，不是 `java_entity`），贴图内嵌 |
| `tools/build_dai_gui_model.py` | 初始几何 + 调色板贴图 + 预览；会重建源模型，请勿用于覆盖手改模型；同时刷新 GeckoLib 导出 |
| `tools/bbmodel_to_java.py` | 从手改原模型更新旧 Java 快照，并刷新 GeckoLib 导出 |
| `tools/bbmodel_io.py` | `.bbmodel` 读写层；方块材质由 `uv_offset` 反推（128×128 格子、4 列，共 16 个材质） |
| `tools/build_dai_gui_gecko.py` | 当前骨骼拆分、动作姿势和节奏的生成源；生成模型、动画、Blockbench 动画工程及 Java 时间常量 |
| `docs/dai_gui_geckolib.bbmodel` | 带骨骼和 17 组动作的 GeckoLib Blockbench 工程，可打开检查与试调；重新生成会覆盖此文件 |
| `src/main/resources/assets/adventure_long/geckolib/` | 游戏读取的模型与动画 JSON |
| `src/main/java/com/adventure_long/DaiGuiTimings.java` | 与动画一同生成的命中、接招、收势节点 |
| `tools/preview_dai_gui_gecko.py` | 检查全部动作骨骼变换并生成离线姿势图、连招 GIF |

外形改动流程：`docs/dai_gui.bbmodel` → Blockbench 编辑保存 → `python tools/build_dai_gui_gecko.py` → 编译。动画姿势与时间修改 `tools/build_dai_gui_gecko.py`，再运行同一命令。生成的动画工程若做了手工试调，请另存，避免重新生成时覆盖。旧 `DaiGuiModel.java` / `DaiGuiRenderState.java` 仅保留历史几何快照，当前渲染入口是 `DaiGuiGeoModel` / `DaiGuiRenderer`。

验证命令：`gradlew.bat verifyDaiGuiResources` 用 GeckoLib 实际烘焙模型与动画；`gradlew.bat runGameTest` 在独立测试世界验证命中、接招、技能时间轴、目标丢失和死亡移除，测试模组不会打入正式包。

原始外形源仍有 body / head / left_horn / right_horn / left_arm / right_arm / left_leg / right_leg / skirt 九组，导出时按关节拆成 22 根层级骨骼。躯干保留 26→22→14 的锥形收腰（肩宽 52 含双臂、腰 14），肩颈、头部与装备细节沿用当前模型。头与角随胸腰运动，遁地表面角由独立骨骼显示，不再依赖旧 Java 模型直接改写角的 y 坐标。

参考了灾变焰魔源码中“前段追踪、后段锁向、指定 tick 前踏与接招”的组织方式，动作、骨骼与实现均为本工程编写。参考入口：https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/entity/AnimationMonster/BossMonsters/Ignis_Entity.java

头部按**狼/狗头骨结构**建模，配色改按三张设定图（三视图 / 配件分解 / 表情解析）重排（v12）：颅骨宽、吻部长而前伸、下颌在吻下、枕部一级台阶。

- **颅骨**（红棕 mat 4，world 9–20，14 宽 × 10 深）、**枕部台阶**（world 7–9，12 宽）、**吻部**（石狮面甲暖石色 mat 10，8 宽 × 7 高 × 7 深，world 19–26，前探 7 个单位，吻面 z −18）、**下颌**（红棕 mat 4，world 25–27）、**鼻板**（world 19–21，z −19，两颗深鼻孔）。
- **颜色位置**：眼线以上 → 暖石色面甲（额头冠 world 8–16 + 亮金细边 + 额心脊线与额饰）；眼线以下 → 红棕皮；鬃毛 → 暖石色，颅骨后方（world 8–24、z −2…8，18 宽，边缘三对毛尖），下接 body 骨骼上的石肩甲；眼 → 红；角 → 翠玉绿。
- **眼**位于颅骨与吻部交界（world 16–19），斜杏仁形红眼陷在深灰眼窝，外角高、内角下坠，上压眉影与亮金细边。
- **嘴**收小、低位：8 宽 × 6 高（world 20–26，内腔 6×4），约占头面积五分之一；四颗 1×1 门牙 + 两颗 2×3 粗长上犬齿 + 两颗向上的下獠牙（对应表情页的獠牙）+ 三颗下牙。
- **双角**：五段翠玉弯月，自鬃毛顶（x ±3…±8）起，根略外倾、尖内收，角尖 world −4，贴横向生长环纹。

身体按设定图的装备层重排（v12）：胸廓 26 宽 → 腰 14 宽的倒三角不变，材质换成**石刻甲**——胸口、六块腹肌、双肩甲是浅石色（mat 3），缝里暗石色（mat 1），贴图用回字纹加细刻线；肩甲两级台阶（盖板 + 外沿）压在三角肌上；肩胛与小背补红/绿碎石拼贴（对应"岩石肩背"）；腰封改成**宽黑腰带**（mat 10）+ 四颗石钉，下露绿裤（mat 8）与参差下摆（mat 9）；四肢是红棕皮（mat 0），前臂套**金鳞护腕**（mat 7，六边鳞贴图 + 暗色沿口）；脚是灰石蹄足（mat 14）+ 每脚三根深色爪（mat 15）。整体宽约 50 个模型单位（3.1 格），略宽于 2.5 格碰撞箱，属观感溢出。

## 花之魔气

合成：碎片/任意花朵/碎片；任意花朵/地魁之核/任意花朵；空/任意原木/空。
主副手持有增加10点护甲，双持不叠加。右键震地对半径10格内敌对生物及正在攻击玩家的生物造成30点基础伤害，2秒冷却，不消耗、不破坏方块。
