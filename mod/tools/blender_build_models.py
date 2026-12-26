#!/usr/bin/env python3
"""Blender 无头建模脚本：按 entity_models.py 骨架在场景内搭出 bandit/child 方块低模，
保存 .blend 工程稿供后续在 Blender 里查看/微调。

坐标映射：geo (x, y 向上, z 前后) -> Blender (x, z 向上, y 前后)。
运行：
  /Applications/Blender.app/Contents/MacOS/Blender --background --python blender_build_models.py
"""
import bpy
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
from entity_models import MODELS  # noqa: E402

OUT = "/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/sf-mod/assets-source/blender/sfbridge_entities.blend"
PX = 1.0 / 16.0  # 16px = 1 格，Blender 内以米为单位


def clear_scene() -> None:
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    for coll in list(bpy.data.collections):
        if coll.name != "Collection":
            bpy.data.collections.remove(coll)


def geo_to_blender(x: float, y: float, z: float) -> tuple[float, float, float]:
    # geo: Y 向上；Blender: Z 向上
    return (x * PX, z * PX, y * PX)


def build_model(model: dict, collection: bpy.types.Collection) -> None:
    for bone in model["bones"]:
        for cube in bone.get("cubes", []):
            ox, oy, oz = cube["origin"]
            w, h, d = cube["size"]
            # 方块中心 = origin + size/2
            cx, cy, cz = ox + w / 2, oy + h / 2, oz + d / 2
            loc = geo_to_blender(cx, cy, cz)
            bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc)
            obj = bpy.context.active_object
            obj.name = f"{model['id']}_{bone['name']}"
            obj.dimensions = (w * PX, d * PX, h * PX)
            bpy.ops.object.transform_apply(scale=True)
            collection.objects.link(obj)
            # 新建 cube 默认挂在场景根集合，移出避免重复
            for root in list(obj.users_collection):
                if root != collection:
                    root.objects.unlink(obj)


def main() -> None:
    clear_scene()
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    for key, model in MODELS.items():
        coll = bpy.data.collections.new(key)
        bpy.context.scene.collection.children.link(coll)
        build_model(model, coll)
    bpy.ops.wm.save_as_mainfile(filepath=OUT)
    print("BLENDER_SAVED", OUT, "objects", len(bpy.data.objects))


main()
