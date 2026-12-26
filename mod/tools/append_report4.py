#!/usr/bin/env python3
import io
REP = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/SkyFrontier-提示词实现对照核验.md"
SEC = """

## 7.13 数据包受限项的落地路径矩阵（2026-12-19）

> 结论：受限项不是"做不了"，而是分属四条不同出路。按"现有配置 / 数据包+命令 / 补装模组 / 写 Java"归类。当前实例 NeoForge 1.21.1、8GB、30fps 档。

### 路径一：现有模组 + 游戏内 GUI 配置（零新代码、零新模组）

| 受限项 | 已装承载模组 | 落地方式 | 局限 |
| --- | --- | --- | --- |
| NPC 对话/按钮/命令链 | CustomNPCs（noppes） | NPC 编辑 GUI 对话页签加台词、命令按钮、挂交易 | 对话/NPC 数据存世界存档，无法纯数据包批量注入 |
| NPC 交易 | CustomNPCs | 交易页签设买卖条目 | 同上 |
| NPC 外貌/体型/服装/手持穿戴 | CustomNPCs | 皮肤页签、模型缩放、装备穿戴 | 自定义模型需额外模型资源 |
| NPC 基础 AI（跟随/返回/游荡/注视/守卫/攻击目标） | CustomNPCs（内置 AI 类：Follow/Return/Wander/Look/Guard/AvoidTarget 等） | AI 页签勾选 | 内置 AI 无复杂换班/昼夜排班 |
| 战斗轻攻击/格挡/闪避/技能/武器差异 | epic-fight | 其配置与装备配置 | 招式/数值需调试 |
| 载具操作/改装/持久化 | MTS Official Pack + Immersive Vehicles + immersive_aircraft | 模组自身世界数据保存 | 跨存档持久化需实测 |
| 加工设备/资源链/配方 | create / connected / new-age / diesel | 数据包 recipes（现有 10 条） | 高级设备链需补配方 |

### 路径二：数据包 + 记分板/命令/KubeJS（不补新模组，桥接层可落地一部分）

| 受限项 | 可行做法 | 依据 |
| --- | --- | --- |
| 声望/关系值 | 记分板存 `sf_reputation` 等；任务奖励用 JustQuests 原生 `CommandReward`（字段 `command`，grant 时在 ServerPlayer 执行）跑 `scoreboard players add @s ...` | 已反编译确认 CommandReward 存在且仅一条 command 字段 |
| 经济/金币 | 记分板金币 + 村民交易/命令兑换；动态供需仍需脚本 | 同上 |
| 扩展奖励 | 数据包可配 `LootTableReward`(战利品表)、`EffectReward`(药水效果)、`BadgeReward`(徽章)、`ChoiceReward`(分支选择)、`CommandReward`(命令) | 已确认奖励类齐全 |
| 任务时限/失败/放弃标记 | KubeJS 监听任务接取与定时检查，超时用命令移除/标记 | JustQuests record codec 无对应字段 |
| 自定义怪物掉落/精英词缀 | 掉落表 + KubeJS 实体属性/掉落事件 | 数据包掉落表已就位 |
| 任务类型扩充 | 除现有外，JustQuests 还提供 FindBiome/GainAdvancement/ReachLocation/BreedAnimal/Cook/Craft/Fish/ReachLevel/Consume/Brew/Enchant/Mine/Smelt 等目标类型 | 已反编译确认目标类 |

### 路径三：补装服务端模组（Modrinth 1.21.1 NeoForge 已核实版本）

| 需求 | 候选模组 | 版本 | 必填依赖 | 备注 |
| --- | --- | --- | --- | --- |
| Boss 多阶段/阶段转换/专属掉落 | L_Ender's Cataclysm | 1.21.1-3.33 | Lionfish-API（未装，需补）+ Curios（已装） | 重型，先加实测帧率 |
| 敌对/友方生物扩充（替代部分自定义怪物） | Friends&Foes | neoforge-5.0.8+mc1.21.1 | 无 | 含铜傀儡/女巫/幻术师等 |
| 守卫/战斗随从 | Guard Villagers | 2.4.14-1.21.1 | 无 | 村民守卫作战 |
| 同伴/婚姻/关系 | MCA Reborn | 7.8.4+1.21.1 | 无 | 关系/家庭体系 |
| 宠物同伴 | Critters and Companions / Chested Companions | 待核 | 待核 | 跟随宠物 |

> 性能提醒：8GB、30fps 档已加载约 70 模组；Boss/生物/随从模组都会增加实体与渲染负载，建议逐项加入、进游戏测帧率后再保留。

### 路径四：在 sfbridge 写 Java（桥接壳已预留 RegisterEvent 扩展点）

| 受限项 | Java 落地方式 | 成本/风险 |
| --- | --- | --- |
| 自定义实体（荒野狼/巨魔/食人魔/沙虫/冰狼/火蜥蜴/魔像/诅咒骑士/法师） | 注册 EntityType + 模型动画（geckolib 已装）+ 属性/AI 目标/掉落 | 模型/动画/数值调试量大，需进游戏反复测 |
| 两个自定义群系注入主世界权重 | TerraBlender API 注册或自定义 biome source（已有 TerraBlender 依赖） | 纯数据包无法加权重 |
| 复杂 NPC AI（避让/换班/守卫调度） | 自定义 Goal 目标类 | 需服务端 AI 逻辑 |
| 道路系统/聚落布局/农田植被匹配 | 自定义 worldgen decorator 或 jigsaw 结构拼图 | 聚落整体布局需生成层配合 |

### 路径五：单机离线无法闭环，需环境实测

服务端启动/联机同步/世界生成一致性；载具/NPC 跨存档持久化；多人下复杂调度状态保存。

### 即时可修（数据包层，不依赖上述路径）

- `side.047` 射箭比赛误用 `stat:interact_with_anvil`（不在 StatObjective 白名单，可能永不计数），应改为 KillMob(骷髅/弓箭手) 或 CollectItem(箭)。
"""
with io.open(REP, "a", encoding="utf-8") as f:
    f.write(SEC)
print("appended", len(SEC.encode("utf-8")))
