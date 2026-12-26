#!/usr/bin/env python3
"""按提示词 7.7.4 分类补齐可达成的原版 trigger 成就（不依赖未注入主世界的自定义群系）。"""
import os, json, sys

ADV = os.path.join(sys.argv[1], "sf", "advancement")

def inv(item, mn):
    return {
        "trigger": "minecraft:inventory_changed",
        "conditions": {"items": [{"items": item, "count": {"min": mn}}]},
    }

def kill(ent, mn):
    return {
        "trigger": "minecraft:player_killed_entity",
        "conditions": {"entity": {"type": ent}, "count": mn},
    }

def location_structures(tag):
    return {
        "trigger": "minecraft:location",
        "conditions": {"player": [{
            "condition": "minecraft:entity_properties",
            "entity": "this",
            "predicate": {"location": {"structures": tag}},
        }]},
    }

def adv(parent, criteria, title, desc, icon, frame="task"):
    return {
        "parent": parent,
        "criteria": criteria,
        "display": {
            "title": {"text": title},
            "description": {"text": desc},
            "icon": {"id": icon, "count": 1},
            "frame": frame,
            "show_toast": True,
            "announce_to_chat": True,
        },
        "requirements": [[k for k in criteria]],
        "sends_telemetry_event": False,
    }

NEW = {
    # 资源
    "resource_iron": adv("sf:root", {"iron": inv("minecraft:iron_ingot", 10)},
                         "铁料积累", "在背包中收集 10 个铁锭", "minecraft:iron_ingot"),
    "resource_gem": adv("sf:resource_iron", {"gem": inv("minecraft:diamond", 1)},
                        "钻石微光", "获得 1 颗钻石", "minecraft:diamond", "challenge"),
    # 建造
    "builder": adv("sf:root", {"bricks": inv("minecraft:stone_bricks", 16)},
                   "石匠起步", "收集 16 块石砖，为建造做准备", "minecraft:stone_bricks"),
    # 战斗
    "combat_skirmish": adv("sf:root", {"skeleton": kill("minecraft:skeleton", 5)},
                           "斥候猎手", "击杀 5 只骷髅", "minecraft:bow"),
    # 探索（原版村庄，主世界可到达）
    "explorer_village": adv("sf:root", {"village": location_structures("#minecraft:village")},
                            "远方聚落", "找到一座原版村庄", "minecraft:bell", "challenge"),
}

for name, obj in NEW.items():
    p = os.path.join(ADV, f"{name}.json")
    json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print("新增成就:", name)
