#!/usr/bin/env python3
"""sfbridge 自定义实体方块低模骨架定义（单一数据源）。

坐标约定：GeckoLib/MC geo 系，Y 向上，地面 y=0，单位为贴图像素（16px=1 格）。
被 geo 生成器（gen_geo.py）与 Blender 建模脚本（blender_build_models.py）共用，
保证 Blender 工程稿与游戏内 geo JSON 尺寸/位置一致。

骨骼：main(root) -> body -> head / arms；legs 挂 main。
"""
from __future__ import annotations

# 贴图尺寸（两张实体贴图统一 64x64）
TEX_W = 64
TEX_H = 64

# 每个模型：bones 列表
# bone: {name, parent?, pivot:[x,y,z], rotation?, cubes:[{origin,size,uv,mirror?}]}
BANDIT = {
    "id": "bandit",
    "label": "盗匪",
    "texture_width": TEX_W,
    "texture_height": TEX_H,
    "bones": [
        {"name": "main", "pivot": [0, 0, 0]},
        {
            "name": "body", "parent": "main", "pivot": [0, 10, 0],
            "cubes": [{"origin": [-4, 10, -2], "size": [8, 10, 4], "uv": [16, 16]}],
        },
        {
            "name": "head", "parent": "body", "pivot": [0, 20, 0],
            "cubes": [{"origin": [-4, 20, -4], "size": [8, 8, 8], "uv": [0, 0]}],
        },
        {
            "name": "right_arm", "parent": "body", "pivot": [-4, 19, 0],
            "cubes": [{"origin": [-8, 10, -2], "size": [4, 10, 4], "uv": [40, 16]}],
        },
        {
            "name": "left_arm", "parent": "body", "pivot": [4, 19, 0],
            "cubes": [{"origin": [4, 10, -2], "size": [4, 10, 4], "uv": [24, 16]}],
        },
        {
            "name": "right_leg", "parent": "main", "pivot": [-2, 10, 0],
            "cubes": [{"origin": [-4, 0, -2], "size": [4, 10, 4], "uv": [0, 16]}],
        },
        {
            "name": "left_leg", "parent": "main", "pivot": [2, 10, 0],
            "cubes": [{"origin": [0, 0, -2], "size": [4, 10, 4], "uv": [16, 48]}],
        },
    ],
}

CHILD = {
    "id": "child",
    "label": "孩子",
    "texture_width": TEX_W,
    "texture_height": TEX_H,
    "bones": [
        {"name": "main", "pivot": [0, 0, 0]},
        {
            "name": "body", "parent": "main", "pivot": [0, 8, 0],
            "cubes": [{"origin": [-3, 8, -2], "size": [6, 8, 4], "uv": [16, 16]}],
        },
        {
            "name": "head", "parent": "body", "pivot": [0, 16, 0],
            "cubes": [{"origin": [-3.5, 16, -3.5], "size": [7, 7, 7], "uv": [0, 0]}],
        },
        {
            "name": "right_arm", "parent": "body", "pivot": [-3, 15, 0],
            "cubes": [{"origin": [-6, 8, -1.5], "size": [3, 8, 3], "uv": [40, 16]}],
        },
        {
            "name": "left_arm", "parent": "body", "pivot": [3, 15, 0],
            "cubes": [{"origin": [3, 8, -1.5], "size": [3, 8, 3], "uv": [24, 16]}],
        },
        {
            "name": "right_leg", "parent": "main", "pivot": [-1.5, 8, 0],
            "cubes": [{"origin": [-3, 0, -2], "size": [3, 8, 3], "uv": [0, 16]}],
        },
        {
            "name": "left_leg", "parent": "main", "pivot": [1.5, 8, 0],
            "cubes": [{"origin": [0, 0, -2], "size": [3, 8, 3], "uv": [16, 48]}],
        },
    ],
}

# 遗迹守卫（古代魔像）：大块石质 Boss 低模，体型高于普通实体。
RUIN_GUARDIAN = {
    "id": "ruin_guardian",
    "label": "遗迹守卫",
    "texture_width": TEX_W,
    "texture_height": TEX_H,
    "bones": [
        {"name": "main", "pivot": [0, 0, 0]},
        {
            "name": "body", "parent": "main", "pivot": [0, 10, 0],
            "cubes": [{"origin": [-5, 10, -3], "size": [10, 12, 6], "uv": [16, 16]}],
        },
        {
            "name": "head", "parent": "body", "pivot": [0, 22, 0],
            "cubes": [{"origin": [-4, 22, -4], "size": [8, 8, 8], "uv": [0, 0]}],
        },
        {
            "name": "right_arm", "parent": "body", "pivot": [-5, 21, 0],
            "cubes": [{"origin": [-9, 11, -3], "size": [4, 11, 5], "uv": [40, 16]}],
        },
        {
            "name": "left_arm", "parent": "body", "pivot": [5, 21, 0],
            "cubes": [{"origin": [5, 11, -3], "size": [4, 11, 5], "uv": [24, 16]}],
        },
        {
            "name": "right_leg", "parent": "main", "pivot": [-2, 10, 0],
            "cubes": [{"origin": [-4, 0, -2], "size": [4, 10, 4], "uv": [0, 16]}],
        },
        {
            "name": "left_leg", "parent": "main", "pivot": [2, 10, 0],
            "cubes": [{"origin": [0, 0, -2], "size": [4, 10, 4], "uv": [16, 48]}],
        },
    ],
}

MODELS = {"bandit": BANDIT, "child": CHILD, "ruin_guardian": RUIN_GUARDIAN}
