#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""SkyFrontier 动作资源生成器。

按现有 `geo/entity/*.geo.json` 的骨骼名，生成两类动画：

1. 实体动作：`animations/entity/<id>.animation.json`（Bedrock / GeckoLib 1.8.0 格式）
   - 移动：idle / walk / run / jump / fall / swim
   - 战斗：attack / block / dodge / hurt / death
   - 职业：mine / bow / cast / sit / wave
   - 技能：summon / pulse / skill_a / skill_b（十位守护者各自不同）

2. 玩家动作：`player_animations/<clip>.json`（playerAnimator / emotecraft 格式）
   - 同一套状态名，部件用 head / torso / leftArm / rightArm / leftLeg / rightLeg

只写骨架旋转与必要的位移，不写粒子、不写音效；不覆盖已有贴图。
用法：
    python3 tools/gen_animations.py            # 生成并写入资源包
    python3 tools/gen_animations.py --check    # 只统计，不写文件
"""
from __future__ import annotations

import argparse
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.dirname(HERE)
INSTANCE = os.path.expanduser(
    "~/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0")
ASSETS = os.path.join(INSTANCE, "resourcepacks/shy-frontier-assets/assets/sfbridge")

# 十个守护者 + 盗匪 + 孩子
BOSS_IDS = [
    "stone_mason", "grove_ranger", "tide_fisher", "grave_keeper", "courier",
    "artificer", "gardener", "bridge_warden", "star_scholar", "ruin_guardian",
]
ENTITY_IDS = ["bandit", "child"] + BOSS_IDS

# 各模型额外挂件骨骼，随动作轻微摆动
ACCENT = {
    "stone_mason": "apron",
    "grove_ranger": "hood",
    "tide_fisher": "hat",
    "grave_keeper": "cloak",
    "courier": "satchel",
    "artificer": "pack",
    "gardener": "basket",
    "bridge_warden": "shield",
    "star_scholar": "cape",
    "ruin_guardian": None,
    "bandit": None,
    "child": None,
}

TAU = math.tau


def sin(ph: float, phase: float = 0.0) -> float:
    return math.sin(TAU * ph + phase)


def r(x: float = 0.0, y: float = 0.0, z: float = 0.0):
    return [round(x, 2), round(y, 2), round(z, 2)]


def sampled(length: float, samples: int, fn):
    """按相位采样生成骨骼轨：fn(phase) -> {bone: {"rotation": [...], "position": [...]}}"""
    tracks: dict[str, dict[str, dict[str, list[float]]]] = {}
    for i in range(samples + 1):
        ph = i / samples
        t = f"{ph * length:.3f}"
        for bone, data in fn(ph).items():
            for ch, vec in data.items():
                tracks.setdefault(bone, {}).setdefault(ch, {})[t] = vec
    return tracks


def keyed(keys):
    """静态关键帧：keys = [(t, {bone: {"rotation":..., "position":...}}), ...]"""
    tracks: dict[str, dict[str, dict[str, list[float]]]] = {}
    for t, data in keys:
        ts = f"{t:.3f}"
        for bone, chans in data.items():
            for ch, vec in chans.items():
                tracks.setdefault(bone, {}).setdefault(ch, {})[ts] = vec
    return tracks


# ---------------------------------------------------------------- 基础动作


def clip_idle(accent: str | None, scale: float = 1.0):
    def f(ph):
        out = {
            "body": {"rotation": r(2.2 * sin(ph) * scale), "position": r(0, 0.35 * sin(ph) * scale, 0)},
            "head": {"rotation": r(-1.4 * sin(ph, 0.7) * scale, 3.2 * sin(ph * 0.5) * scale)},
            "right_arm": {"rotation": r(3.0 * sin(ph, 0.4) * scale, 0, 2.5)},
            "left_arm": {"rotation": r(3.0 * sin(ph, 0.4) * scale, 0, -2.5)},
        }
        if accent:
            out[accent] = {"rotation": r(0, 0, 2.6 * sin(ph, 1.1) * scale)}
        return out
    return sampled(2.0, 8, f)


def clip_walk(accent: str | None, leg: float = 30.0, arm: float = 24.0):
    def f(ph):
        s = sin(ph)
        out = {
            "right_leg": {"rotation": r(leg * s)},
            "left_leg": {"rotation": r(-leg * s)},
            "right_arm": {"rotation": r(-arm * s, 0, 3.0)},
            "left_arm": {"rotation": r(arm * s, 0, -3.0)},
            "body": {"rotation": r(3.0, 2.6 * s), "position": r(0, 0.55 * abs(sin(ph * 2)), 0)},
            "head": {"rotation": r(-2.0 * sin(ph * 2), -2.0 * sin(ph * 0.5))},
        }
        if accent:
            out[accent] = {"rotation": r(3.5 * sin(ph * 2, 0.8))}
        return out
    return sampled(1.0, 8, f)


def clip_run(accent: str | None):
    def f(ph):
        s = sin(ph)
        out = {
            "right_leg": {"rotation": r(44 * s)},
            "left_leg": {"rotation": r(-44 * s)},
            "right_arm": {"rotation": r(-40 * s, 0, 5.0)},
            "left_arm": {"rotation": r(40 * s, 0, -5.0)},
            "body": {"rotation": r(12.0, 3.4 * s), "position": r(0, 0.9 * abs(sin(ph * 2)), 0)},
            "head": {"rotation": r(-7.0 - 2.5 * sin(ph * 2), -3.0 * sin(ph * 0.5))},
        }
        if accent:
            out[accent] = {"rotation": r(-14.0 + 5.0 * sin(ph * 2, 0.8))}
        return out
    return sampled(0.6, 8, f)


def clip_jump(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(2)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)}, "head": {"rotation": r(0)}}),
        (0.18, {"body": {"rotation": r(9)}, "right_leg": {"rotation": r(-28)}, "left_leg": {"rotation": r(-22)},
                "right_arm": {"rotation": r(-62)}, "left_arm": {"rotation": r(-62)}, "head": {"rotation": r(-6)}}),
        (0.32, {"body": {"rotation": r(4)}, "right_leg": {"rotation": r(-14)}, "left_leg": {"rotation": r(-10)},
                "right_arm": {"rotation": r(-38)}, "left_arm": {"rotation": r(-38)}, "head": {"rotation": r(-2)}}),
        (0.40, {"body": {"rotation": r(0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                "right_arm": {"rotation": r(-12)}, "left_arm": {"rotation": r(-12)}, "head": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-22)}
        keys[3][1][accent] = {"rotation": r(0)}
    return keyed(keys)


def clip_fall(accent: str | None):
    def f(ph):
        out = {
            "body": {"rotation": r(-4.0, 2.0 * sin(ph))},
            "right_arm": {"rotation": r(-104.0, 0, 16.0 + 4.0 * sin(ph, 0.5))},
            "left_arm": {"rotation": r(-104.0, 0, -16.0 - 4.0 * sin(ph, 0.5))},
            "right_leg": {"rotation": r(14.0 * sin(ph))},
            "left_leg": {"rotation": r(-14.0 * sin(ph))},
            "head": {"rotation": r(-12.0, 3.0 * sin(ph))},
        }
        if accent:
            out[accent] = {"rotation": r(-26.0 + 6.0 * sin(ph))}
        return out
    return sampled(0.5, 4, f)


def clip_swim(accent: str | None):
    def f(ph):
        s = sin(ph)
        out = {
            "body": {"rotation": r(-56.0, 4.0 * s)},
            "head": {"rotation": r(30.0, 4.0 * sin(ph * 0.5))},
            "right_arm": {"rotation": r(-70.0 + 46.0 * s, 0, 12.0)},
            "left_arm": {"rotation": r(-70.0 - 46.0 * s, 0, -12.0)},
            "right_leg": {"rotation": r(16.0 * s)},
            "left_leg": {"rotation": r(-16.0 * s)},
        }
        if accent:
            out[accent] = {"rotation": r(-18.0 * s)}
        return out
    return sampled(1.0, 8, f)


def clip_attack(accent: str | None, heavy: float = 1.0):
    """普攻：前摇 4t → 命中 2t → 后摇 4t（总 0.5s）。"""
    keys = [
        (0.00, {"body": {"rotation": r(0, 0)}, "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)},
                "head": {"rotation": r(0)}}),
        (0.20, {"body": {"rotation": r(-4.0, 14.0 * heavy)}, "right_arm": {"rotation": r(-112.0 * heavy, 0, 8.0)},
                "left_arm": {"rotation": r(18.0)}, "head": {"rotation": r(-4.0, 8.0)}}),
        (0.28, {"body": {"rotation": r(6.0, -16.0 * heavy)}, "right_arm": {"rotation": r(58.0 * heavy, 0, -6.0)},
                "left_arm": {"rotation": r(-16.0)}, "head": {"rotation": r(5.0, -10.0)}}),
        (0.50, {"body": {"rotation": r(0, 0)}, "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)},
                "head": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-16.0)}
        keys[2][1][accent] = {"rotation": r(12.0)}
        keys[3][1][accent] = {"rotation": r(0)}
    return keyed(keys)


def clip_block(accent: str | None):
    def f(ph):
        out = {
            "body": {"rotation": r(4.0, 0, 0)},
            "right_arm": {"rotation": r(-72.0, 0, 28.0)},
            "left_arm": {"rotation": r(-66.0, 0, -26.0)},
            "head": {"rotation": r(6.0, 0)},
            "right_leg": {"rotation": r(6.0)},
            "left_leg": {"rotation": r(-6.0)},
        }
        if accent:
            out[accent] = {"rotation": r(-18.0 + 2.0 * sin(ph))}
        return out
    return sampled(0.6, 4, f)


def clip_dodge(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0, 0, 0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                "head": {"rotation": r(0)}}),
        (0.14, {"body": {"rotation": r(16.0, 0, 22.0)}, "right_leg": {"rotation": r(-34.0)},
                "left_leg": {"rotation": r(-20.0)}, "head": {"rotation": r(10.0, 0, 12.0)}}),
        (0.30, {"body": {"rotation": r(8.0, 0, 10.0)}, "right_leg": {"rotation": r(-14.0)},
                "left_leg": {"rotation": r(-8.0)}, "head": {"rotation": r(4.0, 0, 4.0)}}),
        (0.40, {"body": {"rotation": r(0, 0, 0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                "head": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(0, 0, 20.0)}
        keys[3][1][accent] = {"rotation": r(0)}
    return keyed(keys)


def clip_hurt(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_arm": {"rotation": r(0)},
                "left_arm": {"rotation": r(0)}}),
        (0.10, {"body": {"rotation": r(-14.0, 0, 0)}, "head": {"rotation": r(-18.0)},
                "right_arm": {"rotation": r(-26.0, 0, 14.0)}, "left_arm": {"rotation": r(-26.0, 0, -14.0)}}),
        (0.22, {"body": {"rotation": r(-6.0)}, "head": {"rotation": r(-8.0)},
                "right_arm": {"rotation": r(-12.0)}, "left_arm": {"rotation": r(-12.0)}}),
        (0.35, {"body": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_arm": {"rotation": r(0)},
                "left_arm": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(14.0)}
        keys[3][1][accent] = {"rotation": r(0)}
    return keyed(keys)


def clip_death(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0), "position": r(0, 0, 0)}, "head": {"rotation": r(0)},
                "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)}}),
        (0.30, {"body": {"rotation": r(22.0), "position": r(0, -3.0, 0)}, "head": {"rotation": r(16.0)},
                "right_leg": {"rotation": r(-66.0)}, "left_leg": {"rotation": r(-58.0)},
                "right_arm": {"rotation": r(-40.0, 0, 20.0)}, "left_arm": {"rotation": r(-34.0, 0, -18.0)}}),
        (0.62, {"body": {"rotation": r(74.0), "position": r(0, -9.0, 0)}, "head": {"rotation": r(26.0)},
                "right_leg": {"rotation": r(-84.0)}, "left_leg": {"rotation": r(-78.0)},
                "right_arm": {"rotation": r(-16.0, 0, 34.0)}, "left_arm": {"rotation": r(-12.0, 0, -30.0)}}),
        (1.00, {"body": {"rotation": r(78.0), "position": r(0, -9.5, 0)}, "head": {"rotation": r(28.0)},
                "right_leg": {"rotation": r(-86.0)}, "left_leg": {"rotation": r(-80.0)},
                "right_arm": {"rotation": r(-14.0, 0, 36.0)}, "left_arm": {"rotation": r(-10.0, 0, -32.0)}}),
    ]
    if accent:
        keys[2][1][accent] = {"rotation": r(46.0)}
        keys[3][1][accent] = {"rotation": r(48.0)}
    return keyed(keys)


def clip_mine(accent: str | None):
    def f(ph):
        # 0 → 抬起，0.4 → 落下，0.8 循环
        lift = math.cos(TAU * ph)
        out = {
            "body": {"rotation": r(9.0 + 3.0 * lift)},
            "right_arm": {"rotation": r(-78.0 - 40.0 * lift, 0, 8.0)},
            "left_arm": {"rotation": r(-28.0 - 12.0 * lift, 0, -6.0)},
            "head": {"rotation": r(12.0)},
        }
        if accent:
            out[accent] = {"rotation": r(8.0 * lift)}
        return out
    return sampled(0.8, 8, f)


def clip_bow(accent: str | None):
    def f(ph):
        out = {
            "body": {"rotation": r(3.0, -10.0)},
            "right_arm": {"rotation": r(-72.0, 0, 26.0 + 2.0 * sin(ph))},
            "left_arm": {"rotation": r(-88.0, 0, -4.0)},
            "head": {"rotation": r(-4.0, -6.0)},
        }
        if accent:
            out[accent] = {"rotation": r(-8.0)}
        return out
    return sampled(0.8, 6, f)


def clip_cast(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0)}, "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)},
                "head": {"rotation": r(0)}}),
        (0.35, {"body": {"rotation": r(-8.0)}, "right_arm": {"rotation": r(-116.0, 0, 18.0)},
                "left_arm": {"rotation": r(-116.0, 0, -18.0)}, "head": {"rotation": r(-14.0)}}),
        (0.60, {"body": {"rotation": r(-4.0)}, "right_arm": {"rotation": r(-100.0, 0, 14.0)},
                "left_arm": {"rotation": r(-100.0, 0, -14.0)}, "head": {"rotation": r(-10.0)}}),
        (0.80, {"body": {"rotation": r(0)}, "right_arm": {"rotation": r(-30.0)}, "left_arm": {"rotation": r(-30.0)},
                "head": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-24.0)}
        keys[3][1][accent] = {"rotation": r(0)}
    return keyed(keys)


def clip_sit(accent: str | None):
    def f(ph):
        out = {
            "body": {"rotation": r(6.0, 1.5 * sin(ph)), "position": r(0, -6.0, 0)},
            "right_leg": {"rotation": r(-84.0)},
            "left_leg": {"rotation": r(-84.0)},
            "right_arm": {"rotation": r(-16.0, 0, 6.0)},
            "left_arm": {"rotation": r(-16.0, 0, -6.0)},
            "head": {"rotation": r(5.0 + 1.6 * sin(ph), 5.0 * sin(ph * 0.5))},
        }
        if accent:
            out[accent] = {"rotation": r(6.0, 0, 3.0 * sin(ph))}
        return out
    return sampled(2.0, 8, f)


def clip_wave(accent: str | None):
    def f(ph):
        out = {
            "body": {"rotation": r(0, 4.0)},
            "right_arm": {"rotation": r(-148.0, 0, 22.0 * sin(ph * 3))},
            "left_arm": {"rotation": r(-6.0)},
            "head": {"rotation": r(-4.0, 6.0)},
        }
        if accent:
            out[accent] = {"rotation": r(0, 0, 4.0 * sin(ph * 3))}
        return out
    return sampled(1.0, 8, f)


def clip_summon(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0)}, "right_arm": {"rotation": r(0)}, "left_arm": {"rotation": r(0)},
                "head": {"rotation": r(0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)}}),
        (0.35, {"body": {"rotation": r(-12.0)}, "right_arm": {"rotation": r(-128.0, 0, 20.0)},
                "left_arm": {"rotation": r(-128.0, 0, -20.0)}, "head": {"rotation": r(-20.0)},
                "right_leg": {"rotation": r(-8.0)}, "left_leg": {"rotation": r(-8.0)}}),
        (0.55, {"body": {"rotation": r(6.0)}, "right_arm": {"rotation": r(-60.0, 0, 34.0)},
                "left_arm": {"rotation": r(-60.0, 0, -34.0)}, "head": {"rotation": r(8.0)},
                "right_leg": {"rotation": r(4.0)}, "left_leg": {"rotation": r(4.0)}}),
        (0.90, {"body": {"rotation": r(-6.0)}, "right_arm": {"rotation": r(-104.0, 0, 24.0)},
                "left_arm": {"rotation": r(-104.0, 0, -24.0)}, "head": {"rotation": r(-12.0)},
                "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-30.0)}
        keys[3][1][accent] = {"rotation": r(-18.0)}
    return keyed(keys)


def clip_pulse(accent: str | None):
    keys = [
        (0.00, {"body": {"rotation": r(0), "position": r(0, 0, 0)}, "right_arm": {"rotation": r(0)},
                "left_arm": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_leg": {"rotation": r(0)},
                "left_leg": {"rotation": r(0)}}),
        (0.30, {"body": {"rotation": r(-10.0), "position": r(0, 1.5, 0)},
                "right_arm": {"rotation": r(-146.0, 0, 10.0)}, "left_arm": {"rotation": r(-146.0, 0, -10.0)},
                "head": {"rotation": r(-22.0)}, "right_leg": {"rotation": r(-10.0)},
                "left_leg": {"rotation": r(-10.0)}}),
        (0.52, {"body": {"rotation": r(20.0), "position": r(0, -4.0, 0)},
                "right_arm": {"rotation": r(72.0, 0, 4.0)}, "left_arm": {"rotation": r(72.0, 0, -4.0)},
                "head": {"rotation": r(22.0)}, "right_leg": {"rotation": r(8.0)}, "left_leg": {"rotation": r(8.0)}}),
        (0.75, {"body": {"rotation": r(8.0), "position": r(0, -1.0, 0)}, "right_arm": {"rotation": r(24.0)},
                "left_arm": {"rotation": r(24.0)}, "head": {"rotation": r(8.0)}, "right_leg": {"rotation": r(2.0)},
                "left_leg": {"rotation": r(2.0)}}),
        (1.00, {"body": {"rotation": r(0), "position": r(0, 0, 0)}, "right_arm": {"rotation": r(0)},
                "left_arm": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_leg": {"rotation": r(0)},
                "left_leg": {"rotation": r(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-34.0)}
        keys[2][1][accent] = {"rotation": r(26.0)}
        keys[4][1][accent] = {"rotation": r(0)}
    return keyed(keys)


# ---------------------------------------------------------------- 专属技能

# (主要骨骼, 前摇角度, 命中角度, 轴) + 附带的躯干扭转（度，y 轴）
SKILL_TABLE = {
    "stone_mason":   {"a": ("right_arm", -142, 86, "x", 16), "b": ("body", -18, 26, "y", 0)},
    "grove_ranger":  {"a": ("left_arm", -96, -74, "x", -14), "b": ("body", -96, 14, "x", 0)},
    "tide_fisher":   {"a": ("right_arm", -34, 82, "x", 12), "b": ("left_arm", -110, 40, "x", -10)},
    "grave_keeper":  {"a": ("right_arm", -150, 54, "x", 10), "b": ("head", 34, 12, "x", 0)},
    "courier":       {"a": ("body", 36, -6, "x", 0), "b": ("right_arm", -128, 74, "x", -18)},
    "artificer":     {"a": ("right_arm", -92, -88, "x", 0), "b": ("left_arm", -92, -60, "x", 8)},
    "gardener":      {"a": ("right_arm", -120, 64, "x", 14), "b": ("left_arm", -132, -118, "x", -8)},
    "bridge_warden": {"a": ("shield", -40, 30, "x", 0), "b": ("body", 34, 4, "x", 0)},
    "star_scholar":  {"a": ("right_arm", -150, -120, "x", 12), "b": ("left_arm", -140, -128, "x", -12)},
    "ruin_guardian": {"a": ("body", -14, 30, "x", 0), "b": ("right_arm", 62, 84, "x", 0)},
}


def clip_skill(accent: str | None, spec, long: bool = True):
    bone, wind, hit, axis, twist = spec
    length = 1.2 if long else 0.9

    def rot(v):
        if axis == "x":
            return r(v)
        if axis == "y":
            return r(0, v)
        return r(0, 0, v)

    keys = [
        (0.00, {"body": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_arm": {"rotation": r(0)},
                "left_arm": {"rotation": r(0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                bone: {"rotation": rot(0)}}),
        (0.32, {"body": {"rotation": r(-6.0, twist)}, "head": {"rotation": r(-14.0, twist * 0.4)},
                "right_arm": {"rotation": r(-26.0, 0, 12.0)}, "left_arm": {"rotation": r(-26.0, 0, -12.0)},
                "right_leg": {"rotation": r(-8.0)}, "left_leg": {"rotation": r(-8.0)},
                bone: {"rotation": rot(wind)}}),
        (0.52, {"body": {"rotation": r(14.0, -twist * 0.8)}, "head": {"rotation": r(12.0, -twist * 0.3)},
                "right_arm": {"rotation": r(30.0, 0, 4.0)}, "left_arm": {"rotation": r(24.0, 0, -4.0)},
                "right_leg": {"rotation": r(6.0)}, "left_leg": {"rotation": r(6.0)},
                bone: {"rotation": rot(hit)}}),
        (0.78, {"body": {"rotation": r(4.0)}, "head": {"rotation": r(4.0)}, "right_arm": {"rotation": r(8.0)},
                "left_arm": {"rotation": r(6.0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                bone: {"rotation": rot(hit * 0.35)}}),
        (length, {"body": {"rotation": r(0)}, "head": {"rotation": r(0)}, "right_arm": {"rotation": r(0)},
                  "left_arm": {"rotation": r(0)}, "right_leg": {"rotation": r(0)}, "left_leg": {"rotation": r(0)},
                  bone: {"rotation": rot(0)}}),
    ]
    if accent:
        keys[1][1][accent] = {"rotation": r(-26.0)}
        keys[2][1][accent] = {"rotation": r(20.0)}
        keys[4][1][accent] = {"rotation": r(0)}
    return keyed(keys)


# ---------------------------------------------------------------- 画质变体

VARIANT_SUFFIX = {"lo": "_lo", "hi": "_hi"}


def retune(data: dict, variant: str, accent: str | None, seed: float) -> dict:
    """按画质档给同一套动作做轻量/精细两版。

    - lo：砍掉挂件骨骼、整体幅度压到 72%、关键帧降采样一半；
    - hi：额外给衣摆 / 披风 / 兜帽叠加布料二次摆动，头部左右张望加大。
      没有挂件骨骼的角色（守卫、盗匪、孩子）只用加强的头部与手臂补偿。
    """
    for clip in data["animations"].values():
        length = float(clip["animation_length"])
        tracks = clip["bones"]
        if variant == "lo":
            if accent:
                tracks.pop(accent, None)
            for chans in tracks.values():
                for ch, keys in chans.items():
                    for t in keys:
                        keys[t] = [round(v * 0.72, 2) for v in keys[t]]
                for ch, keys in list(chans.items()):
                    items = sorted(keys.items(), key=lambda kv: float(kv[0]))
                    chans[ch] = {k: v for i, (k, v) in enumerate(items)
                                 if i % 2 == 0 or i == len(items) - 1}
        elif variant == "hi":
            if accent:
                rot = tracks.setdefault(accent, {}).setdefault("rotation", {})
                for i in range(7):
                    t = length * i / 6.0
                    sway = 7.5 * math.sin(TAU * 2.0 * i / 6.0 + seed)
                    rot[f"{t:.3f}"] = [0.0, round(sway * 0.35, 2), round(sway, 2)]
            head = tracks.get("head", {}).get("rotation")
            if head:
                for t in head:
                    head[t] = [head[t][0], round(head[t][1] * 1.35, 2), head[t][2]]
            for arm in ("right_arm", "left_arm"):
                rot = tracks.get(arm, {}).get("rotation")
                if rot:
                    for t in rot:
                        rot[t] = [round(rot[t][0] * 1.08, 2), rot[t][1], rot[t][2]]
    return data


# ---------------------------------------------------------------- 组装


def geo_bones(path: str) -> set[str]:
    data = json.load(open(path, encoding="utf-8"))
    names: set[str] = set()

    def walk(bones):
        for b in bones:
            names.add(b.get("name"))
            if "bones" in b:
                walk(b["bones"])

    for g in data.get("minecraft:geometry", []):
        walk(g.get("bones", []))
    return names


def build_entity_anim(entity_id: str, bones: set[str], variant: str = "") -> dict:
    accent = ACCENT.get(entity_id)
    if accent and accent not in bones:
        accent = None
    heavy = 1.25 if entity_id in ("ruin_guardian", "stone_mason", "bridge_warden") else 1.0
    small = 0.85 if entity_id in ("child", "courier", "grove_ranger") else 1.0

    clips = {
        "idle": {"loop": True, "length": 2.0, "tracks": clip_idle(accent, small)},
        "walk": {"loop": True, "length": 1.0, "tracks": clip_walk(accent, 26.0 * small, 22.0 * small)},
        "run": {"loop": True, "length": 0.6, "tracks": clip_run(accent)},
        "jump": {"loop": False, "length": 0.4, "tracks": clip_jump(accent)},
        "fall": {"loop": True, "length": 0.5, "tracks": clip_fall(accent)},
        "swim": {"loop": True, "length": 1.0, "tracks": clip_swim(accent)},
        "attack": {"loop": False, "length": 0.5, "tracks": clip_attack(accent, heavy)},
        "block": {"loop": True, "length": 0.6, "tracks": clip_block(accent)},
        "dodge": {"loop": False, "length": 0.4, "tracks": clip_dodge(accent)},
        "hurt": {"loop": False, "length": 0.35, "tracks": clip_hurt(accent)},
        "death": {"loop": False, "length": 1.0, "tracks": clip_death(accent)},
        "mine": {"loop": True, "length": 0.8, "tracks": clip_mine(accent)},
        "bow": {"loop": True, "length": 0.8, "tracks": clip_bow(accent)},
        "cast": {"loop": False, "length": 0.8, "tracks": clip_cast(accent)},
        "sit": {"loop": True, "length": 2.0, "tracks": clip_sit(accent)},
        "wave": {"loop": False, "length": 1.0, "tracks": clip_wave(accent)},
        "summon": {"loop": False, "length": 0.9, "tracks": clip_summon(accent)},
        "pulse": {"loop": False, "length": 1.1, "tracks": clip_pulse(accent)},
    }
    spec = SKILL_TABLE.get(entity_id)
    if spec:
        clips["skill_a"] = {"loop": False, "length": 1.2, "tracks": clip_skill(accent, spec["a"])}
        clips["skill_b"] = {"loop": False, "length": 1.2, "tracks": clip_skill(accent, spec["b"])}

    animations = {}
    for name, spec_ in clips.items():
        tracks = {}
        for bone, chans in spec_["tracks"].items():
            if bone not in bones:
                continue
            tracks[bone] = chans
        animations[name] = {
            "loop": "hold_on_last_frame" if name == "death" else spec_["loop"],
            "animation_length": round(spec_["length"], 3),
            "bones": tracks,
        }
    data = {"format_version": "1.8.0", "animations": animations}
    if variant:
        data = retune(data, variant, accent, (sum(ord(c) for c in entity_id) % 17) / 17.0 * TAU)
    return data


# ---------------------------------------------------------------- 玩家动作

# 玩家部件名（playerAnimator）：head / torso / leftArm / rightArm / leftLeg / rightLeg
PLAYER_CLIPS = {
    "idle": dict(loop=True, ticks=40, fn=lambda ph: {
        "torso": {"pitch": 2.0 * sin(ph), "yaw": 1.2 * sin(ph * 0.5)},
        "head": {"pitch": -1.6 * sin(ph, 0.7), "yaw": 2.4 * sin(ph * 0.5)},
        "rightArm": {"pitch": 3.4 * sin(ph, 0.4), "roll": -2.0},
        "leftArm": {"pitch": 3.4 * sin(ph, 0.4), "roll": 2.0},
        "rightLeg": {"pitch": 0.0},
        "leftLeg": {"pitch": 0.0},
    }),
    "walk": dict(loop=True, ticks=20, fn=lambda ph: {
        "rightLeg": {"pitch": 30.0 * sin(ph)},
        "leftLeg": {"pitch": -30.0 * sin(ph)},
        "rightArm": {"pitch": -26.0 * sin(ph), "roll": -3.0},
        "leftArm": {"pitch": 26.0 * sin(ph), "roll": 3.0},
        "torso": {"pitch": 3.0, "yaw": 2.6 * sin(ph)},
        "head": {"pitch": -2.0 * sin(ph * 2), "yaw": -2.0 * sin(ph * 0.5)},
    }),
    "run": dict(loop=True, ticks=12, fn=lambda ph: {
        "rightLeg": {"pitch": 44.0 * sin(ph)},
        "leftLeg": {"pitch": -44.0 * sin(ph)},
        "rightArm": {"pitch": -42.0 * sin(ph), "roll": -6.0},
        "leftArm": {"pitch": 42.0 * sin(ph), "roll": 6.0},
        "torso": {"pitch": 12.0, "yaw": 3.4 * sin(ph)},
        "head": {"pitch": -8.0, "yaw": -3.0 * sin(ph * 0.5)},
    }),
    "jump": dict(loop=False, ticks=8, keys=[
        (0, {"torso": {"pitch": 4}, "rightLeg": {"pitch": -30}, "leftLeg": {"pitch": -24},
             "rightArm": {"pitch": -62}, "leftArm": {"pitch": -62}}),
        (4, {"torso": {"pitch": 8}, "rightLeg": {"pitch": -16}, "leftLeg": {"pitch": -12},
             "rightArm": {"pitch": -40}, "leftArm": {"pitch": -40}}),
        (8, {"torso": {"pitch": 0}, "rightLeg": {"pitch": 0}, "leftLeg": {"pitch": 0},
             "rightArm": {"pitch": -10}, "leftArm": {"pitch": -10}}),
    ]),
    "fall": dict(loop=True, ticks=10, fn=lambda ph: {
        "torso": {"pitch": -4.0, "yaw": 2.0 * sin(ph)},
        "rightArm": {"pitch": -104.0, "roll": 16.0 + 4.0 * sin(ph, 0.5)},
        "leftArm": {"pitch": -104.0, "roll": -16.0 - 4.0 * sin(ph, 0.5)},
        "rightLeg": {"pitch": 14.0 * sin(ph)},
        "leftLeg": {"pitch": -14.0 * sin(ph)},
        "head": {"pitch": -12.0},
    }),
    "swim": dict(loop=True, ticks=20, fn=lambda ph: {
        "torso": {"pitch": -56.0, "yaw": 4.0 * sin(ph)},
        "head": {"pitch": 30.0},
        "rightArm": {"pitch": -70.0 + 46.0 * sin(ph), "roll": 12.0},
        "leftArm": {"pitch": -70.0 - 46.0 * sin(ph), "roll": -12.0},
        "rightLeg": {"pitch": 16.0 * sin(ph)},
        "leftLeg": {"pitch": -16.0 * sin(ph)},
    }),
    "attack": dict(loop=False, ticks=10, keys=[
        (0, {"torso": {"yaw": 0}, "rightArm": {"pitch": 0, "roll": 0}, "leftArm": {"pitch": 0}}),
        (4, {"torso": {"yaw": 14}, "rightArm": {"pitch": -112, "roll": 8}, "leftArm": {"pitch": 18}}),
        (6, {"torso": {"yaw": -16}, "rightArm": {"pitch": 58, "roll": -6}, "leftArm": {"pitch": -16}}),
        (10, {"torso": {"yaw": 0}, "rightArm": {"pitch": 0, "roll": 0}, "leftArm": {"pitch": 0}}),
    ]),
    "block": dict(loop=True, ticks=12, fn=lambda ph: {
        "torso": {"pitch": 4.0},
        "rightArm": {"pitch": -72.0, "roll": 28.0},
        "leftArm": {"pitch": -66.0, "roll": -26.0},
        "head": {"pitch": 6.0},
    }),
    "dodge": dict(loop=False, ticks=8, keys=[
        (0, {"torso": {"pitch": 0, "roll": 0}, "rightLeg": {"pitch": 0}, "leftLeg": {"pitch": 0}}),
        (3, {"torso": {"pitch": 16, "roll": 22}, "rightLeg": {"pitch": -34}, "leftLeg": {"pitch": -20},
             "head": {"pitch": 10, "roll": 12}}),
        (6, {"torso": {"pitch": 8, "roll": 10}, "rightLeg": {"pitch": -14}, "leftLeg": {"pitch": -8},
             "head": {"pitch": 4, "roll": 4}}),
        (8, {"torso": {"pitch": 0, "roll": 0}, "rightLeg": {"pitch": 0}, "leftLeg": {"pitch": 0},
             "head": {"pitch": 0, "roll": 0}}),
    ]),
    "hurt": dict(loop=False, ticks=7, keys=[
        (0, {"torso": {"pitch": 0}, "head": {"pitch": 0}, "rightArm": {"pitch": 0}, "leftArm": {"pitch": 0}}),
        (2, {"torso": {"pitch": -14}, "head": {"pitch": -18}, "rightArm": {"pitch": -26, "roll": 14},
             "leftArm": {"pitch": -26, "roll": -14}}),
        (5, {"torso": {"pitch": -6}, "head": {"pitch": -8}, "rightArm": {"pitch": -12}, "leftArm": {"pitch": -12}}),
        (7, {"torso": {"pitch": 0}, "head": {"pitch": 0}, "rightArm": {"pitch": 0}, "leftArm": {"pitch": 0}}),
    ]),
    "death": dict(loop=False, ticks=20, keys=[
        (0, {"torso": {"pitch": 0}, "rightLeg": {"pitch": 0}, "leftLeg": {"pitch": 0}}),
        (7, {"torso": {"pitch": 24}, "rightLeg": {"pitch": -66}, "leftLeg": {"pitch": -58},
             "rightArm": {"pitch": -40, "roll": 20}, "leftArm": {"pitch": -34, "roll": -18}}),
        (14, {"torso": {"pitch": 74}, "rightLeg": {"pitch": -84}, "leftLeg": {"pitch": -78},
              "rightArm": {"pitch": -16, "roll": 34}, "leftArm": {"pitch": -12, "roll": -30}}),
        (20, {"torso": {"pitch": 78}, "rightLeg": {"pitch": -86}, "leftLeg": {"pitch": -80},
              "rightArm": {"pitch": -14, "roll": 36}, "leftArm": {"pitch": -10, "roll": -32}}),
    ]),
    "bow": dict(loop=True, ticks=16, fn=lambda ph: {
        "torso": {"pitch": 3.0, "yaw": -10.0},
        "rightArm": {"pitch": -72.0, "roll": 26.0 + 2.0 * sin(ph)},
        "leftArm": {"pitch": -88.0, "roll": -4.0},
        "head": {"pitch": -4.0, "yaw": -6.0},
    }),
    "sit": dict(loop=True, ticks=40, fn=lambda ph: {
        "torso": {"pitch": 6.0, "yaw": 1.5 * sin(ph)},
        "rightLeg": {"pitch": -84.0},
        "leftLeg": {"pitch": -84.0},
        "rightArm": {"pitch": -16.0, "roll": 6.0},
        "leftArm": {"pitch": -16.0, "roll": -6.0},
        "head": {"pitch": 5.0 + 1.6 * sin(ph), "yaw": 5.0 * sin(ph * 0.5)},
    }),
    "wave": dict(loop=False, ticks=20, fn=lambda ph: {
        "torso": {"yaw": 4.0},
        "rightArm": {"pitch": -148.0, "roll": 22.0 * sin(ph * 3)},
        "leftArm": {"pitch": -6.0},
        "head": {"pitch": -4.0, "yaw": 6.0},
    }),
    "mine": dict(loop=True, ticks=16, fn=lambda ph: {
        "torso": {"pitch": 9.0 + 3.0 * math.cos(TAU * ph)},
        "rightArm": {"pitch": -78.0 - 40.0 * math.cos(TAU * ph), "roll": 8.0},
        "leftArm": {"pitch": -28.0 - 12.0 * math.cos(TAU * ph), "roll": -6.0},
        "head": {"pitch": 12.0},
    }),
    "cast": dict(loop=False, ticks=16, keys=[
        (0, {"torso": {"pitch": 0}, "rightArm": {"pitch": 0}, "leftArm": {"pitch": 0}}),
        (6, {"torso": {"pitch": -8}, "rightArm": {"pitch": -116, "roll": 18}, "leftArm": {"pitch": -116, "roll": -18},
             "head": {"pitch": -14}}),
        (10, {"torso": {"pitch": -4}, "rightArm": {"pitch": -100, "roll": 14}, "leftArm": {"pitch": -100, "roll": -14},
              "head": {"pitch": -10}}),
        (16, {"torso": {"pitch": 0}, "rightArm": {"pitch": -30}, "leftArm": {"pitch": -30}, "head": {"pitch": 0}}),
    ]),
}


def build_player_anim(name: str, spec: dict) -> dict:
    ticks = spec["ticks"]
    loop = spec["loop"]
    moves: dict[int, dict] = {}
    if "fn" in spec:
        fn = spec["fn"]
        samples = 8
        for i in range(samples + 1):
            tick = round(ticks * i / samples)
            part = {}
            for bone, chans in fn(i / samples).items():
                part[bone] = {k: round(float(v), 2) for k, v in chans.items()}
            moves[tick] = part
    else:
        for tick, part in spec["keys"]:
            moves[tick] = {b: {k: round(float(v), 2) for k, v in c.items()} for b, c in part.items()}

    arr = []
    for tick in sorted(moves):
        entry = {"tick": tick, "easing": "linear"}
        entry.update(moves[tick])
        arr.append(entry)
    return {
        "emote": {
            "name": name,
            "author": "SkyFrontier",
            "description": "SkyFrontier player animation",
            "beginTick": 0,
            "endTick": ticks,
            "isLoop": loop,
            "returnTick": 0,
            "degrees": True,
            "moves": arr,
        }
    }


# ---------------------------------------------------------------- 主流程


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true", help="只统计不写文件")
    args = ap.parse_args()

    geo_dir = os.path.join(ASSETS, "geo/entity")
    anim_dir = os.path.join(ASSETS, "animations/entity")
    player_dir = os.path.join(ASSETS, "player_animations")

    missing = [e for e in ENTITY_IDS if not os.path.exists(os.path.join(geo_dir, f"{e}.geo.json"))]
    if missing:
        print(f"[错误] 缺少 geo 模型：{missing}")
        return 2

    total_entity = 0
    for entity_id in ENTITY_IDS:
        bones = geo_bones(os.path.join(geo_dir, f"{entity_id}.geo.json"))
        for variant in ("", "lo", "hi"):
            data = build_entity_anim(entity_id, bones, variant)
            if not variant:
                total_entity += len(data["animations"])
                print(f"  {entity_id:<14} 骨骼 {len(bones):>2}  动作 {len(data['animations'])}"
                      f"（另出 _lo / _hi 两档）")
            if not args.check:
                os.makedirs(anim_dir, exist_ok=True)
                suffix = VARIANT_SUFFIX.get(variant, "")
                path = os.path.join(anim_dir, f"{entity_id}{suffix}.animation.json")
                with open(path, "w", encoding="utf-8") as fh:
                    json.dump(data, fh, ensure_ascii=False, indent=1)

    if not args.check:
        os.makedirs(player_dir, exist_ok=True)
    for name, spec in PLAYER_CLIPS.items():
        data = build_player_anim(name, spec)
        if not args.check:
            with open(os.path.join(player_dir, f"{name}.json"), "w", encoding="utf-8") as fh:
                json.dump(data, fh, ensure_ascii=False, indent=1)

    print(f"实体动画片段合计 {total_entity} 个，玩家动作 {len(PLAYER_CLIPS)} 个")
    if not args.check:
        print(f"写入 {anim_dir}")
        print(f"写入 {player_dir}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
