#!/usr/bin/env python3
"""把本地 SkyFrontier 实例打成 Modrinth 格式 .mrpack。

思路：
  1. 对 mods/*.jar 算 sha1，批量问 Modrinth /v2/version_files；
  2. 命中且版本标了 neoforge + 1.21.1 的，写进 modrinth.index.json 用 CDN 直链；
  3. 没命中的（自建 sfbridge、本地魔改、jar-in-jar 等）塞进 overrides/mods；
  4. config / defaultconfigs / kubejs / datapacks / resourcepacks / shaderpacks / 画质档一并进 overrides。

用法: python3 tools/build_mrpack.py [--instance DIR] [--out FILE]
"""

import argparse
import hashlib
import json
import os
import shutil
import sys
import urllib.request
import zipfile

MODRINTH_API = "https://api.modrinth.com/v2"
UA = "SkyFrontier-PackBuilder/1.0 (local pack export)"

# overrides 里要一并带走的目录（相对实例根）
OVERRIDE_DIRS = [
    "config",
    "defaultconfigs",
    "kubejs",
    "shaderpacks",
    "profile-30fps",
    "profile-high",
]
# 只带自制的那几个，避免把备份/停用目录打进去
OVERRIDE_PATHS = [
    "datapacks/shy-frontier-data",
    "resourcepacks/shy-frontier-assets",
]
OVERRIDE_FILES = ["安装_看我就行.md", "画质档说明.md", "switch-profile.sh"]


def sha1_of(path, chunk=1 << 20):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        while True:
            b = f.read(chunk)
            if not b:
                break
            h.update(b)
    return h.hexdigest()


def post_json(url, payload):
    req = urllib.request.Request(
        url,
        data=json.dumps(payload).encode(),
        headers={"Content-Type": "application/json", "User-Agent": UA},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode())


def collect_files(root, rel):
    """递归列出一个目录下所有文件，返回 [(abs, relpath)]。"""
    out = []
    base = os.path.join(root, rel)
    if os.path.isfile(base):
        return [(base, rel)]
    for dirpath, _, filenames in os.walk(base):
        for name in filenames:
            abs_p = os.path.join(dirpath, name)
            out.append((abs_p, os.path.relpath(abs_p, root)))
    return out


def main():
    ap = argparse.ArgumentParser()
    default_instance = os.path.expanduser(
        "~/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0"
    )
    ap.add_argument("--instance", default=default_instance)
    ap.add_argument("--out", default="SkyFrontier-1.3.0.mrpack")
    ap.add_argument("--name", default="SkyFrontier")
    ap.add_argument("--version-id", default="1.3.0")
    args = ap.parse_args()

    inst = args.instance
    mods_dir = os.path.join(inst, "mods")
    jars = sorted(f for f in os.listdir(mods_dir) if f.lower().endswith(".jar"))
    print(f"[扫描] {len(jars)} 个 jar")

    hashes = {}
    for jar in jars:
        p = os.path.join(mods_dir, jar)
        hashes[jar] = sha1_of(p)

    # Modrinth 单次上限 100 个 hash，这里 89 个够用，多了自动分批
    matched = {}
    keys = list(hashes.keys())
    for i in range(0, len(keys), 80):
        batch = keys[i:i + 80]
        payload = {"hashes": [hashes[k] for k in batch], "algorithm": "sha1"}
        try:
            resp = post_json(f"{MODRINTH_API}/version_files", payload)
        except Exception as e:  # 网络/限流都退回原文
            print(f"[警告] Modrinth 查询失败，本批全走 overrides: {e}")
            continue
        for jar in batch:
            ver = resp.get(hashes[jar])
            if not ver:
                continue
            game_versions = ver.get("game_versions") or []
            loaders = [l.lower() for l in (ver.get("loaders") or [])]
            if "1.21.1" not in game_versions:
                continue
            if not any(l in ("neoforge", "forge") for l in loaders):
                continue
            for f in ver.get("files", []):
                if f.get("hashes", {}).get("sha1") == hashes[jar]:
                    matched[jar] = {
                        "path": f"mods/{jar}",
                        "hashes": {"sha1": hashes[jar], "sha512": f["hashes"].get("sha512", "")},
                        "downloads": [f["url"]],
                        "fileSize": f.get("size", os.path.getsize(os.path.join(mods_dir, jar))),
                        "env": {"client": "required", "server": "required"},
                    }
                    break

    files = []
    for jar in jars:
        if jar in matched:
            entry = matched[jar]
            if not entry["hashes"]["sha512"]:
                entry["hashes"].pop("sha512")
            files.append(entry)

    overrides_mods = [j for j in jars if j not in matched]
    print(f"[匹配] Modrinth 直链 {len(matched)} 个 / 本地打包 {len(overrides_mods)} 个")

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": args.version_id,
        "name": args.name,
        "files": files,
        "dependencies": {"minecraft": "1.21.1", "neoforge": "21.1.251"},
    }

    out_path = os.path.abspath(args.out)
    tmp = out_path + ".tmp"
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        z.writestr("modrinth.index.json", json.dumps(index, ensure_ascii=False, indent=2))

        written = 0
        for jar in overrides_mods:
            src = os.path.join(mods_dir, jar)
            z.write(src, f"overrides/mods/{jar}")
            written += 1

        for rel in OVERRIDE_DIRS + OVERRIDE_PATHS + OVERRIDE_FILES:
            src = os.path.join(inst, rel)
            if not os.path.exists(src):
                print(f"[跳过] 不存在: {rel}")
                continue
            for abs_p, rel_p in collect_files(inst, rel):
                z.write(abs_p, f"overrides/{rel_p}")
                written += 1
        print(f"[打包] overrides 写入 {written} 个文件")

    os.replace(tmp, out_path)
    size = os.path.getsize(out_path) / 1024 / 1024
    print(f"[完成] {out_path} ({size:.1f} MB)")

    manifest = {
        "modrinth_linked": sorted(matched.keys()),
        "bundled_in_overrides": overrides_mods,
    }
    with open(out_path + ".manifest.json", "w") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
    print(f"[清单] {out_path}.manifest.json")


if __name__ == "__main__":
    sys.exit(main())
