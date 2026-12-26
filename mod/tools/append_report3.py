#!/usr/bin/env python3
import io
REP = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/SkyFrontier-提示词实现对照核验.md"
SEC = """

## 7.12 支线任务语义核对清单（待用户确认，未擅自改）

> 规则 1：不脑补剧情内容。以下为标题/目标语义不一致或弱替代条目，确认目标后再统一改 JSON。

### A. 目标物品/统计与标题明显不符（建议修正）

| 任务 | 标题 | 当前目标 | 问题 |
| --- | --- | --- | --- |
| side.001 | 寻找走失的山羊 | collect_item stone | 收石头与寻山羊无关 |
| side.022 | 寻找迷路的孩子 | collect_item stone | 收石头与寻孩子无关，宜为 interact_entity 村民 |
| side.034 | 沼泽采药 | collect_item stone | 应收沼泽植物类物品 |
| side.047 | 射箭比赛 | stat interact_with_anvil | anvil 交互不在 JustQuests StatObjective 内置统计内，可能永不计数；宜改为击杀骷髅/收集箭矢类目标 |

### B. 弱替代（原版无对应实体/结构，用原版近似项）

| 任务 | 标题 | 当前替代 | 说明 |
| --- | --- | --- | --- |
| side.011 | 清剿盗匪营地 | kill zombie | 原版无盗匪实体 |
| side.039 | 驱逐遗迹盗匪 | kill zombie | 同上 |
| side.016 | 侦察废弃据点 | find_structure #minecraft:village | 原版无据点结构 |
| side.035 | 沙漠商队护送 | find_structure #minecraft:village | 原版无商队结构 |
| side.032 | 采集啤酒花 | collect wheat | 原版无啤酒花作物 |
| side.021 | 修缮木桥 | place stone_bricks | 木桥宜用木板/木栅栏 |
| side.037 | 修筑农田水渠 | collect water_bucket | 水渠宜为放置水/方块目标 |
| side.018 | 洞穴除蝠 | kill bat | 原版蝙蝠非洞穴主要怪物 |

### 说明
- 这些条目的 JSON 字段合法、可被 JustQuests 加载，只是剧情语义与目标未对齐；不影响主线链与日常任务运行。
- A 组中 side.047 存在"可能无法完成"的计数风险，建议优先确认。
"""
with io.open(REP, "a", encoding="utf-8") as f:
    f.write(SEC)
print("appended", len(SEC.encode("utf-8")))
