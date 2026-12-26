#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""11.6 蒙皮方块 16 色 + 巡测护目镜：贴图 / 模型 / blockstate / 语言条目（纯 Python 写 PNG）。"""
import json
import struct
import zlib
from pathlib import Path

INST = Path("/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0")
A = INST / "resourcepacks/shy-frontier-assets/assets/sfbridge"

# 与原版 DyeColor 枚举顺序一致（blockstate 的 color= 值就是这些名字）
COLORS = [
    ("white", (0xF9, 0xFF, 0xFE)), ("orange", (0xF9, 0x80, 0x1D)), ("magenta", (0xC7, 0x4E, 0xBD)),
    ("light_blue", (0x3A, 0xB3, 0xDA)), ("yellow", (0xFE, 0xD8, 0x3D)), ("lime", (0x80, 0xC7, 0x1A)),
    ("pink", (0xF3, 0x8D, 0xAA)), ("gray", (0x47, 0x4F, 0x52)), ("light_gray", (0x9D, 0x9D, 0x97)),
    ("cyan", (0x16, 0x9C, 0x9C)), ("purple", (0x89, 0x32, 0xB2)), ("blue", (0x3C, 0x44, 0xAA)),
    ("brown", (0x83, 0x54, 0x32)), ("green", (0x5E, 0x7C, 0x16)), ("red", (0xB0, 0x2E, 0x26)),
    ("black", (0x1D, 0x1D, 0x21)),
]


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


def skin_pixels(rgb):
    """蒙皮：细密织物纹 + 上下压边 + 中线接缝，颜色取自染料。"""
    r, g, b = rgb
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            weave = ((x + (y // 2) * 2) % 4 < 2)  # 斜向织纹
            k = 1.0 if weave else 0.9
            if y in (0, 15):
                k = 0.66                     # 上下压边
            if x == 7:
                k = 0.82                     # 接缝
            if x in (0, 15) and y in (0, 15):
                k = 0.72
            row += [max(0, min(255, int(r * k))), max(0, min(255, int(g * k))),
                    max(0, min(255, int(b * k))), 255]
        rows.append(row)
    return rows


def goggles_pixels():
    """护目镜：双侧镜片 + 鼻梁 + 束带，透明底。"""
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            a = 0
            rgb = (0, 0, 0)
            # 束带
            if y in (6, 7) and (x < 2 or x > 13):
                rgb, a = (58, 44, 32), 255
            # 镜片
            for cx in (5, 10):
                if 3 <= x - cx + cx <= 12 and 5 <= y <= 10:
                    pass
            if 2 <= x <= 7 and 5 <= y <= 10:
                rim = x in (2, 7) or y in (5, 10)
                rgb, a = ((24, 28, 34) if rim else (120, 190, 210)), 255
            elif 8 <= x <= 13 and 5 <= y <= 10:
                rim = x in (8, 13) or y in (5, 10)
                rgb, a = ((24, 28, 34) if rim else (120, 190, 210)), 255
            # 鼻梁
            if 7 <= x <= 8 and 7 <= y <= 8:
                rgb, a = (36, 32, 28), 255
            # 镜片高光
            if x == 3 and y == 6 or x == 9 and y == 6:
                rgb, a = (225, 245, 250), 255
            row += [rgb[0], rgb[1], rgb[2], a]
        rows.append(row)
    return rows


def cube_all(texture):
    return {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": texture},
    }


def main():
    variants = {}
    for name, rgb in COLORS:
        tex = f"sfbridge:block/envelope_skin_{name}"
        write_png(A / "textures/block" / f"envelope_skin_{name}.png", skin_pixels(rgb))
        model_path = A / "models/block" / f"envelope_skin_{name}.json"
        model_path.parent.mkdir(parents=True, exist_ok=True)
        model_path.write_text(json.dumps(cube_all(tex), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        variants[f"color={name}"] = {"model": f"sfbridge:block/envelope_skin_{name}"}

    (A / "blockstates/envelope_skin.json").write_text(
        json.dumps({"variants": variants}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    (A / "models/item/envelope_skin.json").write_text(json.dumps(
        {"parent": "sfbridge:block/envelope_skin_white"}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    write_png(A / "textures/item/surveyor_goggles.png", goggles_pixels())
    (A / "models/item/surveyor_goggles.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated",
         "textures": {"layer0": "sfbridge:item/surveyor_goggles"}}, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8")

    # 语言条目
    for lang, block_name, item_name in (
        ("zh_cn", "蒙皮方块", "巡测护目镜"),
        ("en_us", "Envelope Skin", "Surveyor Goggles"),
    ):
        p = A / "lang" / f"{lang}.json"
        data = json.loads(p.read_text(encoding="utf-8")) if p.exists() else {}
        data["block.sfbridge.envelope_skin"] = block_name
        data["item.sfbridge.surveyor_goggles"] = item_name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"[skin] 16 色贴图 + blockstate + 护目镜贴图 完成：{A}")


if __name__ == "__main__":
    main()
