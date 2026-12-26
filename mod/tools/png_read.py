#!/usr/bin/env python3
"""纯标准库 PNG 读取（含反过滤，RGBA/灰度/灰度alpha 8-bit，非交错）。
本机无 PIL，校验 Krita 导出贴图时使用。
"""
from __future__ import annotations

import struct
import zlib


def _paeth(a: int, b: int, c: int) -> int:
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    if pb <= pc:
        return b
    return c


def read_rgba(path: str) -> tuple[int, int, list[tuple[int, int, int, int]]]:
    b = open(path, "rb").read()
    assert b[:8] == b"\x89PNG\r\n\x1a\n", "不是 PNG"
    w = h = bit = ctype = None
    idat = b""
    i = 8
    while i < len(b):
        ln = struct.unpack(">I", b[i:i+4])[0]
        typ = b[i+4:i+8]
        chunk = b[i+8:i+8+ln]
        if typ == b"IHDR":
            w, h, bit, ctype = struct.unpack(">IIBB", chunk[:10])
        elif typ == b"IDAT":
            idat += chunk
        elif typ == b"IEND":
            break
        i += 12 + ln
    assert bit == 8, f"位深 {bit} 不支持"
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]  # type: ignore
    bpp = channels
    raw = zlib.decompress(idat)
    stride = w * bpp  # type: ignore
    rows: list[list[int]] = []
    prev = [0] * stride
    pos = 0
    for _ in range(h):  # type: ignore
        ftype = raw[pos]
        line = list(raw[pos+1:pos+1+stride])
        pos += 1 + stride
        out = [0] * stride
        for x in range(stride):
            left = out[x-bpp] if x >= bpp else 0
            up = prev[x]
            upleft = prev[x-bpp] if x >= bpp else 0
            if ftype == 0:
                out[x] = line[x]
            elif ftype == 1:
                out[x] = (line[x] + left) & 255
            elif ftype == 2:
                out[x] = (line[x] + up) & 255
            elif ftype == 3:
                out[x] = (line[x] + (left + up) // 2) & 255
            else:
                out[x] = (line[x] + _paeth(left, up, upleft)) & 255
        rows.append(out)
        prev = out

    px: list[tuple[int, int, int, int]] = []
    for row in rows:
        for x in range(w):  # type: ignore
            ch = row[x*bpp:(x+1)*bpp]
            if ctype == 0:
                px.append((ch[0], ch[0], ch[0], 255))
            elif ctype == 2:
                px.append((ch[0], ch[1], ch[2], 255))
            elif ctype == 4:
                px.append((ch[0], ch[0], ch[0], ch[1]))
            elif ctype == 6:
                px.append((ch[0], ch[1], ch[2], ch[3]))
    return w, h, px  # type: ignore


if __name__ == "__main__":
    import sys
    from collections import Counter
    w, h, px = read_rgba(sys.argv[1])
    cnt = Counter(px)
    print(f"{w}x{h}  像素 {len(px)}  颜色 {len(cnt)}")
    for color, n in cnt.most_common(12):
        print(f"  {color} x{n}")
