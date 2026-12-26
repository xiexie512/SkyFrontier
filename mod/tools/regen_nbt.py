#!/usr/bin/env python3
"""
把 structures 目录下规整的 SNBT 模板重建为合法原始 NBT（未 gzip，1.21.1）。
- 修正未注册方块名（BAD_BLOCK_MAP）。
- 校验 palette 索引不越界。
用法: python3 regen_nbt.py <structures_dir>
"""
import os, re, glob, struct, sys, json

# 未注册/错误引用 -> 已注册方块名
BAD_BLOCK_MAP = {
    "ultramarine:roof_tile": "ultramarine:gray_roof_tiles",
}

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG, TAG_FLOAT, TAG_DOUBLE, \
    TAG_BYTEARR, TAG_STRING, TAG_LIST, TAG_COMPOUND, TAG_INTARR, TAG_LONGARR = range(13)


def i16(v): return struct.pack(">h", v)
def i32(v): return struct.pack(">i", v)
def u16(v): return struct.pack(">H", v)
def s(value):
    b = value.encode("utf-8")
    return u16(len(b)) + b


def enc_list_int(vals):
    # 仅输出 element type + count + 元素；外层 TAG_LIST 由字段头写入
    return bytes([TAG_INT]) + i32(len(vals)) + b"".join(i32(v) for v in vals)


def parse_snbt(text):
    m = re.search(r"size:\[(-?\d+),(-?\d+),(-?\d+)\]", text)
    size = [int(x) for x in m.groups()]
    pal = re.findall(r'\{Name:"([^"]+)"', text)
    blocks = []
    for pm in re.finditer(r"\{Pos:\[(-?\d+),(-?\d+),(-?\d+)\],State:(\d+)\}", text):
        x, y, z, st = pm.groups()
        blocks.append(([int(x), int(y), int(z)], int(st)))
    return size, pal, blocks


def encode(size, pal, blocks):
    out = bytearray()
    # root compound, empty name
    out += bytes([TAG_COMPOUND]) + b"\x00\x00"
    # DataVersion int
    out += bytes([TAG_INT]) + s("DataVersion") + i32(3953)
    # size list<int>
    out += bytes([TAG_LIST]) + s("size")
    out += enc_list_int(size)
    # entities: empty list<compound>
    out += bytes([TAG_LIST]) + s("entities") + bytes([TAG_COMPOUND]) + i32(0)
    # palette list<compound>
    out += bytes([TAG_LIST]) + s("palette") + bytes([TAG_COMPOUND]) + i32(len(pal))
    for name in pal:
        out += bytes([TAG_COMPOUND]) + b"\x00\x00"
        out += bytes([TAG_STRING]) + s("Name") + s(name)
        out += bytes([TAG_END])
    # blocks list<compound>
    out += bytes([TAG_LIST]) + s("blocks") + bytes([TAG_COMPOUND]) + i32(len(blocks))
    for pos, state in blocks:
        out += bytes([TAG_COMPOUND]) + b"\x00\x00"
        out += bytes([TAG_LIST]) + s("Pos") + enc_list_int(pos)
        out += bytes([TAG_INT]) + s("State") + i32(state)
        out += bytes([TAG_END])
    out += bytes([TAG_END])
    return bytes(out)


def main():
    sdir = sys.argv[1]
    report = []
    for sn in sorted(glob.glob(os.path.join(sdir, "*.snbt"))):
        base = os.path.basename(sn)[:-5]
        text = open(sn, encoding="utf-8").read()
        size, pal, blocks = parse_snbt(text)
        # 修正坏方块
        pal = [BAD_BLOCK_MAP.get(n, n) for n in pal]
        # 校验索引
        for _, state in blocks:
            if state < 0 or state >= len(pal):
                report.append(f"[越界] {base}: State {state} 超出 palette {len(pal)}")
                continue
        nbt = encode(size, pal, blocks)
        nbt_path = os.path.join(sdir, base + ".nbt")
        with open(nbt_path, "wb") as f:
            f.write(nbt)
        report.append(f"[OK] {base}: palette={len(pal)} blocks={len(blocks)} size={size} bytes={len(nbt)}")
    print("\n".join(report))


if __name__ == "__main__":
    main()
