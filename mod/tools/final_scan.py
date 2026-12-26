#!/usr/bin/env python3
import os, json, sys, glob

DATA = sys.argv[1] if len(sys.argv) > 1 else \
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0/datapacks/shy-frontier-data/data"
SF = os.path.join(DATA, "sf")
issues = []

def load(p):
    try:
        with open(p, encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:
        issues.append(f"JSON解析失败: {os.path.relpath(p,DATA)} :: {e}")
        return None

# 1) 全量 JSON 解析
all_json = glob.glob(os.path.join(DATA, "**", "*.json"), recursive=True)
for p in all_json:
    load(p)

def id_ns(ref):
    return ref.split(":", 1)[1] if ":" in ref else ref

# 2) 世界生成链
pools = {}
for p in glob.glob(os.path.join(SF, "worldgen/template_pool", "*.json")):
    o = load(p)
    if o:
        name = os.path.splitext(os.path.basename(p))[0]
        pools[name] = o
        for el in o.get("elements", []):
            loc = el.get("element", {}).get("location")
            if loc:
                nbt = os.path.join(SF, "structures", id_ns(loc) + ".nbt")
                if not os.path.exists(nbt):
                    issues.append(f"池 {name} 引用缺失 NBT: {loc}")

for p in glob.glob(os.path.join(SF, "worldgen/structure", "*.json")):
    o = load(p)
    if not o: continue
    name = os.path.splitext(os.path.basename(p))[0]
    sp = o.get("start_pool")
    if sp:
        if id_ns(sp) not in pools:
            issues.append(f"结构 {name} start_pool 缺失: {sp}")
    bio = o.get("biomes", "")
    if isinstance(bio, str) and bio.startswith("#"):
        tagrel = id_ns(bio[1:])
        tag = os.path.join(SF, "tags/worldgen/biome", tagrel + ".json")
        if not os.path.exists(tag):
            issues.append(f"结构 {name} 群系标签缺失: {bio}")

for p in glob.glob(os.path.join(SF, "worldgen/structure_set", "*.json")):
    o = load(p)
    if not o: continue
    for m in o.get("structures", []):
        st = m.get("structure")
        if st:
            if not os.path.exists(os.path.join(SF, "worldgen/structure", id_ns(st) + ".json")):
                issues.append(f"集合 {os.path.basename(p)} 结构缺失: {st}")

# 3) 成就 parent
adv = {}
for p in glob.glob(os.path.join(SF, "advancement", "*.json")):
    o = load(p)
    if o:
        adv[os.path.splitext(os.path.basename(p))[0]] = o
for aid, o in adv.items():
    par = (o.get("display") or {}).get("parent") or o.get("parent")
    if par and not par.startswith("minecraft:"):
        if id_ns(par) not in adv:
            issues.append(f"成就 {aid} parent 缺失: {par}")

# 4) 任务 requires 链
quest_files = {}
for p in glob.glob(os.path.join(SF, "justquests/quests", "**", "*.json"), recursive=True):
    rel = os.path.relpath(p, os.path.join(SF, "justquests/quests"))
    qid = "sf:" + rel[:-5]  # sf:main/main.01
    quest_files[qid] = p
for qid, p in quest_files.items():
    o = load(p)
    if not o: continue
    for req in o.get("requires", []):
        if req not in quest_files:
            issues.append(f"任务 {qid} 前置缺失: {req}")

print(f"扫描 JSON 文件: {len(all_json)} | 任务: {len(quest_files)} | 成就: {len(adv)} | 池: {len(pools)}")
if issues:
    print(f"发现 {len(issues)} 个问题:")
    for i in issues:
        print("  -", i)
    sys.exit(1)
else:
    print("交叉引用全部通过，无缺失引用。")
