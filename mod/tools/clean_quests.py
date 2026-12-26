#!/usr/bin/env python3
"""清理 JustQuests 不识别的多余字段；保留已核实合法键。"""
import json, glob, os, sys

QDIR = sys.argv[1]
# 已核实 JustQuests 0.7.4 合法 JSON 键
KNOWN = {"title", "description", "category", "mode", "requires", "repeatable",
         "cooldown_hours", "sort", "objectives", "rewards", "icon", "permission",
         "team", "requires_min", "reset_on_death", "groups", "labels"}
DROP = {"auto_accept", "count_earlier"}

dropped = 0
for f in glob.glob(QDIR + "/**/*.json", recursive=True):
    d = json.load(open(f, encoding="utf-8"))
    changed = False
    for k in list(d):
        if k in DROP:
            del d[k]; dropped += 1; changed = True
        elif k not in KNOWN:
            print(f"[未识别键] {os.path.basename(f)}: {k}")
    if changed:
        json.dump(d, open(f, "w", encoding="utf-8"), ensure_ascii=False, indent=2)

print(f"删除多余键 {dropped} 处")
