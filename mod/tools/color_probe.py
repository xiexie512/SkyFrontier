#!/usr/bin/env python3
"""颜色保真探针：16x16 四角填四色 4x4 块，导出 PNG 后读回中心颜色核对。"""
from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import krita_mcp as mcp
from png_read import read_rgba as read_png

OUT = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/sf-mod/assets-source/krita/probe_colors.png"

# (标签, 期望 RGB, 块 x, 块 y)
BLOCKS = [
    ("L", [138, 200, 110], 0, 0),
    ("D", [60, 110, 45],   12, 0),
    ("W", [245, 245, 230], 0, 12),
    ("G", [86, 158, 64],   12, 12),
]


def main() -> None:
    mcp.load_skill()
    doc = mcp.create_document("probe_colors", 16, 16)
    doc_id = (doc.get("context") or doc)["document_id"]
    layer = mcp.create_layer(doc_id, "probe-layer")
    layer_ctx = (layer.get("context") or layer)
    node_id = layer_ctx["node_id"]

    # 默认背景层白色不透明，MC 贴图需透明底：把背景层整幅填成全透明。
    info = mcp.call_tool("inspect_document", {"document_id": doc_id})
    layers = (info.get("context") or info)["layers"]
    bg = next(x for x in layers if x["node_id"] != node_id)
    mcp.fill(doc_id, bg["node_id"], 0, 0, 16, 16, [0, 0, 0, 0])

    for tag, color, bx, by in BLOCKS:
        mcp.fill(doc_id, node_id, bx, by, 4, 4, color)

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    mcp.export(doc_id, OUT, overwrite=True)

    w, h, px = read_png(OUT)
    print(f"尺寸 {w}x{h}")
    for tag, exp, bx, by in BLOCKS:
        cx, cy = bx + 2, by + 2
        got = px[cy * w + cx]
        ok = list(got[:3]) == exp and got[3] == 255
        print(f"  {tag} 期望 {exp} 实得 {list(got)}  {'OK' if ok else 'MISMATCH'}")
    # 透明区抽样（中心 8,8）
    print("  中心(8,8) 像素:", list(px[8*w+8]))


if __name__ == "__main__":
    main()
