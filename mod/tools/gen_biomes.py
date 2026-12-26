#!/usr/bin/env python3
"""填充两个自定义群系的植被特性与生物生成（仅引用已核实存在的原版条目）。"""
import os, json, sys

DATA = sys.argv[1]
SF = os.path.join(DATA, "sf", "worldgen", "biome")

# 11 个装饰槽位：0 raw 1 lakes 2 underground_structures 3 surface_structures
# 4 strongholds 5 underground_ores 6 underground_decoration 7 fluid_springs
# 8 springs 9 vegetation 10 topography
def empty_slots():
    return [[] for _ in range(11)]

AMBER_FEAT = empty_slots()
AMBER_FEAT[8] = ["minecraft:spring_water"]
AMBER_FEAT[9] = [
    "minecraft:trees_plains", "minecraft:forest_flowers",
    "minecraft:patch_grass_forest", "minecraft:forest_rock", "minecraft:vines",
]
AMBER_FEAT[10] = ["minecraft:freeze_top_layer"]

RUINS_FEAT = empty_slots()
RUINS_FEAT[8] = ["minecraft:spring_water"]
RUINS_FEAT[9] = [
    "minecraft:patch_grass_plain", "minecraft:patch_dead_bush", "minecraft:forest_rock",
]
RUINS_FEAT[10] = ["minecraft:freeze_top_layer"]

AMBER = {
    "features": AMBER_FEAT,
    "spawners": {
        "ambient": [{"type": "minecraft:bat", "weight": 8, "minCount": 1, "maxCount": 2}],
        "creature": [
            {"type": "minecraft:sheep", "weight": 10, "minCount": 2, "maxCount": 4},
            {"type": "minecraft:pig", "weight": 10, "minCount": 2, "maxCount": 4},
            {"type": "minecraft:chicken", "weight": 10, "minCount": 2, "maxCount": 3},
            {"type": "minecraft:cow", "weight": 8, "minCount": 2, "maxCount": 3},
            {"type": "minecraft:fox", "weight": 6, "minCount": 1, "maxCount": 2},
        ],
        "monster": [
            {"type": "minecraft:zombie", "weight": 5, "minCount": 1, "maxCount": 3},
            {"type": "minecraft:skeleton", "weight": 5, "minCount": 1, "maxCount": 3},
            {"type": "minecraft:spider", "weight": 5, "minCount": 1, "maxCount": 2},
            {"type": "minecraft:creeper", "weight": 4, "minCount": 1, "maxCount": 2},
            {"type": "minecraft:enderman", "weight": 2, "minCount": 1, "maxCount": 2},
        ],
        "axolotls": [], "misc": [], "underground_water_creature": [],
        "water_ambient": [], "water_creature": [],
    },
}

RUINS = {
    "features": RUINS_FEAT,
    "spawners": {
        "ambient": [{"type": "minecraft:bat", "weight": 8, "minCount": 1, "maxCount": 2}],
        "creature": [
            {"type": "minecraft:wolf", "weight": 6, "minCount": 1, "maxCount": 3},
            {"type": "minecraft:rabbit", "weight": 8, "minCount": 2, "maxCount": 3},
        ],
        "monster": [
            {"type": "minecraft:zombie", "weight": 7, "minCount": 1, "maxCount": 3},
            {"type": "minecraft:skeleton", "weight": 7, "minCount": 1, "maxCount": 3},
            {"type": "minecraft:spider", "weight": 6, "minCount": 1, "maxCount": 2},
            {"type": "minecraft:creeper", "weight": 5, "minCount": 1, "maxCount": 2},
            {"type": "minecraft:witch", "weight": 3, "minCount": 1, "maxCount": 1},
            {"type": "minecraft:enderman", "weight": 3, "minCount": 1, "maxCount": 2},
        ],
        "axolotls": [], "misc": [], "underground_water_creature": [],
        "water_ambient": [], "water_creature": [],
    },
}

TARGETS = {
    "sf_amber_forest.json": AMBER,
    "sf_ancient_ruins.json": RUINS,
}

for fname, patch in TARGETS.items():
    p = os.path.join(SF, fname)
    d = json.load(open(p, encoding="utf-8"))
    d["features"] = patch["features"]
    d["spawners"] = patch["spawners"]
    d.setdefault("spawn_costs", {})
    json.dump(d, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print("填充:", fname, "features槽", len(d["features"]),
          "怪物", len(d["spawners"]["monster"]))
