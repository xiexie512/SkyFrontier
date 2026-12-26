#!/usr/bin/env python3
"""由 entity_models.py 骨架生成 GeckoLib geo JSON 到外部资源包。

输出：<resourcepack>/assets/sfbridge/geo/entity/<id>.geo.json
"""
from __future__ import annotations

import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from entity_models import MODELS

RES = (
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/"
    "SkyFrontier-1.3.0/resourcepacks/shy-frontier-assets/assets/sfbridge"
)
GEO_DIR = os.path.join(RES, "geo", "entity")


def to_geo(model: dict) -> dict:
    bones = []
    for b in model["bones"]:
        bone: dict = {"name": b["name"], "pivot": b["pivot"]}
        if "parent" in b:
            bone["parent"] = b["parent"]
        if "rotation" in b:
            bone["rotation"] = b["rotation"]
        cubes = []
        for c in b.get("cubes", []):
            cube: dict = {
                "origin": c["origin"],
                "size": c["size"],
                "uv": c["uv"],
            }
            if c.get("mirror"):
                cube["mirror"] = True
            cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": f"geometry.{model['id']}",
                    "texture_width": model["texture_width"],
                    "texture_height": model["texture_height"],
                    "visible_bounds_width": 2,
                    "visible_bounds_height": 2.5,
                    "visible_bounds_offset": [0, 0.75, 0],
                },
                "bones": bones,
            }
        ],
    }


def main() -> None:
    os.makedirs(GEO_DIR, exist_ok=True)
    for key, model in MODELS.items():
        geo = to_geo(model)
        out = os.path.join(GEO_DIR, f"{model['id']}.geo.json")
        with open(out, "w", encoding="utf-8") as f:
            json.dump(geo, f, ensure_ascii=False, indent=2)
        n_cubes = sum(len(b.get("cubes", [])) for b in model["bones"])
        print(f"[{model['label']}] {out}  bones={len(model['bones'])} cubes={n_cubes}")


if __name__ == "__main__":
    main()
