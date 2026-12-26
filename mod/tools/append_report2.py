#!/usr/bin/env python3
import io
REP = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/SkyFrontier-提示词实现对照核验.md"
SEC = """

## 7.11 收尾：jar 重建覆盖 + 命名规范化 + 全量交叉引用扫描（2026-12-19 20:45）

> 7.10 ③ 中"需退出游戏后重建"的待办已完成。

- **jar 已重建并覆盖**：游戏退出后执行 `sf-mod/install_jar.sh`，旧活跃 jar 自动备份为 `sfbridge-old-204322.jar.bak`；新包 `mods/sfbridge-1.3.0-neoforge-1.21.1.jar`（131853 字节）校验通过。包内计数：结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9。
- **命名规范化**：孤立掉落表 `terrain_ore_关联.json`（中文文件名、无任何引用）重命名为 `terrain_ore_mixed.json`，源与三存档副本同步；包内剩余非 ASCII 文件名 0。
- **全量扫描**：`tools/final_scan.py` 遍历 198 个 JSON 解析合法性，并核对 池→NBT、结构→池、结构→群系标签、集合→结构、成就 parent、任务 requires 前置链，交叉引用 0 缺失（`minecraft:` 前缀视为原版内置节点）。
- **生效前提**：任务/成就/掉落表下次启动即加载；**世界生成结构（structure/set/pool/群系标签）需在新区块自然生成**，已生成区块不回溯补结构；两个自定义群系仍未注入主世界权重（受限，见 7.10 ②）。
- **待进游戏实测**（离线无法闭环）：启动日志无 `worldgen`/`justquests`/`advancement` 报错；新遗迹在林地/平原/山地出现；成就树新增 5 个条目；日常任务 24h 冷却；30fps 档稳定帧率（#27）。
"""
with io.open(REP, "a", encoding="utf-8") as f:
    f.write(SEC)
print("appended", len(SEC.encode("utf-8")))
