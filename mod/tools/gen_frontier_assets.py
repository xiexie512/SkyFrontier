#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成门后世界十座门与资源点的贴图 / 模型 / 方块状态（纯 Python 写 PNG，不依赖 Pillow）。"""
import json
import math
import struct
import zlib
from pathlib import Path

INST = Path("/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0")
A = INST / "resourcepacks/shy-frontier-assets/assets/sfbridge"

# 十座门的颜色（与群系主色对应）
COLORS = [
    (0x9B, 0xC2, 0x6A), (0x4E, 0x6E, 0x44), (0xE0, 0xA7, 0xC6), (0xC0, 0x8B, 0x4E),
    (0xC8, 0xE4, 0xF2), (0x4A, 0x7C, 0x6B), (0x93, 0xB7, 0x7A), (0xD8, 0xC0, 0x7C),
    (0x3C, 0x5A, 0x48), (0x9C, 0x8C, 0xE0),
]
NAMES = ["meadow", "pine", "blossom", "canyon", "glacier", "swamp", "highland", "dune", "abyss", "crystal"]


def write_png(path: Path, pixels, size=16):
    raw = b"".join(b"\x00" + bytes(row) for row in pixels)
    def chunk(tag, data):
        c = struct.pack(">I", len(data)) + tag + data
        return c + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def portal_pixels(rgb):
    r, g, b = rgb
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            inner = x in (1, 14) or y in (1, 14)
            if edge:
                row += [18, 20, 24, 255]
            elif inner:
                row += [max(0, r // 3), max(0, g // 3), max(0, b // 3), 255]
            else:
                # 中间是流动的光：竖向条纹 + 斜向亮带
                wave = 0.55 + 0.45 * math.sin((x * 0.9 + y * 1.7) * 1.1)
                band = 1.0 if (x + y) % 7 in (0, 1) else 0.78
                k = wave * band
                row += [min(255, int(r * k + 30)), min(255, int(g * k + 24)), min(255, int(b * k + 40)), 235]
        rows.append(row)
    return rows


def node_pixels():
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 2.2:
                row += [210, 230, 245, 255]           # 晶心
            elif d < 3.4:
                row += [140, 110, 210, 255]           # 晶体
            elif d < 5.0:
                row += [86, 70, 130, 255]             # 晶簇暗部
            else:
                n = ((x * 7 + y * 13) % 5) * 4
                row += [52 + n, 54 + n, 62 + n, 255]  # 石座
        rows.append(row)
    return rows


def main():
    tex = A / "textures/block"
    for i, (name, rgb) in enumerate(zip(NAMES, COLORS)):
        write_png(tex / f"frontier_portal_{name}.png", portal_pixels(rgb))
    write_png(tex / "resource_node.png", node_pixels())

    # 方块状态：十种 boss 值各自指向一张贴图的模型
    variants = {f"boss={i}": {"model": f"sfbridge:block/frontier_portal_{name}"} for i, name in enumerate(NAMES)}
    (A / "blockstates").mkdir(parents=True, exist_ok=True)
    (A / "blockstates/frontier_portal.json").write_text(json.dumps({"variants": variants}, indent=2), encoding="utf-8")
    (A / "blockstates/resource_node.json").write_text(json.dumps(
        {"variants": {"": {"model": "sfbridge:block/resource_node"}}}, indent=2), encoding="utf-8")

    for name in NAMES:
        (A / "models/block").mkdir(parents=True, exist_ok=True)
        (A / f"models/block/frontier_portal_{name}.json").write_text(json.dumps({
            "parent": "minecraft:block/cube_all",
            "render_type": "minecraft:translucent",
            "textures": {"all": f"sfbridge:block/frontier_portal_{name}"},
        }, indent=2), encoding="utf-8")
    (A / "models/block/resource_node.json").write_text(json.dumps({
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "sfbridge:block/resource_node"},
    }, indent=2), encoding="utf-8")

    (A / "models/item/frontier_portal.json").write_text(json.dumps(
        {"parent": "sfbridge:block/frontier_portal_meadow"}, indent=2), encoding="utf-8")
    (A / "models/item/resource_node.json").write_text(json.dumps(
        {"parent": "sfbridge:block/resource_node"}, indent=2), encoding="utf-8")
    print("门与资源点的贴图/模型/方块状态已生成")


if __name__ == "__main__":
    main()
