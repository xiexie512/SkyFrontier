#!/usr/bin/env python3
"""
批量生成遗迹世界生成链（纯数据包，NeoForge 1.21.1）：
worldgen/template_pool、worldgen/structure、worldgen/structure_set、tags/worldgen/biome/has_structure
NBT 模板位于 data/sf/structures/<name>.nbt，location 引用 sf:<name>。
"""
import os, json, sys

DATA = sys.argv[1]
SF = os.path.join(DATA, "sf")

# 模板 -> 所属集合与群系标签
# 集合: (结构标签名, 绑定原版群系, spacing, separation, salt)
SETS = {
    "ancient_ruins": {
        "tag": "sf:has_structure/ancient_ruins",
        "biomes": [
            "minecraft:forest", "minecraft:taiga", "minecraft:old_growth_taiga",
            "minecraft:old_growth_pine_taiga", "minecraft:plains", "minecraft:meadow",
        ],
        "spacing": 34, "separation": 12, "salt": 410011,
    },
    "guzhong": {
        "tag": "sf:has_structure/guzhong",
        "biomes": [
            "minecraft:plains", "minecraft:forest", "minecraft:meadow",
            "minecraft:savanna", "minecraft:sunflower_plains",
        ],
        "spacing": 32, "separation": 11, "salt": 410022,
    },
    "city": {
        "tag": "sf:has_structure/city",
        "biomes": [
            "minecraft:plains", "minecraft:taiga", "minecraft:forest",
            "minecraft:river", "minecraft:beach",
        ],
        "spacing": 36, "separation": 13, "salt": 410033,
    },
}

# 模板名 -> 集合
STRUCT = {
    "ancient_ruin": "ancient_ruins",
    "ancient_ruin_light": "ancient_ruins",
    "ancient_ruin_medium": "ancient_ruins",
    "ancient_ruin_heavy": "ancient_ruins",
    "guzhong_hall": "guzhong",
    "guzhong_hall_stonetile": "guzhong",
    "guzhong_house": "guzhong",
    "guzhong_house_darktile": "guzhong",
    "city_wall_tower": "city",
    "city_wall_tower_damaged": "city",
    "stone_bridge": "city",
}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def main():
    for name, setkey in STRUCT.items():
        cfg = SETS[setkey]
        ns = f"sf:{name}"
        # template_pool（注册表 id = 文件路径 sf:<name>）
        pool = {
            "name": f"sf:{name}",
            "fallback": "minecraft:empty",
            "elements": [
                {
                    "weight": 1,
                    "element": {
                        "element_type": "minecraft:single_pool_element",
                        "location": ns,
                        "projection": "rigid",
                    },
                }
            ],
        }
        w(os.path.join(SF, "worldgen/template_pool", f"{name}.json"), pool)

        # structure
        struct = {
            "type": "minecraft:jigsaw",
            "biomes": "#" + cfg["tag"],
            "max_distance_from_center": 80,
            "project_start_to_heightmap": "WORLD_SURFACE_WG",
            "size": 1,
            "spawn_overrides": {},
            "start_height": {"absolute": 0},
            "start_pool": f"sf:{name}",
            "step": "surface_structures",
            "terrain_adaptation": "beard_thin",
            "use_expansion_hack": False,
        }
        w(os.path.join(SF, "worldgen/structure", f"{name}.json"), struct)

    # structure_set
    structures_by_set = {k: [] for k in SETS}
    for name, setkey in STRUCT.items():
        structures_by_set[setkey].append({"structure": f"sf:{name}", "weight": 1})
    for setkey, members in structures_by_set.items():
        cfg = SETS[setkey]
        sset = {
            "structures": members,
            "placement": {
                "type": "minecraft:random_spread",
                "salt": cfg["salt"],
                "spacing": cfg["spacing"],
                "separation": cfg["separation"],
            },
        }
        w(os.path.join(SF, "worldgen/structure_set", f"{setkey}.json"), sset)

    # biome tags
    for setkey, cfg in SETS.items():
        tag = {"values": cfg["biomes"]}
        rel = cfg["tag"].split(":", 1)[1]
        w(os.path.join(SF, "tags/worldgen/biome", f"{rel}.json"), tag)

    print("生成结构:", len(STRUCT), "集合:", len(SETS))


if __name__ == "__main__":
    main()
