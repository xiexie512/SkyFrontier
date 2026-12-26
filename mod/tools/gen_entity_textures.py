#!/usr/bin/env python3
"""生成 bandit/child 的 64x64 实体贴图（UV 区块分部位填色），落外部资源包并回读校验。"""
from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import png_read  # noqa: E402
import png_write  # noqa: E402
from entity_models import MODELS  # noqa: E402

RES = (
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/"
    "SkyFrontier-1.3.0/resourcepacks/shy-frontier-assets/assets/sfbridge"
)
TEX_DIR = os.path.join(RES, "textures", "entity")

# 部位配色：(head, body, arm, leg)
PALETTE = {
    "bandit": {
        "head": (214, 172, 132, 255),
        "body": (86, 58, 38, 255),
        "arm": (98, 68, 46, 255),
        "leg": (48, 40, 34, 255),
    },
    "child": {
        "head": (228, 188, 148, 255),
        "body": (88, 128, 168, 255),
        "arm": (222, 182, 142, 255),
        "leg": (56, 50, 60, 255),
    },
    "ruin_guardian": {
        "head": (122, 118, 110, 255),
        "body": (96, 94, 88, 255),
        "arm": (84, 82, 78, 255),
        "leg": (64, 62, 58, 255),
    },
}


def part_of(bone: str) -> str:
    if bone == "head":
        return "head"
    if bone == "body":
        return "body"
    if "arm" in bone:
        return "arm"
    return "leg"


def gen(model: dict) -> None:
    pal = PALETTE[model["id"]]
    w = h = 64
    px = png_write.solid_grid(w, h, (0, 0, 0, 0))
    for bone in model["bones"]:
        part = part_of(bone["name"])
        color = pal[part]
        for cube in bone.get("cubes", []):
            u, v = cube["uv"]
            cw, ch, _ = cube["size"]
            for yy in range(v, min(v + ch, h)):
                for xx in range(u, min(u + cw, w)):
                    px[yy][xx] = color
    out = os.path.join(TEX_DIR, f"{model['id']}.png")
    png_write.write_rgba(out, w, h, px)

    # 回读校验
    rw, rh, rpx = png_read.read_rgba(out)
    opaque = sum(1 for c in rpx if c[3] > 0)
    print(f"[{model['label']}] {out}  {rw}x{rh}  不透明像素={opaque}")
    assert (rw, rh) == (w, h), "尺寸不符"
    assert opaque > 40, "贴图近乎全透明"


def main() -> None:
    os.makedirs(TEX_DIR, exist_ok=True)
    for model in MODELS.values():
        gen(model)


if __name__ == "__main__":
    main()
