#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""门后世界数据包的静态校验：不启动游戏，先把会「世界无法加载」的坑挡下来。

检查项：
 1. dimension / dimension_type / noise_settings / 群系 JSON 全部能解析；
 2. 维度高度、min_y、logical_height 自洽（min_y + height == 2048）；
 3. noise_settings 引用的 density_function 都在包内存在；
 4. biome_source 里引用的 10 个群系都有文件；
 5. 门的方块状态有 10 个 variant，贴图与模型文件齐全。
"""
import json
import sys
from pathlib import Path

INST = Path("/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0")
DATA = INST / "datapacks/shy-frontier-data/data"
ASSETS = INST / "resourcepacks/shy-frontier-assets/assets/sfbridge"

errors = []
notes = []


def load(path: Path):
    if not path.exists():
        errors.append(f"缺文件：{path}")
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as e:  # noqa: BLE001
        errors.append(f"JSON 解析失败：{path} -> {e}")
        return None


def main():
    dim = load(DATA / "sf/dimension/skyfrontier.json")
    dtype = load(DATA / "sf/dimension_type/skyfrontier.json")
    ns = load(DATA / "sf/worldgen/noise_settings/skyfrontier.json")

    if dtype:
        height, min_y, logical = dtype.get("height"), dtype.get("min_y"), dtype.get("logical_height")
        if min_y + height != 2048:
            errors.append(f"高度口径不对：min_y({min_y}) + height({height}) != 2048")
        if logical > height:
            errors.append("logical_height 大于 height")
        if height % 16:
            errors.append("height 必须是 16 的倍数")
        notes.append(f"维度高度 {min_y} ~ {min_y + height - 1}（height={height}, logical={logical}）")

    if ns:
        root = DATA / "sf/worldgen/density_function/skyfrontier"
        refs = set()

        def walk(o):
            if isinstance(o, dict):
                for v in o.values():
                    walk(v)
            elif isinstance(o, list):
                for v in o:
                    walk(v)
            elif isinstance(o, str) and o.startswith("sf:skyfrontier/"):
                refs.add(o)

        walk(ns)
        for p in root.rglob("*.json"):
            walk(json.loads(p.read_text(encoding="utf-8")))
        missing = [r for r in sorted(refs) if not (root / (r[len("sf:skyfrontier/"):] + ".json")).exists()]
        if missing:
            errors.append(f"density_function 引用缺失：{missing}")
        notes.append(f"自定义密度函数 {len(list(root.rglob('*.json')))} 个，引用 {len(refs)} 处")
        if ns.get("sea_level", 0) <= min_y:
            errors.append("sea_level 低于世界底部")

    if dim:
        gen = dim.get("generator", {})
        if gen.get("settings") != "sf:skyfrontier":
            errors.append("维度没有指向 sf:skyfrontier 噪声设置")
        biomes = [b["biome"] for b in gen.get("biome_source", {}).get("biomes", [])]
        if len(biomes) != 10:
            errors.append(f"群系数量不是 10：{len(biomes)}")
        for b in biomes:
            path = DATA / (b.split(":")[1] and f"sf/worldgen/biome/{b.split(':')[1]}.json")
            if not path.exists():
                errors.append(f"群系文件缺失：{b}")
            else:
                data = json.loads(path.read_text(encoding="utf-8"))
                feats = data.get("features")
                if not isinstance(feats, list) or len(feats) != 11:
                    errors.append(f"群系 {b} 的 features 必须是 11 段")
        notes.append("群系：" + "、".join(b.split(":")[1] for b in biomes))

    bs = load(ASSETS / "blockstates/frontier_portal.json")
    if bs:
        variants = bs.get("variants", {})
        if len(variants) != 10:
            errors.append(f"门的方块状态应为 10 个 variant，实际 {len(variants)}")
        for key, v in variants.items():
            model = ASSETS / ("models/" + v["model"].split(":", 1)[1] + ".json")
            if not model.exists():
                errors.append(f"门的模型缺失：{model}")
        notes.append(f"门：{len(variants)} 种")

    tex = ASSETS / "textures/block"
    for name in ["resource_node"]:
        if not (tex / f"{name}.png").exists():
            errors.append(f"贴图缺失：{name}.png")
    portals = list(tex.glob("frontier_portal_*.png"))
    if len(portals) != 10:
        errors.append(f"门贴图应为 10 张，实际 {len(portals)}")
    notes.append(f"门贴图 {len(portals)} 张")

    for n in notes:
        print("  ·", n)
    if errors:
        print("\n[失败]")
        for e in errors:
            print("  ✗", e)
        return 1
    print("\n[通过] 门后世界数据包静态校验无问题")
    return 0


if __name__ == "__main__":
    sys.exit(main())
