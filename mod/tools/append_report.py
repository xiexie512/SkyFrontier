#!/usr/bin/env python3
# 追加 7.10 节到核验报告
import io

REP = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/SkyFrontier-提示词实现对照核验.md"

SECTION = """

## 7.10 四轮：遗迹世界生成链落地 + 群系填充 + 任务字段/成就补齐（2026-12-19 19:40）

> 范围：纯数据包/资源包/桥接模组内置数据，未新增 Java 类、未改模组核心逻辑（提示词规则 3）。数据源 `datapacks/shy-frontier-data/data`，已 rsync 三存档副本（各 198 个 JSON）。

### ① 已离线落地

| 项 | 内容 | 校验结果 |
| --- | --- | --- |
| 结构 NBT 模板修复 | 11 个遗迹模板由规整 SNBT 重建为合法原始 NBT（未 gzip，DataVersion 3953）；修正未注册方块 `ultramarine:roof_tile`→已注册 `ultramarine:gray_roof_tiles` | 解码器回读：size/palette/blocks 全部对齐，State 索引不越界，0 未注册方块；旧 NBT 备份 `backup-nbt-20261219/` |
| 遗迹世界生成链 | 11 个 `template_pool`（single_pool_element → `sf:<模板>`）+ 11 个 `structure`（jigsaw，`start_pool`=池路径 id，`biomes` 带 `#` 标签引用，surface_structures / beard_thin）+ 3 个 `structure_set`（random_spread，spacing 32–36 / separation 11–13，盐值唯一）+ 3 个 `has_structure` 群系标签，绑定原版 plains/forest/taiga/meadow/savanna/river/beach 等 | 交叉引用 0 错误：池→NBT、结构→池、集合→结构全部指向存在条目；JSON 198 份 0 解析错误 |
| 群系特性与生物填充 | `sf:sf_amber_forest`（温带林：羊/猪/鸡/牛/狐 + 僵尸/骷髅/蜘蛛/苦力怕/末影，植被 trees_plains/forest_flowers/patch_grass_forest/forest_rock/vines）；`sf:sf_ancient_ruins`（荒野遗迹：狼/兔 + 僵尸/骷髅/蜘蛛/苦力怕/女巫/末影，patch_grass_plain/patch_dead_bush/forest_rock）；11 个装饰槽位对齐 | 引用的 placed_feature 与实体均取自模组群系白名单，0 未核实条目 |
| 任务字段清理 | 98 个任务移除 JustQuests 0.7.4 不识别的 `auto_accept`、`count_earlier`（共 196 处）；保留已核实合法键：title/description/category/requires/repeatable/cooldown_hours/sort/objectives/rewards/icon/team/requires_min/reset_on_death/groups/labels | 8 类目标（collect_item/kill_mob/interact_entity/submit_item/trade_villager/find_structure/place_block/stat）与 4 类奖励（give_item/xp/title/message）字段与对应类逐一匹配；主线前置链 0 断裂；20 个日常 `repeatable=true` + `cooldown_hours=24` 已正确 |
| 成就补齐 | 新增 5 个可达成原版 trigger 成就：`resource_iron`(收铁锭)→`resource_gem`(钻石)、`builder`(石砖)、`combat_skirmish`(杀骷髅)、`explorer_village`(进原版村庄)；均挂 `sf:root` | 成就树 parent/requirements/criteria 一致性校验通过；不依赖未注入主世界的自定义群系 |

### ② 仍受模组能力 / 环境限制，未做到提示词完整度

| 受限项 | 原因 | 可行路径（超出本轮纯数据包范围） |
| --- | --- | --- |
| 两个自定义群系未注入主世界权重 | TerraBlender 4.1.0.8 仅提供 Java API（`EndBiomeRegistry`/`IExtendedBiomeSource`）注册群系；纯数据包 `biome_modifier` 只能改已有群系的特性/生物，不能把新群系加入 multi_noise biome source 选择权重 | 需 NeoForge Java 注册群系或自定义 biome source；遗迹结构已绑定原版群系，可在主世界正常生成，不依赖这两个新群系 |
| `explore_ruins` 成就暂不可达成 | 其条件检查 `sf:sf_ancient_ruins`/`sf:sf_amber_forest` 两个未注入群系 | 群系注入主世界后自动可达成；或改为检查已生成的 `sf:` 遗迹结构 |
| NPC 对话/交易/日程路线/外貌体型服装 | CustomNPCs 世界数据，需游戏内 GUI 配置；无纯数据包文本注入通道 | 游戏内逐个配置 NPC 数据 |
| 声望 / 经济 / 买卖供需 / 关系奖励 | 需服务端 Java 逻辑读写；JustQuests 0.7.4 奖励 codec 不支持金钱/声望/关系类型 | 服务端模组或脚本事件扩展 |
| NPC AI 日常导航/避让/守卫换班、Boss 多阶段与阶段转换/专属掉落、同伴招募升级复活、道路系统与聚落实体布局/农田植被按聚落匹配 | 属实体 AI / 服务端生成逻辑，数据包无法实现 | 对应服务端模组或 Java 开发 |
| 任务时限 / 放弃标记 / 声望奖励 / 关系奖励 | JustQuests 0.7.4 record codec 无对应字段（硬塞会被忽略或报错） | 更换任务模组或扩展其数据类 |
| 任务目标-标题语义错配 | 个别支线目标物品与剧情不符（如 side.001 找山羊却收石头、side.022 找孩子收石头、side.034 采药收石头、side.047 射箭比赛用 anvil 统计）；属内容层调整，按规则 1 未擅自脑补 | 待确认目标物后统一改 JSON |
| 服务端启动 / 联机 / 世界生成一致性 / 载具与 NPC 持久化实测 | GUI 通道与在线环境不可达，本轮离线完成 | 进专用服务端或联机环境实测 |

### ③ 生效前提（本轮改动已落地）

- **存档内数据包**：三副本已同步。任务/成就/掉落表可在游戏内 `/reload` 重载；**世界生成结构（structure/set/pool/群系标签）与新群系需重启世界后在新区块生效**，已生成区块不会回溯补结构。
- **sfbridge 内置数据包**：当前运行中 jar（222 条目）仍为旧数据，本轮世界生成链/池/新成就/新 NBT 尚未打入。**需退出游戏后**执行 `bash sf-mod/build.sh` 重建并覆盖 `mods/sfbridge-1.3.0-neoforge-1.21.1.jar`（build.sh 已全量复制 `data/`）；Java 源码本轮无改动。
- 重启后回归：启动日志无 `worldgen`/`justquests`/`advancement` 报错；新遗迹在林地/平原/山地自然出现；成就树新增 5 个条目；日常任务 24h 冷却生效。
"""

with io.open(REP, "a", encoding="utf-8") as f:
    f.write(SECTION)
print("appended, bytes:", len(SECTION.encode("utf-8")))
