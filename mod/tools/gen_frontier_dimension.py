#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
生成「苍穹边境」新维度与世界高度改写的数据包 JSON。

做法：拿原版 1.21.1 的 overworld 噪声设置当模板，
- 把 min_y / height 改成 -512 / 2560；
- 把所有 y 梯度（y_clamped_gradient 与表面规则的 absolute 锚点）按同一比例纵向拉伸，
  使地形从原来的 -64..320 拉到 -512..2048（山更高、谷更深）；
- 引用到的 density_function 全部复制进 sf:skyfrontier/* 命名空间并改写引用，
  避免污染原版，也让主世界与新区可以各用一套。

用法：
  python3 tools/gen_frontier_dimension.py            # 只生成新维度
  python3 tools/gen_frontier_dimension.py --overworld # 额外生成主世界改高数据包（默认不启用）
"""
import json
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

BASE = Path("/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl")
MC = BASE / "meta/libraries/net/minecraft/client/1.21.1/client-1.21.1-official.jar"
INST = BASE / "profiles/SkyFrontier-1.3.0"
PACK = INST / "datapacks/shy-frontier-data"
DATA = PACK / "data"

NEW_MIN_Y = -512
NEW_HEIGHT = 2560
OLD_MIN_Y = -64
OLD_HEIGHT = 384
K = NEW_HEIGHT / OLD_HEIGHT  # 6.6667


def stretch_y(y: float) -> int:
    v = NEW_MIN_Y + (y - OLD_MIN_Y) * K
    return max(NEW_MIN_Y + 1, min(NEW_MIN_Y + NEW_HEIGHT - 1, int(round(v))))


def stretch(node):
    """递归改写 y_clamped_gradient / absolute 锚点。"""
    if isinstance(node, dict):
        if node.get("type") == "minecraft:y_clamped_gradient":
            if "from_y" in node:
                node["from_y"] = stretch_y(node["from_y"])
            if "to_y" in node:
                node["to_y"] = stretch_y(node["to_y"])
            return node
        if set(node.keys()) == {"absolute"}:
            node["absolute"] = stretch_y(node["absolute"])
            return node
        for k, v in list(node.items()):
            node[k] = stretch(v)
        return node
    if isinstance(node, list):
        return [stretch(v) for v in node]
    return node


def rewrite_refs(node, old_prefix="minecraft:overworld/", new_prefix="sf:skyfrontier/"):
    if isinstance(node, dict):
        return {k: rewrite_refs(v, old_prefix, new_prefix) for k, v in node.items()}
    if isinstance(node, list):
        return [rewrite_refs(v, old_prefix, new_prefix) for v in node]
    if isinstance(node, str) and node.startswith(old_prefix):
        return new_prefix + node[len(old_prefix):]
    return node


def dump(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


BIOMES = [
    # id, 中文名, 温度, 湿度, 天空色, 雾色, 草色, 叶色, 水色, 特征列表
    ("meadow", "风息草甸", 0.7, 0.5, 0x8FBFEA, 0xC6DDF2, 0x9BC26A, 0x86B455, 0x4C9BD6,
     ["minecraft:trees_plains", "minecraft:patch_grass_forest", "minecraft:forest_flowers"]),
    ("pine", "铁松林", 0.3, 0.6, 0x7FA6C9, 0xBFD3E2, 0x6F8F5A, 0x4E6E44, 0x3E7FA8,
     ["minecraft:trees_taiga", "minecraft:patch_grass_taiga", "minecraft:patch_large_fern"]),
    ("blossom", "落英林", 0.85, 0.75, 0xA8C8E8, 0xE2D8EE, 0x8FC870, 0xE0A7C6, 0x5BA3D0,
     ["minecraft:trees_flower_forest", "minecraft:flower_flower_forest", "minecraft:patch_grass_forest"]),
    ("canyon", "赤砂峡谷", 1.6, 0.15, 0xBFD8EE, 0xE0D2BC, 0xB49A5E, 0xA88A52, 0x4F86B8,
     ["minecraft:patch_dead_bush", "minecraft:patch_cactus_desert", "minecraft:patch_dry_grass_desert"]),
    ("glacier", "静雪原", -0.6, 0.4, 0xA9C6DE, 0xE8F1F8, 0xC8D8C4, 0x9CB6A8, 0x6FA8C8,
     ["minecraft:trees_taiga", "minecraft:patch_grass_taiga", "minecraft:freeze_top_layer"]),
    ("swamp", "低语沼泽", 0.8, 0.95, 0x88A6C4, 0xB9C6CE, 0x5F7A46, 0x4A6B3C, 0x4A7C6B,
     ["minecraft:trees_swamp", "minecraft:patch_grass_jungle", "minecraft:seagrass_swamp"]),
    ("highland", "苍脊高原", 0.5, 0.35, 0x9DBEE0, 0xD4E0EA, 0x93B77A, 0x7FA469, 0x4B92C0,
     ["minecraft:trees_plains", "minecraft:patch_grass_forest", "minecraft:forest_rock"]),
    ("dune", "流沙丘陵", 1.4, 0.1, 0xC7DCEF, 0xEADFC6, 0xC0AE6C, 0xB09A58, 0x4E8BBC,
     ["minecraft:patch_cactus_desert", "minecraft:patch_dead_bush", "minecraft:desert_well"]),
    ("abyss", "深霾林", 0.2, 0.85, 0x6E7F94, 0x9FA9B6, 0x53705A, 0x3C5A48, 0x33667A,
     ["minecraft:trees_dark_forest", "minecraft:patch_grass_taiga", "minecraft:mushroom_island_vegetation"]),
    ("crystal", "晶簇台地", 0.45, 0.15, 0x9FC2DC, 0xDCE6F0, 0x8FB08A, 0x7CA277, 0x5AA0C8,
     ["minecraft:amethyst_geode", "minecraft:forest_rock", "minecraft:patch_grass_forest"]),
]

BIOME_PARAMS = [
    # temperature, humidity, continentalness(lo,hi), erosion, weirdness, depth
    (0.55, 0.75, 0.55),  # meadow
    (0.35, 0.25, 0.45),  # pine
    (0.10, 0.60, 0.50),  # blossom
    (0.05, 0.10, 0.60),  # canyon
    (-0.45, 0.40, 0.55),  # glacier
    (0.45, -0.35, 0.35),  # swamp
    (0.80, 0.55, 0.45),  # highland
    (0.70, 0.10, 0.55),  # dune
    (-0.15, -0.55, 0.40),  # abyss
    (0.25, 0.30, 0.65),  # crystal
]


def make_biomes():
    out = []
    for (bid, cname, temp, downfall, sky, fog, grass, foliage, water, feats), (t2, h2, c2) in zip(BIOMES, BIOME_PARAMS):
        features = [[] for _ in range(11)]
        features[8] = ["minecraft:spring_water", "minecraft:spring_lava"]
        features[9] = list(feats)
        if bid != "glacier":
            features[10] = ["minecraft:freeze_top_layer"]
        biome = {
            "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground"]},
            "temperature": temp,
            "downfall": downfall,
            "has_precipitation": bid in ("glacier", "swamp", "abyss", "pine"),
            "effects": {
                "sky_color": sky,
                "fog_color": fog,
                "water_color": water,
                "water_fog_color": 0x0A2A3A,
                "grass_color": grass,
                "foliage_color": foliage,
            },
            "features": features,
            "spawners": {
                "ambient": [{"type": "minecraft:bat", "weight": 8, "minCount": 1, "maxCount": 2}],
                "creature": [{"type": "minecraft:sheep", "weight": 6, "minCount": 2, "maxCount": 4},
                             {"type": "minecraft:rabbit", "weight": 4, "minCount": 1, "maxCount": 3}],
                "monster": [{"type": "minecraft:zombie", "weight": 8, "minCount": 1, "maxCount": 3},
                            {"type": "minecraft:skeleton", "weight": 6, "minCount": 1, "maxCount": 2}],
                "water_creature": [{"type": "minecraft:squid", "weight": 2, "minCount": 1, "maxCount": 2}],
            },
            "spawn_costs": {},
        }
        dump(DATA / f"sf/worldgen/biome/frontier_{bid}.json", biome)
        out.append({
            "biome": f"sf:frontier_{bid}",
            "parameters": {
                "temperature": t2,
                "humidity": h2,
                "continentalness": [c2 - 0.12, c2 + 0.12],
                "erosion": [-0.4, 0.4],
                "weirdness": [-1.0, 1.0],
                "depth": 0.0,
                "offset": 0.0,
            },
        })
    return out


def build_frontier():
    with zipfile.ZipFile(MC) as z:
        ns = json.loads(z.read("data/minecraft/worldgen/noise_settings/overworld.json"))
        names = [n for n in z.namelist()
                 if n.startswith("data/minecraft/worldgen/density_function/overworld/") and n.endswith(".json")]
        for n in names:
            sub = n[len("data/minecraft/worldgen/density_function/"):]
            sub = sub[len("overworld/"):]
            obj = json.loads(z.read(n))
            obj = rewrite_refs(obj)
            obj = stretch(obj)
            dump(DATA / "sf/worldgen/density_function/skyfrontier" / sub, obj)

    ns = rewrite_refs(ns)
    ns = stretch(ns)
    ns["sea_level"] = stretch_y(63)
    dump(DATA / "sf/worldgen/noise_settings/skyfrontier.json", ns)

    dim_type = {
        "ambient_light": 0.0,
        "bed_works": True,
        "coordinate_scale": 1.0,
        "effects": "minecraft:overworld",
        "has_ceiling": False,
        "has_raids": False,
        "has_skylight": True,
        "height": NEW_HEIGHT,
        "infiniburn": "#minecraft:infiniburn_overworld",
        "logical_height": NEW_HEIGHT,
        "min_y": NEW_MIN_Y,
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "max_inclusive": 7, "min_inclusive": 0},
        "natural": True,
        "piglin_safe": False,
        "respawn_anchor_works": False,
        "ultrawarm": False,
    }
    dump(DATA / "sf/dimension_type/skyfrontier.json", dim_type)

    dim = {
        "type": "sf:skyfrontier",
        "generator": {
            "type": "minecraft:noise",
            "settings": "sf:skyfrontier",
            "biome_source": {"type": "minecraft:multi_noise", "biomes": make_biomes()},
        },
    }
    dump(DATA / "sf/dimension/skyfrontier.json", dim)
    print("[新维度] data/sf/{dimension,dimension_type,worldgen/noise_settings,worldgen/density_function,worldgen/biome} 已生成")


def build_overworld():
    """主世界改高：独立数据包，默认不启用（已有存档改维度高度有风险）。"""
    d = INST / "datapacks/shy-frontier-tall-overworld"
    if d.exists():
        shutil.rmtree(d)
    (d / "data").mkdir(parents=True)
    (d / "pack.mcmeta").write_text(json.dumps(
        {"pack": {"pack_format": 61, "description": "SkyFrontier 主世界高度 2048~-512（新建存档建议启用）"}},
        ensure_ascii=False, indent=1), encoding="utf-8")
    with zipfile.ZipFile(MC) as z:
        ns = json.loads(z.read("data/minecraft/worldgen/noise_settings/overworld.json"))
        names = [n for n in z.namelist()
                 if n.startswith("data/minecraft/worldgen/density_function/overworld/") and n.endswith(".json")]
        for n in names:
            sub = n[len("data/minecraft/worldgen/density_function/"):]
            sub = sub[len("overworld/"):]
            obj = json.loads(z.read(n))
            obj = rewrite_refs(obj, "minecraft:overworld/", "skyfrontier_tall:tall/")
            obj = stretch(obj)
            dump(d / "data/skyfrontier_tall/worldgen/density_function/tall" / sub, obj)
    ns = rewrite_refs(ns, "minecraft:overworld/", "skyfrontier_tall:tall/")
    ns = stretch(ns)
    ns["sea_level"] = stretch_y(63)
    dump(d / "data/minecraft/worldgen/noise_settings/overworld.json", ns)
    dt = json.loads(zipfile.ZipFile(MC).read("data/minecraft/dimension_type/overworld.json"))
    dt["height"] = NEW_HEIGHT
    dt["logical_height"] = NEW_HEIGHT
    dt["min_y"] = NEW_MIN_Y
    dump(d / "data/minecraft/dimension_type/overworld.json", dt)
    dim = {
        "type": "minecraft:overworld",
        "generator": {"type": "minecraft:noise", "settings": "minecraft:overworld",
                      "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:overworld"}},
    }
    dump(d / "data/minecraft/dimension/overworld.json", dim)
    (d / "pack.mcmeta").rename(d / "pack.mcmeta.off")  # 默认不启用
    print("[主世界改高] datapacks/shy-frontier-tall-overworld 已生成，当前停用（把 pack.mcmeta.off 改名回去即可启用）")


if __name__ == "__main__":
    build_frontier()
    if "--overworld" in sys.argv:
        build_overworld()
