#!/usr/bin/env python3
"""生成指定尺寸的全透明 RGBA PNG（标准库，不依赖 PIL）。

用法:
  python3 make_transparent_png.py <out.png> [width] [height]
默认 16x16，用于 Minecraft 自定义物品/方块贴图占位画布。
"""
import struct
import sys
import zlib


def chunk(tag: bytes, data: bytes) -> bytes:
    c = tag + data
    return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)


def make_png(width: int, height: int, rgba: bytes) -> bytes:
    sig = b"\x89PNG\r\n\x1a\n"
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    raw = b""
    stride = width * 4
    for y in range(height):
        raw += b"\x00" + rgba[y * stride:(y + 1) * stride]
    idat = zlib.compress(raw, 9)
    return sig + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def main() -> None:
    out = sys.argv[1]
    w = int(sys.argv[2]) if len(sys.argv) > 2 else 16
    h = int(sys.argv[3]) if len(sys.argv) > 3 else 16
    rgba = b"\x00\x00\x00\x00" * (w * h)
    with open(out, "wb") as f:
        f.write(make_png(w, h, rgba))
    print(f"written {out} ({w}x{h} transparent)")


if __name__ == "__main__":
    main()
