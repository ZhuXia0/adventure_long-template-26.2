# 坤位地宫：Fabric 26.2 实施方案

本文件是对用户初版规格的工程调整方案。第一阶段的结构、潘库宝盒和场地控制器已实现；最终行为、与本方案的差异和验证范围见 [实施说明](KUN_PALACE.md)。以当前工程为基准：Minecraft 26.2、Fabric Loader 0.20.1、Fabric API 0.161.0+26.2、Java 25、GeckoLib 5.5.8。

## 1. 采用的架构

采用「四份固定 NBT 模板 + 自定义 Structure/TemplateStructurePiece + 服务端 SavedData 场地控制器 + 宝盒右键磁石」。不使用随机房间、模板池、刷怪笼计时、命令方块、全局记分板或重复命令扫描。

建筑可见部分继续使用原版方块；中心磁石仍为原版 lodestone。新增一个正式注册的潘库宝盒物品，不增加控制方块。控制状态存进世界 SavedData，与现有 TalismanClaims 的实现方式一致。无需强行把逻辑塞进刷怪笼、合成器或 marker。

参考灾变 Burning_Arena_Structure 的固定偏移拼接、旋转和 DATA 标记处理，以及 AltarOfFire_Block_Entity 的「交互校验 → 服务端计时 → 成功生成后提交」流程。只借鉴组织方式，不复制建筑或素材。

## 2. 对初版必须做的修正

| 初版 | 实施调整及原因 |
| --- | --- |
| 1.20.5+/1.21 基准 | 固定为当前工程 26.2，不套用旧物品组件、目录和序列化接口 |
| 100 血、普攻 10、技能 6、11 态 | 当前源代码已为 1000 血、普攻 20、技能 14，18 个主状态、17 组动画；场地方案不修改它们 |
| 自定义 Structure，同时 type=minecraft:jigsaw | 注册 adventure_long:kun_palace；直接生成四个 TemplateStructurePiece，不用 Jigsaw 或 list_pool_element |
| DATA 标记在所有路径自动消失 | 在自定义 Piece 回调里明确清理标记；不依赖直接 /place template 或结构方块 load 执行初始化 |
| 纯数据包自然生成后立刻运行 init | 原版数据包没有通用的“任意结构生成完成”函数回调；采用模组初始化路径 |
| Delay=-1 停用刷怪笼 | 原版遇到 -1 会重设延迟；不能用作 dormant |
| Min/MaxSpawnDelay=2000000000 锁死 | 26.2 原版保存这些字段时仍写 short，重载会截断；该值转换为 -27648 |
| MaxNearbyEntities=1 保证唯一 | 只是局部同类计数，不是 arenaId/UUID 唯一锁；不能解决卸载和多场地隔离 |
| “不可破坏”的 reinforced_deepslate | 生存可破坏，只是极慢；也不能替代服务端保护规则 |
| 纸张标记模拟正式宝盒、全局玩家扫描 | 注册 PankuBoxItem，直接处理服务端右键磁石，不用定时 advancement 轮询 |
| 战后重载整个地面模板 | 只撤销场地逻辑自己改过的位置，保护玩家建筑、掉落、中心磁石及存档状态 |
| 全局常量中心和全局 dg_boss 标签 | 每个地宫独立 arenaId、维度、中心与 bossUuid，多座地宫可以同时战斗 |
| 放置模板 include entities 影响命令方块 | 该选项控制实体，命令方块属于方块实体；本方案模板不保存活实体与命令方块 |
| 初版目录中 dg: 写进文件名 | 冒号只用于资源 ID；物理目录使用 namespace/path，pack.mcmeta 在独立数据包根目录 |

不沿用“原版回调只在自然生成生效”的绝对描述。是否调用标记取决于实际放置路径及 Piece 的 postProcess；本方案只支持自然生成、自定义结构 /place 和专用调试入口。

## 3. 生成频率：以林地府邸为基准，只在沙漠

直接核对了当前 26.2 游戏包中的 data/minecraft/worldgen/structure_set/woodland_mansions.json：spacing=80、separation=20、spread_type=triangular。

建议第一版结构集为：

```json
{
  "structures": [
    { "structure": "adventure_long:kun_palace", "weight": 1 }
  ],
  "placement": {
    "type": "minecraft:random_spread",
    "spacing": 80,
    "separation": 20,
    "spread_type": "triangular",
    "salt": 184703921
  }
}
```

使用独立 salt，避免与府邸候选位置相关。spacing/separation 单位为区块：每个 80×80 区块的区域产生一个候选点，即 1280×1280 格的候选网格；这不是保证每隔 1280 格有一座建筑，也不是“每个区块有 1/80 概率”。候选点还要通过沙漠、地形及结构冲突检查。

生物群系标签 data/adventure_long/tags/worldgen/biome/has_structure/kun_palace.json：

```json
{ "replace": false, "values": ["minecraft:desert"] }
```

结构的 biomes 引用 #adventure_long:has_structure/kun_palace。仅在 overworld 的生成上下文接受候选点，防止其他维度复用 desert 时意外生成。

“只在沙漠”采用严格口径：除中心生物群系外，还检查实际占地各列对应地表高度的 biome，全部为 minecraft:desert 才接受。先完成低成本检查，再做占地检查。沙漠边界、陡坡和结构冲突会进一步降低实际数量。

这保证候选密度与府邸相同量级，不保证玩家寻找距离完全相同。严格沙漠覆盖也比仅检查中心更稀疏。落地后用同一批固定种子统计“每百万格面积的数量、每百万格沙漠面积的数量、随机出生点最近距离”，与原版府邸比较中位数和分位数。先固定本参数，不同时叠加 frequency 折扣；必要时仅调 spacing/separation，保留独立 salt，并记录新旧存档边界。

## 4. 选址和固定模板

保留以中心为局部 (0,0,0) 的场地，Y=0 为主要战斗地面，半径 18、总占地 37×37。随机四向旋转，同一结构的所有部件使用相同原点和旋转。圆形地面保持露天；此处“地宫”表示地下空腔和地表遗迹，不改成封闭地下大厅。

选址先采样中心、外环与角点地表高度，建议最大高差不超过 6 格、中心与代表高度相差不超过 3 格。以采样中位高度为基准，在自定义 Piece 中进行有限基础填充和占地内开挖，禁用整片 beard 适配。若有水/熔岩、巨大悬空基础、露天空间无法保证，拒绝候选点，不随意切掉高山。避免与村庄、沙漠神殿和同类地宫的已登记结构包围盒相交；只做局部 StructureManager 查询，不在生成线程跨区块强加载或全世界 locate。

四模板保留视觉分工：

| 模板 | 内容 | 生成方式 |
| --- | --- | --- |
| 00_void | 地下空腔、底板、侧壁、信标底座与透明链下段 | 允许明确写入 air，只在指定掩膜挖空 |
| 01_ground | 可裂土层、石环、卦纹、中心磁石 | 只放自身定义的方块，空白不覆盖其他层 |
| 02_core | 门口、光井、碎石、状态灯和中心演出构件 | 使用 structure_void/忽略 air 保护其他层 |
| 03_ruins | 八断柱、光井墙、侧向光源、音符盒和 DATA 标记 | 只放遗迹方块，不包含隐藏命令机关室 |

在每个 Piece 的放置设置中区分“挖空所需的 air”和“不得覆盖的空白”；明确处理 structure_void。不能简单让四个完整长方体按顺序覆盖。世界生成按区块执行，不能把四个 Piece 的添加顺序当作整个建筑在某一 tick 原子完工的保证。

数据标记只在一个模板内定义一次：core、boss_spawn、四个 burrow_exit、light_column、arena_bound。标记回调收到的坐标已由模板放置转换，不能再重复旋转；其他由局部偏移推导的坐标则统一变换一次。回调幂等登记位置并移除自身，不刷 Boss，不改激活状态。

不同区块标记可能先后到达：使用 requiredMarkers 位集记录，缺少标记时保持未就绪。控制器在相关区块可用后检查实际核心、地面和标记，完成后才允许交互。不在世界生成工作线程直接修改共享 SavedData；使用服务端可消费的登记队列/首次加载校验完成提交。

## 5. 原版方块与视觉可行性

保留 dirt/stone 系地面、八卦图案、四遁地口、磁石光闸及绿黄光柱的设定。中心光柱链在磁石移开时通光，磁石归位后熄灭；不能同时承诺“中心磁石归位”和“信标光柱常亮”。检查光链时还要检查下方 3×3 金属底座及上方一直到天空的阻挡。

中心列各层与周围底板、空腔属于互斥位置。例如 (0,-6,0) 的 beacon 会占用底板圆盘中的一个位置；613 是掩膜格数，不是最终 613 块深板岩砖再额外加一块信标。

Y=-2..-5 只有 4 格空腔，地魁碰撞箱高 5 格，不能把它当作可站立的地下战斗室。地魁出场和战斗都发生在 Y=0 上方；地下只承载机关视觉与遁地演出，不允许 Boss 实体被放进四格高空间。生成前验证 2.5×5 碰撞箱的净空。

悬浮碎石优先选稳定的 tuff 方块；若保留 gravel，使用不受重力的 block_display 演出或经验证的支撑方案。不能先移除 barrier 再期待砂砾持续悬空。展示实体带 arenaId，战后只清理本场演出实体。

八个 note_block 若需要底鼓，要使用确实映射为 basedrum 的基底（例如 stone），或直接由服务端播放 NOTE_BLOCK_BASEDRUM；不假定 reinforced_deepslate 的乐器一定正确。中心列不放不透明灯，灯放旁列。

## 6. 潘库宝盒交互

新增 adventure_long:panku_box，最大堆叠 1，不消耗。只有主手对已登记场地的中心 lodestone 右键，且玩家在合理交互距离内、存活、非旁观者，才进入激活流程。服务端处理一次，副手与客户端仅提供反馈，避免双触发。未登记的普通磁石不会响应。

不要求放入隐藏 crafter；不使用纸张 custom_data、advancement 或命令来识别核心流程。宝盒本轮仅负责开启坤位地宫，不加入封印、其他卦门或恶魔机制。

“全场 1 个”解释为同一场只接受一项激活事务，不限制多人世界只能有一名持有人。若将来要求“全服唯一且永不丢失”，应另做物品领取、玩家死亡、容器转移、离线及管理员恢复的独立规则；这不能靠 maxStackSize(1) 保证。本方案不擅自决定宝盒获取途径，不把宝盒掉进虚空或玩家死亡作为刷出第二个 Boss 的条件。

## 7. 状态、演出和恢复

新增 KunArenaSavedData 与 KunArenaManager，使用现有工程的 SavedDataType/Codec 方式保存。每个场地的权威记录包含：

```text
schemaVersion, arenaId, dimension, center, structureOrigin, rotation
arenaRadius=18, combatRadius=14, floorY, spawnPos, burrowExits[4]
phase, phaseTicks, generationComplete, requiredMarkers
encounterId, spawnReservedUuid, bossUuid, activationPlayerUuid
lastSeenBossTick, cooldownUntil, resetCursor
changes[{pos, beforeState, placedState, encounterId}]
```

SavedData 是场地状态的唯一权威来源；Boss 内保存 arenaId、encounterId 和 GlobalPos 作为绑定与恢复校验信息，不维护第二套可独立改写的 phase。客户端仅同步演出所需的 phase、时间和坐标。

| 状态 | 行为 | 出口 |
| --- | --- | --- |
| DORMANT | 地宫完整，尚未开战 | 宝盒交互通过 → OPENING |
| OPENING | 固定 80 tick 演出，事件按节点触发一次 | 校验区块和净空 → SPAWNING |
| SPAWNING | 保存召唤事务和预留 UUID，执行服务器生成 | addFreshEntity 成功 → ACTIVE；不满足条件则等待或回退 |
| ACTIVE | 存活期绑定、范围约束、血条和参与者检测 | 死亡 → RESETTING；长期无人/异常 → SUSPENDED |
| SUSPENDED | 场地卸载、和平模式移除、Boss 不明缺失等暂停状态 | 重新校验 UUID/区块后恢复或执行明确重置 |
| RESETTING | 分批撤销本场改动、清理展示、归位光闸 | 完成 → COOLDOWN |
| COOLDOWN | 默认 6000 tick（5 分钟）不可重开，可配置 | 到期且结构完整 → DORMANT |

OPENING 的节点：0/20/40/60 tick 改变卦纹、磁石、门口和碎石演出；80 tick 开始召唤事务。每个节点持久化完成位，加载后补齐未提交节点，不能把一个 20 tick 区间内的方块替换每 tick 重做。区块不足时暂停演出计时，不跨区块继续挖空或生成 Boss；玩家离开后不长期强加载。

地魁已具有 32 tick SPAWN 动画。祭坛演出不再额外生成第二只展示地魁，也不把主体同时置为 EMERGE，避免双重出土。地魁死后等其 48 tick 死亡流程和掉落结算完成，再进入场地复位。

## 8. 防重复和多场地

1. 激活锁：服务器主线程对本 arenaId 的 phase 进行检查并立即提交 OPENING；同 tick 多玩家只会一人成功。
2. 事务锁：SPAWNING 先保存 encounterId、预留实体 UUID，再尝试生成；只有 addFreshEntity 成功才提交 ACTIVE。
3. 实体校验：通过 arenaId + encounterId + UUID 关联，不使用全局 @e[tag=dg_boss,limit=1]。Boss 加载时向场地登记，已有 UUID 则复用。
4. 未加载不等于死亡：UUID 查不到时，先确认其可能所在区块状态，不直接重刷。载入未完成或无法证明死亡时进入 SUSPENDED。
5. 崩溃恢复：SavedData 与实体区块存盘不是同一个原子事务；靠预留 UUID、实体加载登记及保守暂停进行对账。不能承诺仅用一个布尔值即可跨断电“严格一次”。已加载范围发现重复 encounter 实体时，保留登记的一只，清理其他未结算副本并记录日志。
6. 每个场地独立保存，两个沙漠地宫可同时开启，互不复位、互不抢 Boss。

## 9. 地魁接入点

将场地逻辑接在现有 DaiGuiEntity 中，新增独立接口，不改现有单次伤害和动画时间节点：

```text
bindArena(arenaId, encounterId, GlobalPos home, radius, exits)
validateTargetInArena(target)
clampGroundTarget(point, effectRadius)
chooseBurrowExit(target)
notifyArenaBossLoaded / notifyArenaDeathFinished
```

普通刷怪蛋生成的地魁没有 arenaId，仍按当前野外 AI 运行。场地版目标选择只接受半径 18 内、合理高度区间内的目标；超出边界返回中心。按碰撞箱和转身余量约束实体中心，不能只把中心限在 18 后允许身体穿出。暂不强制关住玩家，利用门口演出和边界提示防误解，保留撤退路径。

技能落点限制在半径 14 内，按效果半径留边：如裂地伤害范围半径 2.5，落点到中心最多 11.5，才能避免伤害越过可裂土层。投石在场地边界终止，不打到外部路人。范围约束与生成概率无关。

场地遁地使用四个明确出口，在目标附近按距离选择，使用当前 floorY 和空腔碰撞校验。暴怒时从同四出口更快选点，不自行增加到八出口。停止依赖 Heightmap 获取顶部来出土，否则可能传到断柱顶或玩家屋顶。

当前裂地、岩柱是粒子/伤害效果，不修改世界。第一阶段保持这套行为，只让固定地宫在开场/复位时改变掩膜内预设位置；技能临时土层、实体岩柱和绕行另列第二阶段。这样不在本次建筑接入中同时改变所有技能碰撞和寻路。

若第二阶段启用真实改块，所有改动必须经 ArenaTerrainJournal：只允许 r≤14、限定 Y、高度/方块白名单、无方块实体位置；保存原始 BlockState，有限配额。重置时仅当当前位置仍等于本场 placedState 才恢复，避免覆盖玩家后来放的方块。失败的写入也要可重试或回退，绝不批量重载覆盖整栋建筑。

## 10. 几何计数：保留设计尺寸，修正错误口径

| 初版数值 | 校验结果与处理 |
| --- | --- |
| r≤14：613 | 正确，整数圆盘 x²+z²≤196 |
| 石环 396 | 对应 196<x²+z²≤324；初版写“r=15..18”若严格取 225≤x²+z² 则仅 312，需改成外环差集定义 |
| 门洞 r≤3：29 | 正确 |
| 卦纹 8、同心纹 52+84 | 需明确坐标集合才能验算；8+52+84=144，应解释为卦纹与两环合计，单两环为 136 |
| 光井框 r=5：32 | 可定义为整数圆盘 D5-D4：81-49=32；若按半径恰好等于 5 不是 32 |
| 碎石 50 | 初版 49≤x²+z²≤81 且 (x+z)%3=0 实算为 38；建议保留此公式并改计数为 38，若坚持 50 须提供独立 50 点坐标表 |
| 空腔 2452 | 613×4 的毛掩膜正确；扣除玻璃、light、其他占位后不再是 2452 个 air |
| 底板 613 | 圆盘毛掩膜正确；扣除中心 beacon 等后最终同材质方块数需重新统计 |
| 中心 7 格透明链 | Y=-6..0 共 7 格，但 lodestone 是关闭光闸，不透明；通光链不能称七格全部透明 |

最终以模板导出脚本按“最终坐标→最终方块”的集合验算，检查部件交集、唯一中心和通光链，不能把覆盖前的每层数量相加当成完工用料。

## 11. 拟新增文件

```text
src/main/java/com/adventure_long/
  worldgen/KunPalaceStructure.java
  worldgen/KunPalacePiece.java
  worldgen/KunPalaceStructures.java
  arena/KunArenaManager.java
  arena/KunArenaSavedData.java
  arena/KunArenaRecord.java
  arena/KunArenaNetworking.java
  arena/ArenaTerrainJournal.java        # 第二阶段真实地形使用
  PankuBoxItem.java
src/client/java/com/adventure_long/client/
  KunArenaEffectsClient.java
src/main/resources/data/adventure_long/
  structure/kun_palace/00_void.nbt
  structure/kun_palace/01_ground.nbt
  structure/kun_palace/02_core.nbt
  structure/kun_palace/03_ruins.nbt
  worldgen/structure/kun_palace.json
  worldgen/structure_set/kun_palaces.json
  tags/worldgen/biome/has_structure/kun_palace.json
src/main/resources/assets/adventure_long/
  items/panku_box.json
  models/item/panku_box.json
  textures/item/panku_box.png
tools/build_kun_palace_templates.py
src/gametest/java/com/adventure_long/KunArenaTests.java
```

26.2 实际使用 structure/ 单数路径。四个模板 ID 如 adventure_long:kun_palace/00_void，不在文件名中写冒号。不需要 template_pool、processor_list 数据文件或 mcfunction。生成使用 Piece 的放置设置处理 air、structure_void 与标记，不做一份会提前抹掉所有 DATA 标记的 processor_list。

本模组自带 data/ 资源不新增 pack.mcmeta。只有未来独立导出数据包才在包根放 pack.mcmeta；26.2 当前游戏元数据 data pack 版本为 107.1，不能照搬 1.21 的 pack_format。世界生成注册和 JSON 修改后重启；已有区块不自动补建筑，使用新探索区域或调试 /place structure adventure_long:kun_palace。直接 /place template 不等于完整场地初始化。

## 12. 实施顺序和验收

1. 模板与世界生成：固定四模块，原版方块地貌，沙漠与坡度检查，府邸间距；/locate 与 /place 可调试。
2. 交互与状态：注册宝盒、中心识别、80 tick 演出、UUID 召唤事务，绑定现有地魁；第一版不启用技能真实改块。
3. 恢复与演出：多场地、卸载/重启、死亡复位、显示实体清理、客户端演出补帧。
4. 后续独立迭代：可裂土层、短暂岩柱、可控浅坑与寻路，需要单独完整验证。

必须验收：四向旋转坐标；所有标记清除；跨区块生成与卸载；沙漠边界拒绝；陡坡/河流拒绝；与原版遗迹相交拒绝；多人同 tick 激活；两个地宫同时战斗；Boss 存活/死亡各阶段重启；Boss UUID 暂不可见不重刷；中心光闸开关；地魁净空与遁地出口；48 tick 死亡后复位；无前置依然拒绝启动；外部玩家建筑和掉落不被重置清除。

## 参考依据

- 当前游戏包：26.2 minecraft-common.jar 内 data/minecraft/worldgen/structure_set/woodland_mansions.json 与 structure/mansion.json。
- 当前游戏代码：BaseSpawner.serverTick/load/save；确认 -1 重新初始化和 short 序列化。
- 当前工程：DaiGuiEntity.java、DaiGuiTimings.java、TalismanClaims.java。
- 灾变固定模板拼接：https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/structures/Burning_Arena_Structure.java
- 灾变祭坛召唤：https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/blockentities/AltarOfFire_Block_Entity.java
- Fabric 26.2 SavedData：https://docs.fabricmc.net/26.2/develop/serialization/saved-data
- Fabric 26.2 方块实体：https://docs.fabricmc.net/26.2/develop/blocks/block-entities
