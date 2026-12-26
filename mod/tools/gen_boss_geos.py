#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""为九位守护者生成各自的低模 geo（同一套骨架，按人设改比例与挂件）。

做法：不重画 UV 布局，沿用 64×64 贴图上的 uv 区块，只改骨骼尺寸与附加立方体，
这样现有九张贴图不用重画也不会串图。
"""
import json
from pathlib import Path

INST = Path("/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0")
GEO = INST / "resourcepacks/shy-frontier-assets/assets/sfbridge/geo/entity"

DEFAULT = dict(body=(10, 12, 6), head=(8, 8, 8), arm=(4, 11, 5), leg=(4, 10, 4))

# id: 身体/头/手臂/腿 尺寸 + 额外立方体（name, origin, size, uv, 贴到哪根骨）
PROFILES = {
    "stone_mason": dict(body=(12, 13, 7), head=(9, 9, 9), arm=(5, 12, 6), leg=(5, 10, 5),
                        extras=[("apron", (-5, 9, -4), (10, 7, 1), (40, 40), "body")]),
    "grove_ranger": dict(body=(9, 12, 5), head=(8, 8, 8), arm=(3, 12, 4), leg=(3, 12, 4),
                         extras=[("hood", (-4, 29, -5), (8, 4, 9), (32, 48), "head")]),
    "tide_fisher": dict(body=(9, 11, 6), head=(8, 8, 8), arm=(3, 10, 4), leg=(4, 10, 4),
                        extras=[("hat", (-6, 29, -6), (12, 2, 12), (0, 48), "head")]),
    "grave_keeper": dict(body=(10, 14, 6), head=(8, 9, 8), arm=(3, 14, 5), leg=(4, 11, 4),
                         extras=[("cloak", (-5, 6, 3), (10, 16, 1), (48, 40), "body")]),
    "courier": dict(body=(8, 11, 5), head=(8, 8, 8), arm=(3, 10, 4), leg=(3, 11, 4),
                    extras=[("satchel", (-6, 13, -3), (3, 5, 4), (56, 40), "body")]),
    "artificer": dict(body=(11, 12, 7), head=(8, 8, 8), arm=(5, 11, 5), leg=(4, 9, 5),
                      extras=[("pack", (-4, 12, 3), (8, 8, 3), (0, 40), "body")]),
    "gardener": dict(body=(9, 12, 6), head=(8, 8, 8), arm=(3, 11, 4), leg=(4, 10, 4),
                     extras=[("basket", (5, 10, -3), (4, 4, 4), (24, 48), "body")]),
    "bridge_warden": dict(body=(12, 14, 7), head=(8, 8, 8), arm=(5, 13, 6), leg=(5, 11, 5),
                          extras=[("shield", (-11, 12, -4), (2, 10, 8), (32, 32), "left_arm")]),
    "star_scholar": dict(body=(8, 13, 5), head=(7, 10, 7), arm=(3, 13, 4), leg=(3, 12, 3),
                         extras=[("cape", (-4, 4, 2), (8, 18, 1), (48, 48), "body")]),
}


def build(pid: str, cfg: dict) -> dict:
    bw, bh, bd = cfg["body"]
    hw, hh, hd = cfg["head"]
    aw, al, ad = cfg["arm"]
    lw, ll, ld = cfg["leg"]

    head_y = 10 + bh
    body = {"name": "body", "pivot": [0, 10, 0], "parent": "main",
            "cubes": [{"origin": [-bw // 2, 10, -bd // 2], "size": [bw, bh, bd], "uv": [16, 16]}]}

    head = {"name": "head", "pivot": [0, head_y, 0], "parent": "body",
            "cubes": [{"origin": [-hw // 2, head_y, -hd // 2], "size": [hw, hh, hd], "uv": [0, 0]}]}

    arm_pivot_y = 10 + bh - 1
    arm_y = arm_pivot_y - al
    right_arm = {"name": "right_arm", "pivot": [-bw // 2, arm_pivot_y, 0], "parent": "body",
                 "cubes": [{"origin": [-bw // 2 - aw, arm_y, -ad // 2], "size": [aw, al, ad], "uv": [40, 16]}]}
    left_arm = {"name": "left_arm", "pivot": [bw // 2, arm_pivot_y, 0], "parent": "body",
                "cubes": [{"origin": [bw // 2, arm_y, -ad // 2], "size": [aw, al, ad], "uv": [24, 16]}]}

    right_leg = {"name": "right_leg", "pivot": [-2, 10, 0], "parent": "main",
                 "cubes": [{"origin": [-lw // 2 - 1, 10 - ll, -ld // 2], "size": [lw, ll, ld], "uv": [0, 16]}]}
    left_leg = {"name": "left_leg", "pivot": [2, 10, 0], "parent": "main",
                "cubes": [{"origin": [1, 10 - ll, -ld // 2], "size": [lw, ll, ld], "uv": [16, 48]}]}

    bones = [{"name": "main", "pivot": [0, 0, 0]}, body, head, right_arm, left_arm, right_leg, left_leg]

    for name, origin, size, uv, parent_bone in cfg.get("extras", []):
        bones.append({"name": name, "pivot": [0, 10, 0], "parent": parent_bone,
                      "cubes": [{"origin": list(origin), "size": list(size), "uv": list(uv)}]})

    return {"minecraft:geometry": [{
        "description": {
            "identifier": f"geometry.{pid}",
            "texture_width": 64,
            "texture_height": 64,
            "visible_bounds_width": 2,
            "visible_bounds_height": 2.5,
            "visible_bounds_offset": [0, 0.75, 0],
        },
        "bones": bones,
    }]}


def main():
    for pid, cfg in PROFILES.items():
        path = GEO / f"{pid}.geo.json"
        path.write_text(json.dumps(build(pid, cfg), ensure_ascii=False, indent=1), encoding="utf-8")
        print("生成", path.name)
    print("九位守护者低模已生成（共用 64×64 UV 布局）")


if __name__ == "__main__":
    main()
