#!/usr/bin/env python3
"""经 Krita MCP 绘制 sfbridge 16x16 像素贴图（透明底）。

流程：create_document(16x16 RGBA) -> 新建绘制层 -> 背景层整幅填全透明
     -> 按像素矩阵逐段 fill_rectangle -> export PNG 到外部资源包 -> 解码校验。

用法:
  python3 draw_textures.py herb      # 只画草药
  python3 draw_textures.py hop       # 只画啤酒花
  python3 draw_textures.py target    # 只画射箭靶
  python3 draw_textures.py altar     # 只画祭坛
  python3 draw_textures.py all        # 画全部四张
"""
from __future__ import annotations

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import krita_mcp as mcp
from png_read import read_rgba

TEX = (
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/"
    "SkyFrontier-1.3.0/resourcepacks/shy-frontier-assets/assets/sfbridge/textures"
)
W = H = 16
PX = tuple[int, int, int, int]


# ---------------- 颜色表（RGB） ----------------

HERB_COLORS = {
    "D": (60, 110, 45),
    "G": (86, 158, 64),
    "L": (138, 200, 110),
    "W": (245, 245, 230),
}

HERB = [
    "................",
    ".......W........",
    "......WLW.......",
    "......LGL.......",
    ".....LGGGL......",
    "......G.G.......",
    "..G...G...G.....",
    ".LGG.G.G.GGL....",
    ".LGGGGGGGG......",
    "..G.G.G.G.G.....",
    "....G...G.......",
    ".....G.G........",
    "......G.........",
    "......G.........",
    ".....DGD........",
    "................",
]

HOP_COLORS = {
    "S": (50, 90, 40),
    "G": (96, 160, 70),
    "L": (140, 196, 104),
    "Y": (214, 200, 96),
}

HOP = [
    ".......SS.......",
    ".......SS.......",
    "......SGGG......",
    ".....SGGGGG.....",
    ".....GLLLGG.....",
    "......GGGGG.....",
    ".....GLLLLGG....",
    "......GGGGG.....",
    ".....GLLLLGG....",
    "......GGGGG.....",
    ".....GLLLLG.....",
    "......GGGYG.....",
    ".......YY.......",
    "................",
    "................",
    "................",
]


def chars_to_pixels(matrix: list[str], colors: dict[str, tuple[int, int, int]]) -> list[list[PX | None]]:
    px: list[list[PX | None]] = []
    for y, row in enumerate(matrix):
        if len(row) != W:
            raise ValueError(f"行 {y} 长度 {len(row)} != {W}: {row!r}")
        line: list[PX | None] = []
        for ch in row:
            if ch == ".":
                line.append(None)
            else:
                r, g, b = colors[ch]
                line.append((r, g, b, 255))
        px.append(line)
    return px


def gen_target() -> list[list[PX | None]]:
    """射箭靶：木框 + 同心圆（白/黑/红/黄/白心）。"""
    wood = (120, 84, 50, 255)
    white = (235, 235, 225, 255)
    black = (40, 40, 40, 255)
    red = (190, 50, 45, 255)
    yellow = (224, 180, 60, 255)
    cx = cy = 7.5
    px: list[list[PX | None]] = []
    for y in range(H):
        line: list[PX | None] = []
        for x in range(W):
            if x in (0, 15) or y in (0, 15):
                line.append(wood)
                continue
            d = math.hypot(x - cx, y - cy)
            if d > 6.0:
                line.append(wood)
            elif d > 5.0:
                line.append(white)
            elif d > 3.6:
                line.append(black)
            elif d > 2.4:
                line.append(red)
            elif d > 1.2:
                line.append(yellow)
            else:
                line.append(white)
        px.append(line)
    return px


def gen_altar() -> list[list[PX | None]]:
    """复活祭坛：石质底座 + 中央悬浮发光符文。"""
    stone = (150, 150, 155, 255)
    stone_d = (96, 96, 102, 255)
    stone_sh = (70, 70, 76, 255)
    cyan = (90, 210, 200, 255)
    gold = (230, 190, 90, 255)
    px: list[list[PX | None]] = []
    for y in range(H):
        line: list[PX | None] = []
        for x in range(W):
            # 底座：y8..15 整块石块，边缘与砖缝加深
            if y >= 8:
                if x in (0, 15) or y == 15:
                    line.append(stone_sh)
                elif (y == 10 or y == 13) and x not in (0, 15):
                    line.append(stone_d)
                elif (x == 4 or x == 11) and y in (8, 9, 11, 12, 14, 15):
                    line.append(stone_d)
                else:
                    line.append(stone)
            else:
                # 上方悬浮符文：菱形青框 + 金心
                dx, dy = abs(x - 7.5), abs(y - 3.5)
                ring = dx + dy
                if 2.0 <= ring <= 3.2:
                    line.append(cyan)
                elif ring < 1.6:
                    line.append(gold)
                else:
                    line.append(None)
        px.append(line)
    return px


# ---------------- 绘制编排 ----------------

def _fill_background_transparent(doc_id: str, active_node_id: str) -> None:
    """默认背景层白色不透明；整幅填全透明，得到 MC 需要的透明底。"""
    info = mcp.call_tool("inspect_document", {"document_id": doc_id})
    layers = (info.get("context") or info)["layers"]
    bg = next((x for x in layers if x["node_id"] != active_node_id), None)
    if bg is not None:
        mcp.fill(doc_id, bg["node_id"], 0, 0, W, H, [0, 0, 0, 0])


def draw(name: str, pixels: list[list[PX | None]], rel_path: str) -> None:
    if len(pixels) != H or any(len(r) != W for r in pixels):
        raise ValueError(f"{name}: 像素矩阵必须为 {H}x{W}")

    mcp.load_skill()
    doc = mcp.create_document(name, W, H)
    doc_id = (doc.get("context") or doc)["document_id"]
    layer = mcp.create_layer(doc_id, f"{name}-layer")
    node_id = (layer.get("context") or layer)["node_id"]
    _fill_background_transparent(doc_id, node_id)

    rects = 0
    for y, row in enumerate(pixels):
        x = 0
        while x < W:
            color = row[x]
            if color is None:
                x += 1
                continue
            x2 = x
            while x2 < W and row[x2] == color:
                x2 += 1
            mcp.fill(doc_id, node_id, x, y, x2 - x, 1, list(color[:3]))
            rects += 1
            x = x2

    out_path = os.path.join(TEX, rel_path)
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    mcp.export(doc_id, out_path, overwrite=True)

    # 解码校验
    w, h, px = read_rgba(out_path)
    opaque = sum(1 for p in px if p[3] > 0)
    colors = sorted({p for p in px if p[3] > 0})
    print(f"[{name}] 矩形 {rects} 个 -> {rel_path}")
    print(f"        {w}x{h}  不透明 {opaque}/256  颜色 {len(colors)}")
    for c in colors:
        print(f"          {c}")
    if w != W or h != H:
        raise ValueError(f"{name}: 导出尺寸 {w}x{h} 非 16x16")


def main(argv: list[str]) -> None:
    target = argv[1] if len(argv) > 1 else "all"
    jobs = {
        "herb":   lambda: draw("sf_herb", chars_to_pixels(HERB, HERB_COLORS), "item/sf_herb.png"),
        "hop":    lambda: draw("sf_hop", chars_to_pixels(HOP, HOP_COLORS), "item/sf_hop.png"),
        "target": lambda: draw("sf_archery_target", gen_target(), "block/sf_archery_target.png"),
        "altar":  lambda: draw("revive_altar", gen_altar(), "block/revive_altar.png"),
    }
    if target == "all":
        for fn in jobs.values():
            fn()
    elif target in jobs:
        jobs[target]()
    else:
        print(f"未知目标: {target}；可选: {', '.join(jobs)} | all")
        sys.exit(1)


if __name__ == "__main__":
    main(sys.argv)
