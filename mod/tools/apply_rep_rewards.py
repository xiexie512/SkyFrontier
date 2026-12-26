#!/usr/bin/env python3
"""路径二落地：任务奖励接入声望/金币(命令奖励) + 扩展奖励类型。
不补模组、不写 Java。命令占位符 {player} 由 JustQuests CommandReward 替换。
"""
import json, glob, os, sys, collections

ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]
DRY = "--dry" in sys.argv
DATA = ARGS[0] if ARGS else \
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0/datapacks/shy-frontier-data/data/sf/justquests/quests"

# 各分类命令奖励：(记分板, 数值)
REP = {
    "main":  [("sf_rep_village", 2), ("sf_rep_town", 2), ("sf_gold", 10)],
    "side":  [("sf_rep_village", 1), ("sf_gold", 5)],
    "daily": [("sf_gold", 3)],
    "hidden":[("sf_rep_town", 3), ("sf_gold", 20)],
}
LOOT = "sf:ruin_cache"
VALID_TYPES = {"give_item","xp","title","message","command","effect","loot_table","badge","choice"}

def cmd(score, val):
    return {"type": "justquests:command",
            "command": f"scoreboard players add {{player}} {score} {val}"}

changed = []
for p in sorted(glob.glob(DATA + "/**/*.json", recursive=True)):
    o = json.load(open(p, encoding="utf-8"))
    cat = o.get("category", "")
    rewards = o.setdefault("rewards", [])
    objs = o.get("objectives", [])
    obj_types = [ob.get("type", "").split(":")[-1] for ob in objs]

    # 1) 命令奖励（去重：同 command 已存在则跳过）
    existing_cmds = {r.get("command") for r in rewards if r.get("type") == "justquests:command"}
    for score, val in REP.get(cat, []):
        c = cmd(score, val)
        if c["command"] not in existing_cmds:
            rewards.append(c); existing_cmds.add(c["command"])

    # 2) 探索类目标补遗迹宝箱表
    if "find_structure" in obj_types or "find_biome" in obj_types:
        if not any(r.get("type") == "justquests:loot_table" for r in rewards):
            rewards.append({"type": "justquests:loot_table", "loot_table": LOOT})

    # 3) 主线终章段(.18/.19/.20)与隐藏任务补短时增益
    base = os.path.basename(p)[:-5]
    if (cat == "main" and base.split(".")[-1] in ("18","19","20")) or cat == "hidden":
        if not any(r.get("type") == "justquests:effect" for r in rewards):
            rewards.append({"type": "justquests:effect", "effect": "minecraft:haste",
                            "seconds": 120, "amplifier": 0})

    # 4) 修正 side.047：anvil 统计 -> 击杀骷髅（射箭比赛）
    if base == "side.047":
        for ob in objs:
            if ob.get("type") == "justquests:stat":
                ob.clear()
                ob.update({"type": "justquests:kill_mob", "entity": "minecraft:skeleton", "count": 5})

    # 校验奖励类型合法
    for r in rewards:
        t = r.get("type", "").split(":")[-1]
        if t not in VALID_TYPES:
            raise SystemExit(f"非法奖励类型 {t} in {base}")

    if not DRY:
        with open(p, "w", encoding="utf-8") as f:
            json.dump(o, f, ensure_ascii=False, indent=2)
    changed.append(base)

print(f"{'DRY-RUN ' if DRY else '已写入'}任务数: {len(changed)}")
