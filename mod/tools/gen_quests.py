#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
SkyFrontier 任务库生成器（提示词 18.6「保存 1000 个任务 + 代码自动生成」）。

设计口径：
  - 总量固定 1000：main 60 / side 580 / daily 300 / hidden 40 / frontier 20；
  - frontier 是 18.7 的门后世界任务：第一段是有计数的实际目标（挖资源点 / 清守卫 / 打钥匙位 Boss），
    第二段固定 `justquests:visit_dimension`（sf:skyfrontier），所以只能在门后世界完成；
  - 既有手写任务（main.01-20、side 50 条、daily.01-20、hidden.01-08）原样保留，不覆盖；
  - 只补差额，编号连续、文件名唯一；
  - 生成完全确定性（同一份脚本跑两遍结果一致），便于复现与 diff；
  - 目标类型只用已确认可用的两类：justquests:kill_mob / justquests:collect_item；
  - 奖励统一四段：give_item + xp + title + scoreboard（金币 / 声望）；
  - 物品与实体只用白名单内的真实 ID，避免未解析引用把数据包拖垮。

用法：
  python3 tools/gen_quests.py            # 生成并校验
  python3 tools/gen_quests.py --check     # 只校验现有任务库
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

DATAPACK = Path(
    "/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/"
    "SkyFrontier-1.3.0/datapacks/shy-frontier-data/data/sf/justquests/quests"
)

TARGET = {"main": 60, "side": 580, "daily": 300, "hidden": 40, "frontier": 20}

ITEM_WHITELIST = {
    "minecraft:stone", "minecraft:cobblestone", "minecraft:coal", "minecraft:charcoal",
    "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:copper_ingot",
    "minecraft:raw_iron", "minecraft:raw_copper", "minecraft:raw_gold",
    "minecraft:diamond", "minecraft:emerald", "minecraft:lapis_lazuli", "minecraft:redstone",
    "minecraft:quartz", "minecraft:amethyst_shard", "minecraft:flint", "minecraft:clay_ball",
    "minecraft:sand", "minecraft:gravel", "minecraft:glass", "minecraft:torch",
    "minecraft:oak_log", "minecraft:oak_planks", "minecraft:stick", "minecraft:paper",
    "minecraft:book", "minecraft:bread", "minecraft:apple", "minecraft:carrot",
    "minecraft:potato", "minecraft:beetroot", "minecraft:wheat", "minecraft:wheat_seeds",
    "minecraft:pumpkin", "minecraft:melon_slice", "minecraft:sweet_berries",
    "minecraft:glow_berries", "minecraft:honeycomb", "minecraft:honey_bottle",
    "minecraft:string", "minecraft:feather", "minecraft:leather", "minecraft:bone",
    "minecraft:gunpowder", "minecraft:slime_ball", "minecraft:egg", "minecraft:cooked_cod",
    "minecraft:cod", "minecraft:salmon", "minecraft:arrow", "minecraft:shield",
    "minecraft:bucket", "minecraft:tuff", "minecraft:andesite", "minecraft:diorite",
    "minecraft:granite", "minecraft:deepslate", "minecraft:calcite", "minecraft:moss_block",
    "minecraft:dripstone_block", "minecraft:snowball", "minecraft:ice", "minecraft:sugar",
    "minecraft:cookie", "minecraft:mushroom_stew", "minecraft:beef", "minecraft:porkchop",
    "minecraft:chicken", "minecraft:mutton", "minecraft:rotten_flesh", "minecraft:spider_eye",
    "minecraft:glowstone_dust", "minecraft:blaze_powder", "minecraft:ender_pearl",
    "minecraft:phantom_membrane", "minecraft:ink_sac", "minecraft:name_tag",
    "minecraft:stone_bricks", "minecraft:saddle", "minecraft:flower_pot",
    "minecraft:diamond_pickaxe", "minecraft:iron_pickaxe", "minecraft:iron_sword",
    "minecraft:enchanted_book", "minecraft:enchanting_table", "minecraft:ender_eye",
    "minecraft:glass_bottle", "minecraft:golden_apple", "minecraft:netherite_scrap",
    "minecraft:poppy", "minecraft:potion", "minecraft:spyglass", "minecraft:white_wool",
    "minecraft:cooked_beef", "minecraft:water_bucket", "minecraft:oak_fence", "minecraft:rail",
    "minecraft:bat_spawn_egg", "minecraft:spider_spawn_egg", "minecraft:wolf_spawn_egg",
    "minecraft:zombie_spawn_egg",
    "sfbridge:sf_herb", "sfbridge:sf_hop",
}

BLOCK_WHITELIST = {"sfbridge:resource_node", "sfbridge:frontier_portal"}

ENTITY_WHITELIST = {
    "minecraft:zombie", "minecraft:skeleton", "minecraft:creeper", "minecraft:spider",
    "minecraft:cave_spider", "minecraft:enderman", "minecraft:drowned", "minecraft:husk",
    "minecraft:stray", "minecraft:pillager", "minecraft:vindicator", "minecraft:witch",
    "minecraft:slime", "minecraft:silverfish", "minecraft:phantom",
    "minecraft:zombie_villager", "minecraft:magma_cube", "minecraft:blaze",
    "minecraft:ghast", "minecraft:piglin", "minecraft:hoglin",
    "minecraft:bat", "minecraft:goat", "minecraft:iron_golem", "minecraft:wolf",
    "#minecraft:skeletons", "#minecraft:villagers", "sfbridge:child",
    "sfbridge:bandit", "sfbridge:ruin_guardian",
    "sfbridge:stone_mason", "sfbridge:grove_ranger", "sfbridge:tide_fisher",
    "sfbridge:grave_keeper", "sfbridge:courier", "sfbridge:artificer",
    "sfbridge:gardener", "sfbridge:bridge_warden", "sfbridge:star_scholar",
}

ALLOWED_OBJECTIVE_TYPES = {
    "justquests:kill_mob", "justquests:collect_item", "justquests:interact_entity",
    "justquests:trade_villager", "justquests:find_structure", "justquests:submit_item",
    "justquests:place_block", "justquests:mine_block", "justquests:visit_dimension",
}

REP_KEYS = {
    "town": "sf_rep_town", "village": "sf_rep_village", "guild": "sf_rep_guild",
    "ruin": "sf_rep_ruin", "wild": "sf_rep_wild",
}

ROMAN = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
         "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX",
         "XXI", "XXII", "XXIII", "XXIV", "XXV"]


def title(zh: str, en: str) -> dict:
    return {"zh_cn": zh, "en_us": en}


def quest(cat: str, zh: str, en: str, desc_zh: str, desc_en: str,
          objective: dict, reward_item: str, reward_count: int, xp: int,
          rep: str, gold: int, icon: str, sort: int, repeatable: bool = False,
          cooldown_hours: int | None = None, daily_signal: bool = False) -> dict:
    rewards = [
        {"type": "justquests:give_item", "item": reward_item, "count": reward_count},
        {"type": "justquests:xp", "amount": xp},
        {
            "type": "justquests:title",
            "title": title(zh, en),
            "subtitle": title("声望 +1", "Reputation +1"),
        },
        {"type": "justquests:command", "command": f"scoreboard players add {{player}} {REP_KEYS[rep]} 2"},
        {"type": "justquests:command", "command": f"scoreboard players add {{player}} sf_gold {gold}"},
    ]
    if daily_signal:
        # 每日任务（= 当日主线）完成时给任务日轮驱动器一个信号：
        # 记分板 sf_daily_ok +1，QuestDayDirector 每天跨界时比较合计值判断当日主线是否完成。
        rewards.append({"type": "justquests:command", "command": "scoreboard players add {player} sf_daily_ok 1"})
    data = {
        "title": title(zh, en),
        "description": title(desc_zh, desc_en),
        "category": cat,
        "objectives": [objective],
        "rewards": rewards,
        "requires": [],
        "icon": icon,
        "repeatable": repeatable,
        "reset_on_death": False,
        "team": False,
        "sort": sort,
    }
    if cooldown_hours is not None:
        data["cooldown_hours"] = cooldown_hours
    return data


def kill(entity: str, count: int) -> dict:
    return {"type": "justquests:kill_mob", "entity": entity, "count": count}


def collect(item: str, count: int) -> dict:
    return {"type": "justquests:collect_item", "item": item, "count": count}


# —— 主线 21–60：写定的章节节拍（标题/描述/目标都固定，不随机）——

MAIN_BEATS = [
    ("风从缺口进来", "Wind Through the Gap", "遗迹第一层的门缝在响。把堵在通道里的亡灵清干净。", kill("minecraft:skeleton", 6), "minecraft:coal", 6, 20, "ruin", 14),
    ("墙上的旧刻痕", "Old Marks on the Wall", "墙上有计数刻痕，比村子还老。带回能证明年份的碎石样本。", collect("minecraft:stone", 16), "minecraft:torch", 8, 18, "ruin", 12),
    ("第二把锁", "The Second Lock", "第二道门要的不是力，是耐心。把守卫的注意力引开。", kill("minecraft:zombie", 8), "minecraft:bread", 5, 22, "ruin", 16),
    ("空掉的祭台", "The Empty Altar", "祭台上没有神像，只有一圈磨平的脚印。收集台边的旧物。", collect("minecraft:bone", 12), "minecraft:iron_ingot", 2, 24, "ruin", 18),
    ("谁在下面走动", "Someone Walks Below", "地下三层的脚步声不属于你。清掉它们，别追太深。", kill("minecraft:cave_spider", 7), "minecraft:string", 6, 26, "ruin", 20),
    ("门后的第一句话", "First Words Behind the Door", "门后有人说过话，声音在石头里留了一点。取回共鸣的矿石。", collect("minecraft:amethyst_shard", 6), "minecraft:glowstone_dust", 4, 28, "ruin", 22),
    ("失约的信使", "The Messenger Who Never Came", "信使的包还在，人不在。把路上的劫道者清掉。", kill("sfbridge:bandit", 6), "minecraft:paper", 10, 26, "guild", 20),
    ("没人认领的名单", "The Unclaimed List", "名单上有你的名字，笔迹很旧。把它需要的材料补齐。", collect("minecraft:paper", 24), "minecraft:book", 3, 28, "guild", 22),
    ("第七个名字", "The Seventh Name", "名单第七个被划掉了，墨还没干。去问该问的人。", kill("minecraft:pillager", 5), "minecraft:arrow", 16, 30, "guild", 24),
    ("屋脊上的风铃", "Wind Chime on the Ridge", "风铃响的时候，村里没人抬头。带回它缺的那片材料。", collect("minecraft:iron_ingot", 8), "minecraft:bread", 6, 30, "village", 24),
    ("井底的回声", "Echo at the Well Bottom", "井底回声比井口慢半拍。清掉井下的东西。", kill("minecraft:drowned", 8), "minecraft:cod", 6, 32, "village", 26),
    ("不肯熄的灯", "The Lamp That Won't Go Out", "守夜人的灯一直亮着，人换了三班。补足灯油与灯芯。", collect("minecraft:coal", 32), "minecraft:torch", 16, 32, "village", 26),
    ("山道塌了", "The Mountain Road Collapsed", "塌方把商道截断。清理落石，别让路彻底废掉。", collect("minecraft:cobblestone", 48), "minecraft:iron_ingot", 3, 34, "town", 28),
    ("商队少了一个人", "One Missing from the Caravan", "商队清点人数时少了一个。沿路找线索。", kill("minecraft:husk", 9), "minecraft:leather", 6, 34, "town", 28),
    ("旧桥的第七根梁", "Seventh Beam of the Old Bridge", "第七根梁是后换的，木料不对。带回同样的木头。", collect("minecraft:oak_log", 24), "minecraft:oak_planks", 24, 36, "town", 30),
    ("驿站没有人接", "No One at the Station", "驿站该有人接应，门却从里面闩着。清掉里面的东西。", kill("minecraft:spider", 10), "minecraft:stick", 12, 36, "town", 30),
    ("布告板上的空白", "Blank on the Notice Board", "布告板上有一块被撕掉的空白，边角还新。收集碎纸。", collect("minecraft:paper", 32), "minecraft:book", 4, 38, "guild", 32),
    ("水渠的第一段", "First Stretch of the Channel", "水渠断在第一段，泥里全是碎石。把石料备齐。", collect("minecraft:gravel", 40), "minecraft:clay_ball", 12, 38, "town", 32),
    ("石匠的凿子", "The Mason's Chisel", "石匠的凿子崩了口，他不再接活。带回能重打的铁。", collect("minecraft:iron_ingot", 12), "minecraft:diamond", 1, 40, "town", 34),
    ("巡林者的界桩", "The Ranger's Boundary Post", "界桩被推倒，边界变得说不清。清掉越界的野兽。", kill("minecraft:phantom", 6), "minecraft:sweet_berries", 12, 40, "wild", 34),
    ("林子里少了一棵树", "One Tree Short in the Woods", "少的那棵不在账上，却在树桩里。补种并带回样本。", collect("minecraft:oak_planks", 32), "minecraft:oak_log", 8, 42, "wild", 36),
    ("渔女的网", "The Fisherwoman's Net", "网破得不像话，她只说水里有东西。补网的材料要够。", collect("minecraft:string", 24), "minecraft:cod", 8, 42, "wild", 36),
    ("守墓人的名册", "The Gravekeeper's Roll", "名册上有一页被换过，纸比别的新。取回旧纸。", collect("minecraft:paper", 40), "minecraft:torch", 20, 44, "ruin", 38),
    ("墓碑背面的字", "Writing on the Back of the Stone", "碑背面的字朝里埋着，得把它挖出来。备好石料。", collect("minecraft:stone", 40), "minecraft:iron_ingot", 4, 44, "ruin", 38),
    ("园丁的空花盆", "The Gardener's Empty Pot", "花盆里的土是新的，花是旧的。带回同种的种子。", collect("minecraft:wheat_seeds", 24), "minecraft:sweet_berries", 8, 46, "village", 40),
    ("桥卫的夜班", "Night Shift of the Bridge Guard", "桥卫换了夜班，桥下开始有动静。清掉桥下的东西。", kill("minecraft:slime", 10), "minecraft:slime_ball", 6, 46, "town", 40),
    ("星学者的纸带", "The Astrologer's Paper Strip", "纸带上记着一串不该出现的数字。把它抄完。", collect("minecraft:paper", 48), "minecraft:amethyst_shard", 4, 48, "guild", 42),
    ("界门的第一道刻", "First Cut on the Boundary Gate", "界门的第一道刻被人补过，深浅不一。找回原来的石。", collect("minecraft:deepslate", 32), "minecraft:flint", 8, 48, "ruin", 42),
    ("不说话的向导", "The Guide Who Says Nothing", "向导只指方向，不出声。按他的指向清路。", kill("minecraft:stray", 8), "minecraft:arrow", 24, 50, "wild", 44),
    ("第九个门孔", "The Ninth Keyhole", "十个门孔，九个有钥匙，第九个空着。把空的那圈量下来。", collect("minecraft:copper_ingot", 16), "minecraft:iron_ingot", 5, 50, "ruin", 44),
    ("没人敢念的名字", "The Name No One Dares Say", "名字写在门上，村里人不念。把门上的封料取回。", collect("minecraft:honeycomb", 12), "minecraft:honey_bottle", 4, 52, "ruin", 46),
    ("井绳磨断的地方", "Where the Rope Wore Through", "井绳断口整齐，不像磨的。换一根更结实的。", collect("minecraft:string", 32), "minecraft:leather", 8, 52, "village", 46),
    ("旧钟的重量", "Weight of the Old Bell", "旧钟比记载里重了三十斤。称重的铁件要齐。", collect("minecraft:iron_ingot", 16), "minecraft:gold_ingot", 3, 54, "town", 48),
    ("山那边的灯", "Lights Beyond the Mountain", "山那边有灯，地图上没有。清掉挡路的怪。", kill("minecraft:magma_cube", 8), "minecraft:blaze_powder", 4, 54, "wild", 48),
    ("旧账本最后一页", "Last Page of the Old Ledger", "最后一页记的不是钱，是名字。把缺页补齐。", collect("minecraft:paper", 56), "minecraft:book", 6, 56, "guild", 50),
    ("空屋里的椅子", "Chair in the Empty House", "屋里的椅子朝门摆着，像在等人。带回坐垫的料。", collect("minecraft:leather", 12), "minecraft:bread", 10, 56, "village", 50),
    ("第十道门的影子", "Shadow of the Tenth Gate", "第十道门的影子和别的门不一样长。守住那一段夜。", kill("minecraft:enderman", 6), "minecraft:ender_pearl", 2, 58, "ruin", 52),
    ("守护者不在原位", "The Guardian Is Not in Its Place", "守护者该在的位置空着，地上有新拖痕。清掉沿途阻挠。", kill("sfbridge:ruin_guardian", 1), "minecraft:diamond", 2, 60, "ruin", 54),
    ("门开之前", "Before the Door Opens", "门开之前，得把所有该交的东西交齐。备好最后一批材料。", collect("minecraft:amethyst_shard", 16), "minecraft:emerald", 4, 62, "ruin", 56),
    ("你没有被谁选中", "No One Chose You", "没有人说过预言，你只是把路走完了。把身上的灰拍掉。", collect("minecraft:stone", 64), "minecraft:bread", 12, 64, "ruin", 58),
    ("风从墙缝里进来", "Wind Through the Cracks", "屋里的风没停过，门外的十道门还亮着。收拾最后的东西。", collect("minecraft:torch", 24), "minecraft:gold_ingot", 4, 66, "ruin", 60),
]

SIDE_ARCHETYPES = [
    ("矿脉清理", "Ore Vein Sweep", lambda n: kill("minecraft:zombie", n), "minecraft:coal", "town"),
    ("浅层采石", "Shallow Quarrying", lambda n: collect("minecraft:cobblestone", n * 8), "minecraft:stone", "town"),
    ("林地巡守", "Woodland Patrol", lambda n: kill("minecraft:spider", n), "minecraft:string", "wild"),
    ("野蜂收蜜", "Wild Honey Harvest", lambda n: collect("minecraft:honeycomb", n * 2), "minecraft:honey_bottle", "wild"),
    ("溪边渔获", "Creek Catch", lambda n: collect("minecraft:cod", n * 2), "minecraft:cooked_cod", "wild"),
    ("菜畦看护", "Vegetable Plot Watch", lambda n: collect("minecraft:carrot", n * 3), "minecraft:bread", "village"),
    ("麦田收割", "Wheat Harvest", lambda n: collect("minecraft:wheat", n * 4), "minecraft:bread", "village"),
    ("地窖除鼠", "Cellar Pest Control", lambda n: kill("minecraft:silverfish", n), "minecraft:torch", "village"),
    ("夜路护送", "Night Road Escort", lambda n: kill("minecraft:husk", n), "minecraft:iron_ingot", "guild"),
    ("盗匪清剿", "Bandit Sweep", lambda n: kill("sfbridge:bandit", n), "minecraft:arrow", "guild"),
    ("废墟探路", "Ruin Pathfinding", lambda n: kill("minecraft:skeleton", n), "minecraft:bone", "ruin"),
    ("祭台整理", "Altar Tidy-Up", lambda n: collect("minecraft:bone", n * 2), "minecraft:torch", "ruin"),
    ("黏合试验", "Bonding Trial", lambda n: collect("minecraft:slime_ball", n), "minecraft:honey_bottle", "guild"),
    ("石料备料", "Stone Stocking", lambda n: collect("minecraft:tuff", n * 6), "minecraft:andesite", "town"),
    ("深岩取样", "Deepslate Sampling", lambda n: collect("minecraft:deepslate", n * 5), "minecraft:calcite", "ruin"),
    ("苔藓采集", "Moss Gathering", lambda n: collect("minecraft:moss_block", n * 3), "minecraft:glow_berries", "wild"),
    ("钟乳石回收", "Dripstone Salvage", lambda n: collect("minecraft:dripstone_block", n * 3), "minecraft:clay_ball", "wild"),
    ("磷粉收集", "Glowstone Dust Run", lambda n: collect("minecraft:glowstone_dust", n * 2), "minecraft:torch", "guild"),
    ("幽影驱散", "Phantom Dispersal", lambda n: kill("minecraft:phantom", n), "minecraft:phantom_membrane", "wild"),
    ("洞穴蛛患", "Cave Spider Trouble", lambda n: kill("minecraft:cave_spider", n), "minecraft:spider_eye", "wild"),
    ("雪线巡逻", "Snowline Patrol", lambda n: kill("minecraft:stray", n), "minecraft:snowball", "wild"),
    ("水下清淤", "Underwater Clearing", lambda n: kill("minecraft:drowned", n), "minecraft:cod", "wild"),
]


def _roman(i: int) -> str:
    return ROMAN[i % len(ROMAN)] + ("" if i < len(ROMAN) else str(i // len(ROMAN) + 1))


def gen_main(existing: int) -> dict:
    out = {}
    for i, beat in enumerate(MAIN_BEATS[: TARGET["main"] - existing], start=existing + 1):
        zh, en, desc, objective, item, count, xp, rep, gold = beat
        out[f"main.{i:02d}.json"] = quest(
            "main", zh, en, desc, desc, objective, item, count, xp, rep, gold,
            "minecraft:book", i)
    return out


def gen_side(existing: int) -> dict:
    out = {}
    idx = existing + 1
    per = TARGET["side"] - existing
    combo = 0
    while len(out) < per:
        for name_zh, name_en, obj_fn, item, rep in SIDE_ARCHETYPES:
            if len(out) >= per:
                break
            tier = combo // len(SIDE_ARCHETYPES)  # 第几轮
            n = 3 + (combo % 6) + tier
            zh = f"支线 {idx:03d}｜{name_zh} · {_roman(tier)}"
            en = f"Side {idx:03d} | {name_en} {_roman(tier)}"
            desc = f"重复出现的支线委托：{name_zh}。目标量 {n} 档，可自行安排顺序。"
            out[f"side.{idx:03d}.json"] = quest(
                "side", zh, en, desc, desc, obj_fn(n), item, 2 + tier // 2, 6 + tier,
                rep, 4 + tier, _icon_for(item), idx, repeatable=True,
                cooldown_hours=24 * (1 + (idx * 37) % 10))
            idx += 1
        combo += 1
    return out


def gen_daily(existing: int) -> dict:
    out = {}
    idx = existing + 1
    per = TARGET["daily"] - existing
    combo = 0
    while len(out) < per:
        for name_zh, name_en, obj_fn, item, rep in SIDE_ARCHETYPES:
            if len(out) >= per:
                break
            tier = combo // len(SIDE_ARCHETYPES)
            n = 2 + (combo % 5)
            zh = f"每日 {idx:03d}｜{name_zh} · {_roman(tier)}"
            en = f"Daily {idx:03d} | {name_en} {_roman(tier)}"
            desc = f"每日委托：{name_zh}。当日可接，不做也不影响主线。"
            out[f"daily.{idx:03d}.json"] = quest(
                "daily", zh, en, desc, desc, obj_fn(n), item, 2, 4 + tier,
                rep, 3 + tier, _icon_for(item), idx, repeatable=True, cooldown_hours=24,
                daily_signal=True)
            idx += 1
        combo += 1
    return out


HIDDEN_BEATS = [
    ("墙缝里的名字", "Name in the Crack", "有人在墙缝里刻了和你一样的名字，刻痕比砖还老。", kill("minecraft:skeleton", 4), "minecraft:bone", 6, 24, "ruin", 16),
    ("不属于这层的台阶", "Stairs That Don't Belong", "台阶的高度和这一层不符，像是从别处搬来的。", collect("minecraft:deepslate", 12), "minecraft:flint", 4, 22, "ruin", 14),
    ("对上的一句", "The Matching Line", "门后那句话，和结束语的后半段对得上。", collect("minecraft:paper", 16), "minecraft:book", 2, 26, "ruin", 18),
    ("少了的第八个人", "The Missing Eighth", "名单本该八个人，只找到七个。剩下的那个没有名字。", kill("sfbridge:bandit", 4), "minecraft:paper", 8, 26, "guild", 18),
    ("门的另一面", "The Other Side of the Door", "门背面有新的刮痕，从里面刮的。", collect("minecraft:iron_ingot", 6), "minecraft:iron_ingot", 3, 28, "ruin", 20),
    ("谁在数日子", "Someone Is Counting Days", "墙上刻痕每天都在增加，没人承认刻过。", collect("minecraft:stone", 24), "minecraft:torch", 8, 28, "ruin", 20),
    ("不肯合上的账", "The Ledger That Won't Close", "账本每天自己多出一页，字迹一致。", collect("minecraft:paper", 24), "minecraft:book", 3, 30, "guild", 22),
    ("第十一道门", "The Eleventh Gate", "十道门之外，还有一道只有影子。", kill("minecraft:enderman", 3), "minecraft:ender_pearl", 1, 32, "ruin", 24),
]


def gen_hidden(existing: int) -> dict:
    out = {}
    for i in range(TARGET["hidden"] - existing):
        beat = HIDDEN_BEATS[i % len(HIDDEN_BEATS)]
        zh, en, desc, objective, item, count, xp, rep, gold = beat
        n = existing + i + 1
        suffix = "" if i < len(HIDDEN_BEATS) else f" · {_roman(i // len(HIDDEN_BEATS))}"
        out[f"hidden.{n:03d}.json"] = quest(
            "hidden", zh + suffix, en + suffix, desc, desc, objective, item, count, xp,
            rep, gold, "minecraft:ender_pearl", n)
    return out


# —— 门后世界（18.7）：20 条只在 sf:skyfrontier 里能做的任务 ——

FRONTIER_FLAVOR = [
    ("门后的第一铲", "First Dig Past the Door", "门后世界的土是新的，资源点周围总有东西守着。"),
    ("数不清的守夜", "Uncounted Watch", "那些东西在你靠近时才醒。"),
    ("风把土吹开", "The Wind Uncovers", "挖开一处资源点，看看这里到底埋了什么。"),
    ("十道门的方向", "Ten Doors, One Direction", "每个群系的风向都不一样，资源点也是。"),
    ("没人管的矿", "Nobody's Claim", "这里没有主人，只有还没被打散的东西。"),
    ("夜里的搬迁", "The Night Shift", "清掉守卫，搬走材料，别回头。"),
    ("石头的味道", "The Taste of Stone", "这里的石头比主世界更沉。"),
    ("名字掉在门后", "A Name Dropped Behind the Door", "有些人进来了就没出去，名字留在墙上。"),
    ("远处那道亮", "That Light Farther Off", "资源点亮起来的时候，远处的雾会淡一点。"),
    ("不是给我的路", "Not a Road for Me", "路是给别人的，你只是刚好在走。"),
]


def visit_frontier() -> dict:
    return {"type": "justquests:visit_dimension", "dimension": "sf:skyfrontier"}


def mine_node(count: int) -> dict:
    return {"type": "justquests:mine_block", "block": "sfbridge:resource_node", "count": count}


def gen_frontier(existing: int) -> dict:
    out = {}
    idx = existing + 1
    plans = []
    for i in range(8):
        plans.append(("mine", mine_node(1 + i % 3), "minecraft:amethyst_shard", 2, 10 + i))
    for i in range(6):
        plans.append(("kill_guard", kill("minecraft:zombie", 4 + i % 3), "minecraft:iron_ingot", 3, 12 + i))
    for i, boss in enumerate(["sfbridge:stone_mason", "sfbridge:grove_ranger", "sfbridge:tide_fisher"]):
        plans.append(("kill_boss", kill(boss, 1), "minecraft:diamond", 1, 24 + i))
    for i in range(3):
        plans.append(("collect", collect("minecraft:amethyst_shard", 6 + i * 2), "minecraft:emerald", 2, 14 + i))

    for i, (kind, objective, item, count, xp) in enumerate(plans):
        zh_base, en_base, desc = FRONTIER_FLAVOR[i % len(FRONTIER_FLAVOR)]
        suffix = "" if i < len(FRONTIER_FLAVOR) else f" · {_roman(i // len(FRONTIER_FLAVOR))}"
        zh = f"门后 {idx:02d}｜{zh_base}{suffix}"
        en = f"Beyond {idx:02d} | {en_base}{suffix}"
        data = quest("frontier", zh, en, desc, desc, objective, item, count, xp, "wild", 6 + i,
                     "minecraft:amethyst_shard", idx, repeatable=True, cooldown_hours=72)
        data["objectives"] = [objective, visit_frontier()]
        out[f"frontier.{idx:02d}.json"] = data
        idx += 1
    return out


def _icon_for(item: str) -> str:
    return item if item in ITEM_WHITELIST else "minecraft:book"


def validate(folder: Path) -> list[str]:
    errors: list[str] = []
    counts = {k: 0 for k in TARGET}
    for path in sorted(folder.rglob("*.json")):
        cat = path.parent.name
        counts[cat] = counts.get(cat, 0) + 1
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except Exception as e:  # noqa: BLE001
            errors.append(f"{path.name}: JSON 解析失败 {e}")
            continue
        for key in ("title", "description", "category", "objectives", "rewards", "icon", "sort"):
            if key not in data:
                errors.append(f"{path.name}: 缺字段 {key}")
        if data.get("category") != cat:
            errors.append(f"{path.name}: category={data.get('category')} 与目录 {cat} 不符")
        icon = data.get("icon")
        if icon not in ITEM_WHITELIST:
            errors.append(f"{path.name}: icon 不在白名单 {icon}")
        for obj in data.get("objectives", []):
            t = obj.get("type")
            if t == "justquests:kill_mob":
                if obj.get("entity") not in ENTITY_WHITELIST:
                    errors.append(f"{path.name}: 未知实体 {obj.get('entity')}")
            elif t in ("justquests:collect_item", "justquests:submit_item"):
                if obj.get("item") not in ITEM_WHITELIST:
                    errors.append(f"{path.name}: 未知物品 {obj.get('item')}")
            elif t == "justquests:mine_block":
                block = obj.get("block")
                if block not in ITEM_WHITELIST and block not in BLOCK_WHITELIST:
                    errors.append(f"{path.name}: 未知方块 {block}")
            elif t == "justquests:place_block":
                block = obj.get("block")
                if block not in ITEM_WHITELIST:
                    errors.append(f"{path.name}: 未知方块 {block}")
            elif t == "justquests:find_structure":
                if not obj.get("structure"):
                    errors.append(f"{path.name}: find_structure 缺 structure")
            elif t not in ALLOWED_OBJECTIVE_TYPES:
                errors.append(f"{path.name}: 未支持的目标类型 {t}")
            if t != "justquests:visit_dimension" and int(obj.get("count", 0)) <= 0:
                errors.append(f"{path.name}: count 非正")
        for rw in data.get("rewards", []):
            t = rw.get("type")
            if t == "justquests:give_item" and rw.get("item") not in ITEM_WHITELIST:
                errors.append(f"{path.name}: 奖励物品未知 {rw.get('item')}")
        if data.get("repeatable") and "cooldown_hours" not in data:
            errors.append(f"{path.name}: repeatable 但缺 cooldown_hours")
        if cat == "daily":
            cmds = [r.get("command", "") for r in data.get("rewards", []) if isinstance(r, dict)]
            if not any("sf_daily_ok" in c for c in cmds):
                errors.append(f"{path.name}: 每日任务缺 sf_daily_ok 记分奖励（任务日轮判定会失效）")
        if cat == "side" and data.get("repeatable"):
            ch = data.get("cooldown_hours", 0)
            if not (24 <= ch <= 240) or ch % 24:
                errors.append(f"{path.name}: 支线冷却应为 24 的整数倍且在 1-10 天（24-240h），当前 {ch}")
    for cat, target in TARGET.items():
        if counts.get(cat, 0) != target:
            errors.append(f"分类 {cat} 数量 {counts.get(cat, 0)} ≠ {target}")
    print("[任务库] 现有分布：" + " ".join(f"{k}={counts.get(k, 0)}" for k in TARGET)
          + f" 合计={sum(counts.values())}")
    return errors


def main(argv: list[str]) -> int:
    if "--check" in argv:
        errors = validate(DATAPACK)
        for e in errors:
            print("[错误]", e)
        print("[任务库] " + ("校验通过" if not errors else f"校验失败 {len(errors)} 项"))
        return 0 if not errors else 2

    existing = {k: len(list((DATAPACK / k).glob("*.json"))) for k in TARGET}
    DATAPACK.mkdir(parents=True, exist_ok=True)
    created = 0
    for cat, files in (
        ("main", gen_main(existing["main"])),
        ("side", gen_side(existing["side"])),
        ("daily", gen_daily(existing["daily"])),
        ("hidden", gen_hidden(existing["hidden"])),
        ("frontier", gen_frontier(existing["frontier"])),
    ):
        target_dir = DATAPACK / cat
        target_dir.mkdir(parents=True, exist_ok=True)
        for name, data in files.items():
            path = target_dir / name
            if path.exists():
                continue
            path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
            created += 1
    print(f"[任务库] 新建 {created} 条")
    errors = validate(DATAPACK)
    for e in errors:
        print("[错误]", e)
    print("[任务库] " + ("校验通过" if not errors else f"校验失败 {len(errors)} 项"))
    return 0 if not errors else 2


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
