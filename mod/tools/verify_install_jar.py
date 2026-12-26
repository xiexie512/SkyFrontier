#!/usr/bin/env python3
import sys, zipfile, os
J = sys.argv[1]
n = zipfile.ZipFile(J).namelist()
def pref(p): return [x for x in n if x.startswith(p) and x.endswith(".json")]
struct = len(pref("data/sf/worldgen/structure/"))
pool = len(pref("data/sf/worldgen/template_pool/"))
sset = len(pref("data/sf/worldgen/structure_set/"))
biome = len(pref("data/sf/worldgen/biome/"))
dim = len(pref("data/sf/dimension/"))
portal = len([x for x in n if x.startswith("assets/sfbridge/textures/block/frontier_portal")])
quest = len([x for x in n if x.startswith("data/sf/justquests/quests/") and x.endswith(".json")])
adv = len(pref("data/sf/advancement/"))
skin = len([x for x in n if x.startswith("assets/sfbridge/textures/block/envelope_skin_")])
skin_bs = len([x for x in n if x == "assets/sfbridge/blockstates/envelope_skin.json"])
goggles = len([x for x in n if x == "assets/sfbridge/textures/item/surveyor_goggles.png"])
frontier = len([x for x in n if x.startswith("data/sf/justquests/quests/frontier/") and x.endswith(".json")])
boss = len(pref("data/sfbridge/loot_tables/entities/"))
print(f"[校验] 结构:{struct} 池:{pool} 集合:{sset} 群系:{biome} 维度:{dim} 门贴图:{portal} "
      f"任务:{quest}（门后 {frontier}）成就:{adv} Boss掉落表:{boss} 蒙皮贴图:{skin} 蒙皮state:{skin_bs} 护目镜:{goggles}")
ok = (struct == 14 and pool == 11 and sset == 4 and biome == 12 and dim == 1 and portal == 10
      and quest == 1000 and frontier == 20 and adv == 9 and boss >= 10
      and skin == 16 and skin_bs == 1 and goggles == 1)
print("[校验] " + "通过" if ok else "[校验] 数量与预期不符，请检查")
sys.exit(0 if ok else 2)
