# SkyFrontier-1.3.0 对照开发提示词 · 实现状态核验

> 核验对象：实例 `~/.local/red.ghs.axolotl/profiles/SkyFrontier-1.3.0`（实际路径见下）
> 对照文档：`Minecraft开放世界冒险整合包开发提示词.md` 第 5/6/7/9/14 章
> 核验时间：2026-12-19 · 判定基于离线文件静态盘点 + 启动日志；进世界运行时结论以"验证方法"一节命令为准。

实例根目录：
`/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0`

## 一、判定口径

| 标记 | 含义 |
| --- | --- |
| ✅ 已实现 | 内容真实进入游戏注册表 / 运行时可被消费（有日志或引擎路径佐证） |
| 🟡 数据草稿 | 文件已生成且字段齐全，但**没有运行时代码读取**，当前不生效 |
| 🔶 部分实现 | 框架/模组在位，内容或绑定未配齐 |
| ❌ 未接入/缺失 | 未挂进世界生成、未生成实体，或无对应文件 |

## 二、结论速览

- **真实进运行时**：16 个地形不规则方块已注册；地形方块放置拦截已生效；世界生成模组与 NPC 模组在位；JustQuests 框架加载；任务/配方/战利品文件已打包（是否进注册表取决于数据包挂载）。
- **主要缺口**：
  1. ❌ **11 个遗迹结构未接入世界生成**：缺 worldgen 注册表挂载，模板内 `entities:[]`、无箱子/任务标记/家具，本体为简陋石框。
  2. ❌ **73 名册 NPC 未在世界内生成实体**：存档无 NPC 实体文件、对话模板未绑定实体、无生成脚本。
  3. ❌ **数据包可能整体未挂载**：未装全局数据包加载器（Global Packs/Paxi），存档 `datapacks/` 为空；原版/NeoForge 不自动加载实例根 `datapacks/`。
  4. 🟡 聚落/道路/植被/气候/怪物/Boss/装备/经济/剧情/成就等多为 `config/` 下设计规格 JSON，无运行时消费方。

## 三、逐项对照

### 3.1 遗迹与结构模板（提示词第 5 章、14.1「结构模板 / 世界生成特征」）

| 提示词要求 | 实例现状 | 判定 | 证据路径 |
| --- | --- | --- | --- |
| 结构模板文件（名称/群系/材质/尺寸/破损/NPC容量/战利品/依赖） | 11 份模板规格 JSON，字段齐全；引用的 snbt/nbt 文件全部存在、与清单一一对应 | 🟡 草稿 | `config/worldgen/templates/*.json`、`config/worldgen/templates/_index.json` |
| 结构模板（nbt/snbt）打包 | 11 nbt + 11 snbt 齐全 | ✅ 文件层 | `datapacks/shy-frontier-data/data/sf/structures/` |
| 接入世界生成（structure / structure_set / placed_feature / configured_feature） | 数据包 `worldgen/` 下**仅有 2 个 biome**，无任何结构/特征注册表文件；群系 `features.steps[0].features=[]` 为空；TerraBlender 未引用自定义群系 | ❌ 未接入 | `datapacks/.../data/sf/worldgen/` |
| 模板内含 NPC 出生点 / 箱子 / 任务标记 | 抽查 `ancient_ruin.snbt`：`entities:[]`，无 chest/container/marker/armor_stand | ❌ 缺失 | 同上 `structures/*.snbt` |
| 不规则建筑形态（非矩形墙/弧形/圆形塔/悬挑/破损楼层等） | 模板 palette 仅 4 种原版石/砾/苔石砖，为 11×7×9 简易方框墙体 | ❌ 未达到 | 同上 |
| 随机材质/破损/缺失/旋转/镜像/群系适配 | 规格 JSON 有描述字段，无生成器实现 | ❌ 未实现 | `config/worldgen/templates/*.json` |
| 玩家建筑工具（填充/弧形/圆形/屋顶/材质替换/模板保存/保护） | 无对应配置或工具模组；Create 自带蓝图，其余未覆盖 | ❌ 缺失 | — |

### 3.2 开放世界地理 / 聚落 / 道路 / 植被（提示词第 6 章）

| 提示词要求 | 实例现状 | 判定 | 证据路径 |
| --- | --- | --- | --- |
| 世界区域类型（城镇/港口/营地/遗迹/浮空岛等 27 类） | `settlements.json` 仅为类型枚举清单 | 🟡 草稿 | `config/worldgen/settlements.json` |
| 聚落配置（势力/人口/风格/防御/繁荣/NPC/商店/守卫…） | 字段枚举在 `settlement_rules.json`，无聚落实体生成 | 🟡 草稿 | `config/worldgen/settlement_rules.json` |
| 道路系统（土路/主路/小路/桥/隧道/车辙/路标） | `roads.json` 为规格描述 | 🟡 草稿 | `config/worldgen/roads.json` |
| 植被匹配（农田/果树/林木/芦苇/耐旱/灌木/藤蔓苔藓） | `vegetation_match.json` 为规格描述 | 🟡 草稿 | `config/worldgen/vegetation_match.json` |
| 原版级世界生成 | Terralith / Tectonic / BOP / Nullscape / Incendium / TerraBlender 在位 | ✅ 模组在位 | `mods/` |

### 3.3 NPC 文明（提示词第 7 章）

| 提示词要求 | 实例现状 | 判定 | 证据路径 |
| --- | --- | --- | --- |
| NPC 名册（姓名/性别/年龄/外貌/职业/势力/住所/…） | 73 名结构化名册，字段齐全 | 🟡 草稿 | `config/npc/npc_roster.json`（count 73，实际 73） |
| 职业 / 对话树 / 外貌 / 记忆 / 经济 / 日程 / 关系 | 11 个配置 JSON（professions/dialogue_trees/dialogue_lines/economy/schedules/factions 等） | 🟡 草稿 | `config/npc/*.json` |
| 世界内生成 NPC 实体 | 存档 `customnpcs/` 内无 NPC 实体定义，`world_data.json` 为空 `{}`；无生成脚本 | ❌ 未生成实体 | `saves/<世界>/customnpcs/` |
| 对话绑定到实体 | 仅 3 条 Villager 对话模板，未挂到任何 NPC | ❌ 未绑定 | `saves/<世界>/customnpcs/dialogs/Villager/1~3.json` |
| NPC 模组在位 | CustomNPCs、villageroverhaul 已注册（日志确认） | 🔶 模组在位 | `mods/`、`logs/latest.log` |
| 日常行为 / 导航 / 记忆关系 / 经济交易 / 同伴招募 / 城镇活动 | 无运行时实现，仅规格字段 | ❌ 未实现 | `config/npc/`、`config/worldgen/` |

### 3.4 任务 / 剧情 / 成就（提示词 7.7）

| 提示词要求 | 实例现状 | 判定 | 证据路径 |
| --- | --- | --- | --- |
| 任务文件（标题/描述/目标/奖励/前置/图标） | 111 个 JustQuests JSON：main 20 / side 50 / hidden 8 / daily 20 / advanced 13；含中英标题、objectives、rewards、requires | 🔶 数据包在位，待挂载 | `datapacks/.../data/sf/justquests*` |
| 主动接取、不强制 | `auto_accept:false`，未接取不计进度 | ✅ 已符合 | 同上各任务 JSON |
| 放弃规则 / 失败条件 / 时限 / 可重复 / 声望数值 / 关系奖励 / 解锁内容 | 任务 JSON 缺这些字段；声望仅以称号字幕文案体现 | 🔶 部分 | 同上 |
| 剧情章节 / 选择分支 / 后果 / 结局记录 | 草稿：5 章、5 结局、3 隐藏背景；数据包任务未含章节分支与选择后果字段 | 🟡 草稿 | `config/quests/story.json`、`endings.json` |
| 成就定义与解锁条件 | 草稿：分类/总数/奖励政策；数据包内未见成就定义文件 | 🟡 草稿 | `config/quests/achievements.json` |
| 精确目标类型（对话/护送/说服） | 原生近似类型 `kill_mob` / `find_structure` / `interact_entity`；`sfq` 精确类型模组**未编译构建**，advanced 13 条未启用 | 🔶 受限 | README「Java 模组构建」、`modsrc/sf-quest-objectives/` |
| 任务 ID 唯一 | 13 个 ID 在基础包与 advanced 包重名（advanced 依赖未构建的 sfq，当前理论不加载） | 🔶 待清理 | `justquests/quests/` 与 `justquests-advanced/quests/` |

### 3.5 地形不规则方块（提示词 9.1）

| 提示词要求 | 实例现状 | 判定 | 证据路径 |
| --- | --- | --- | --- |
| 注册一组仅世界生成的不规则方块 | 16 种 `sf:terrain_*` 由 KubeJS startup 注册，日志确认「已注册地形不规则方块 16 种」 | ✅ 已注册 | `kubejs/startup_scripts/terrain_irregular_blocks.js`、`logs/latest.log` |
| 生存不可放置（服务端校验） | `BlockEvents.placed` 拦截，创造放行、生存/冒险取消 | ✅ 已生效 | `kubejs/server_scripts/terrain_placement_rules.js` |
| 方块标签归类 | 5 个标签；但标签值为原版方块（石头/砾石/沙土/泥土），**未纳入 `sf:terrain_*` 自定义方块** | 🔶 绑定存疑 | `datapacks/.../tags/blocks/*.json` |
| 掉落表（泥土/砂土/碎石/岩石/矿石/无掉落） | 7 个 `terrain_*.json`；但路径非标准 `blocks/<方块id>.json` 自动绑定路径，未见挂到自定义方块 | 🔶 绑定存疑 | `datapacks/.../loot_tables/` |
| 按地貌/海拔/气候分布形状 | `irregular_blocks.json` 为规格草稿，无放置脚本分布 | 🟡 草稿 | `config/worldgen/irregular_blocks.json` |

### 3.6 数据包挂载（决定性前提）

| 检查项 | 现状 | 判定 |
| --- | --- | --- |
| 全局数据包加载器（Global Packs / Paxi） | `mods/` 内未安装 | ❌ 缺失 |
| 世界本地数据包 `saves/<世界>/datapacks/` | 两个存档该目录均为空 | ❌ 未放入 |
| 实例根 `datapacks/shy-frontier-data` | 原版/NeoForge 不自动加载该目录；无加载器介入 | ❌ 存在未挂载风险 |

> 结论：数据包内的任务、配方、战利品、群系、结构引用链，**在数据包被挂进世界之前不会进入注册表**。是否真的未挂载，以进世界 `/datapack list` 结果为准（见第四节）。

## 四、验证方法（可直接执行）

### 4.1 进世界后 · 运行时验证

1. **数据包是否加载**（最先查）
   - 聊天框输入：`/datapack list`
   - 看 `shy-frontier-data`（或对应包名）是否在「已启用」列表。不在 → 数据包未挂载，任务/配方/战利品/群系/结构都不生效。

2. **遗迹结构是否注册**
   - 依次定位：
     ```
     /locate structure sf:ancient_ruin
     /locate structure sf:guzhong_house
     /locate structure sf:guzhong_hall
     /locate structure sf:city_wall_tower
     /locate structure sf:stone_bridge
     ```
   - 提示「未知结构 / 找不到结构」→ 未注册（对应 3.1 的未接入判断）；给出坐标 → 已注册，前往确认是否有真实建筑。

3. **自定义群系是否生成**
   -  F3 查看当前群系；或 `/locate biome sf:sf_ancient_ruins`、`/locate biome sf:sf_amber_forest`。

4. **NPC 是否在世界内**
   - 世界内找村民外形实体并右键；创造物品栏搜 CustomNPCs 魔杖/NPC 界面，查看左侧已保存 NPC 列表。
   - 退出后核对 `saves/<世界>/customnpcs/` 是否出现 NPC 实体文件。

5. **任务 / 配方 / 战利品**
   - 按 J 打开任务书，看分类与条目是否出现（main/side/hidden/daily）。
   - `/quest reload` 后再查；JEI 物品管理器搜 `sf:` 物品与配方；破坏对应方块/开箱看掉落。

6. **日志体检**（实例 `logs/latest.log`）
   ```bash
   BASE="/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0"
   grep -niE "datapack|shy-frontier-data|sf:" "$BASE/logs/latest.log"
   grep -niE "structure|placed_feature|worldgen" "$BASE/logs/latest.log"
   grep -niE "customnpc|npc" "$BASE/logs/latest.log"
   grep -niE "error|exception|failed to load" "$BASE/logs/latest.log"
   ```

### 4.2 离线静态复核命令（不进世界）

```bash
BASE="/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0"
# 结构/特征注册表文件是否存在
find "$BASE/datapacks/shy-frontier-data/data/sf/worldgen" -type f
# 任务/配方/战利品数量
find "$BASE/datapacks/shy-frontier-data/data/sf/justquests" -name '*.json' | wc -l
find "$BASE/datapacks/shy-frontier-data/data/sf/recipes" -name '*.json' | wc -l
find "$BASE/datapacks/shy-frontier-data/data/sf/loot_tables" -name '*.json' | wc -l
# 存档内 NPC 实体与世界数据包
find "$BASE/saves/新的世界/customnpcs" -type f
ls "$BASE/saves/新的世界/datapacks/"
# 是否装有全局数据包加载器
ls "$BASE/mods/" | grep -iE "global|paxi|pack"
```

## 五、关键缺口与修复方向（按优先级）

1. **先解决数据包挂载**（最高优先，否则任务/配方/战利品/群系全部不生效）
   - 方案 A：安装全局数据包加载器 **Global Packs**（NeoForge 1.21.1），保留实例根 `datapacks/`；
   - 方案 B：把 `datapacks/shy-frontier-data` 复制进每个存档 `saves/<世界>/datapacks/`（仅对已有世界生效，新世界需重复）。

2. **遗迹接入世界生成**：在数据包补 `worldgen/structure` + `structure_set`（或 `configured_feature`/`placed_feature`），并把 11 个模板挂到群系/结构集；当前模板为石框，需补实体/箱子/标记与不规则形态。

3. **NPC 实体生成**：把 73 名册转成 CustomNPCs 可识别的实体数据，或写生成脚本在聚落点位放置并绑定对话；当前名册与对话均未落到实体。

4. **任务字段补齐**：补放弃规则、失败条件、时限、重复规则、结构化声望/关系/解锁字段；清理基础包与 advanced 包的 13 个重名 ID；按需编译 `sfq` 启用精确目标类型。

5. **地形方块掉落绑定**：把 `sf:terrain_*` 纳入对应标签，并按 `blocks/<命名空间>/<方块id>.json` 标准路径绑定掉落表。

## 六、附：已确认正常的部分

- 53 个模组全部注册，无强制依赖缺失；优化链（Sodium 0.6.9 / Dynamic FPS / EntityCulling / More Culling / ImmediatelyFast / Lithium / FerriteCore / ModernFix）在位。
- 16 个地形方块注册与放置拦截经日志确认；KubeJS 5 个脚本 0 错误 0 警告。
- 结构模板 nbt/snbt 与清单、模板 JSON 引用一一对应，文件层无断链。

---

## 七、二轮落地实施记录（2026-12-19）

> 备份：`backup-implement-20261219-165522/`（改动前的 datapacks、kubejs、存档 datapacks 全量副本，可整体回滚）。
> 以下为离线文件层落地；是否在世界内真正生效，需按 4.1 命令进世界复核。

### 7.1 已落地

| 项 | 处理 | 落点 / 计数 |
| --- | --- | --- |
| 数据包挂载 | 把 `shy-frontier-data` 复制进两个存档 `saves/<世界>/datapacks/`（方案 B），存档旧包已清后重灌；源包与存档包已同步 | 2 个存档各 1 个包，pack_format 48 |
| 遗迹结构注册 | 为 11 个模板生成 `worldgen/structure/*.json`（type `minecraft:structure`，引用同名 nbt）；聚合为 1 个 `structure_set/sf_ruins.json`（random_spread，spacing 40 / separation 12）；两个自定义群系 `structures` 引用该结构集 | structure 11、structure_set 1、biome 2 |
| 地形掉落绑定 | 按标准路径 `loot_tables/blocks/sf/terrain_<shape>.json` 生成 16 张掉落表，按 rock/gravel/soil 族映射；分族标签纳入 16 个 `sf:terrain_*`，总标签 `terrain_irregular` 引用三族 | 掉落表 16、标签 5 |
| 任务字段补齐 | 98 个基础任务按 JustQuests 0.7.4 支持的 codec 补 `repeatable`（daily=true，余 false）、`cooldown_hours`(daily 24)、`reset_on_death`、`team`、`sort`；保留原有主动接取 `auto_accept=false` | 任务 98（main20/side50/hidden8/daily20） |
| 重名清理 | advanced 包（13 个与基础包重名 ID，且依赖未编译的 `sfq:talk_npc` 类型）整体移出加载链到 `datapacks/_disabled-justquests-advanced/` | 冲突 ID 13 个已消除 |
| 未注册物品修正 | `minecraft:sweet_berry_juice`→`sweet_berries`；`minecraft:healing_potion`→`potion`（3 个任务，物品与图标同步） | 任务 3 个 |
| NPC 数据层 | 73 名名册导出精简 JSON 到 `kubejs/data/sf_npc_roster.json`；新增 `kubejs/server_scripts/npc_spawn.js`（去重、实体优先 CustomNPCs 回退村民、持久标记） | 名册 73、脚本 1 |

离线校验：数据包 156 个 JSON 全部合法；6 个 KubeJS 脚本 `node --check` 全部通过；任务目标/奖励/战利品引用的物品与实体均为原版或标签，无悬空 `sf:` 物品引用；配方与奖励物品无未注册项。

### 7.2 仍受环境/模组能力限制，未做到提示词完整度

1. **遗迹自然生成受限**：结构已注册、可被 `/locate structure sf:<名称>` 定位；但主世界群系由 Terralith/Tectonic/TerraBlender 覆盖，两个自定义群系默认不被选中，结构集未必铺进现有 Terralith 世界。模板本体仍是简陋石框，`entities:[]`、无箱子/任务标记/家具，不规则形态未建模——需后续在模板 nbt 内补实体与容器。
2. **NPC 为占位框架**：`npc_spawn.js` 默认 `SPAWN_NPCS=false`（未实测前不刷实体，保 30 帧）。CustomNPCs 的精细外观、对话树绑定、日程导航、交易/招募/关系，离线无法可靠写入；进世界后需用 CustomNPCs GUI 逐个绑定，或待 `sfq` 模组编译后接精确对话目标。手写区块实体 NBT 有损坏存档风险，未采用。
3. **任务不支持的字段**：JustQuests 0.7.4 codec 无放弃规则、失败条件、时限、可重复外的结构化声望/关系/解锁字段；这些只能以奖励字幕/称号文案体现，无法做成引擎判定。
4. **聚落/道路/植被/气候/Boss/装备/经济/剧情/成就**：仍是 `config/` 下设计规格 JSON，无运行时消费方；本轮未生成对应实体或世界特征。
5. **advanced 13 条精确类型任务**：依赖未编译的 `sfq` 模组（maven 不可达、缺 Java 21 构建环境），已禁用；恢复需先编译 `modsrc/sf-quest-objectives`。

### 7.3 进世界复核命令（改动生效后执行）

```bash
# 1. 数据包是否挂载
/datapack list                       # 应见 shy-frontier-data 已启用
# 2. 结构是否注册
/locate structure sf:ancient_ruin
/locate structure sf:guzhong_house
/locate structure sf:stone_bridge
# 3. 群系
/locate biome sf:sf_ancient_ruins
# 4. 任务书：按 J 看 main/side/hidden/daily 分类；/quest reload
# 5. 地形方块：创造取出 sf:terrain_*，破坏看掉落是否按族产出
# 6. 日志：确认无 datapack/worldgen 加载报错
```

### 7.4 后续若要继续推进的优先级

1. 进世界确认数据包挂载与结构定位；把 `sf_ruins` 结构集注入 Terralith 主群系（群系覆盖层或 biome tag）。
2. 用 CustomNPCs GUI 把 73 名册落到实体并绑定对话；验证后再把 `npc_spawn.js` 开关打开。
3. 补模板 nbt 的箱子/标记/NPC 出生点；编译 `sfq` 恢复 advanced 任务。
4. 聚落/道路/植被需对应生成模组（如 Millénaire 类）或写 worldgen 特征，当前实例未装此类模组。

### 7.5 桥接模组 sfbridge 加载实测记录（2026-12-19 17:16）

- **工程**：`sf-mod/`（源码 `src/sf/bridge/SFBridge.java`、`build.sh`）；产物 `build/sfbridge-1.3.0-neoforge-1.21.1.jar`，已入实例 `mods/`（53→54）。模组定位：把核心数据包 `data/sf/**` 内置进 jar，随模组全局加载，新世界也生效；主类仅用 FML/事件总线/注册表稳定 API，不直接引用 MC 内部易变命名方法，规避离线打包重映射风险。
- **FML 实测加载证据**（`logs/latest.log`）：
  1. `Found mod file "sfbridge-1.3.0-neoforge-1.21.1.jar"`（mods 文件夹定位成功）；
  2. 模组表登记 `SkyFrontier Bridge 1.3.0 (sfbridge)`；
  3. 主类构造执行 `[SFBridge] 苍穹边境桥接模组加载中 · 1.3.0`（类加载成功，无 ClassNotFound/签名错误）；
  4. 资源管理器挂载 `mod/sfbridge`。
- **完整性核对**：jar 共 203 条目，源包 178 个文件全部在内（justquests 99、loot_tables 27、recipes 10、structures 22、tags 5、worldgen 14）；唯一中文文件名 `terrain_ore_关联.json` UTF-8 标志位置位，`zipfile.testzip` 无损坏条目。
- **运行状态**：启动耗时 78.07 秒到主菜单；`Can't keep up` 计数 0；本次启动未生成新 crash report；`sfbridge/sf.bridge` 相关 ERROR/Exception/FAIL 为空。日志中既有 WARN（modernfix/lithium mixin 覆盖、MTS 模型兼容、离线 SSL 认证）与本模组无关。
- **仍待世界内复核**：GLFW 游戏窗口 AX 不可达，无法由助手在 GUI 内执行 `/datapack list`、`/locate structure`、任务书与 NPC 实体核对；需进入存档后按 7.3 命令清单确认。模组 jar 内置 data 与存档 `datapacks/` 副本当前并存，同名由覆盖机制处理；待世界内确认模组 data 被服务端读取后，再清存档副本避免双份。

### 7.6 三优先级功能落地记录（2026-12-19 17:36）

**① 遗迹注入主世界群系**
- 新增标签 `data/sf/tags/worldgen/biome/has_structure/sf_ruins.json`：把 `sf:sf_ruins` 结构集放行到原版陆地群系标签（is_forest/is_hill/is_jungle/is_mountain/is_savanna/is_taiga/is_badlands/is_beach）+ 若干原版陆地群系 id，并以 `#terralith:reference/all_with_structures`（required:false）兜底 Terralith 89 个群系。机制为原版 has_structure 标签，不依赖 TerraBlender 内部类、无需改 Terralith 源码。
- 结构集密度由 spacing 40/separation 12 放宽到 **48/16**，降低 8GB 机器区块生成压力。
- 离线核对：标签引用的原版标签/群系 id 全部存在，无缺失；Terralith 兜底标签已确认存在。

**② NPC 名册生成 + 性能开关 + 任务对接**
- 修正 `kubejs/server_scripts/npc_spawn.js`：名册/映射读取全程容错；实体优先 `customnpcs:customnpc`、回退村民；持久字段补 `sf_quest_id`；站位围绕玩家半径 6、落地取 WORLD_SURFACE；保留 `SPAWN_NPCS=false` 默认关闭、`NPC_SPAWN_LIMIT=24` 上限、去重标记 `sf_npc`。
- 新增映射 `kubejs/data/sf_npc_quest_map.json`：38 个职业词 → side 任务 id 全覆盖；映射结果只写入实体持久数据，**不主动派发任务**（避免直调 JustQuests 内部 API）。
- 受限：名册无坐标，占位实体围绕玩家生成；CustomNPC 外观/对话树/交易/日程仍需游戏内 GUI 绑定；脚本运行时 API 未实测，故默认关闭。

**③ 成就 / 剧情 / 任务状态桥接**
- 新增 4 个数据包成就 `data/sf/advancement/`：`root`（起点）、`explore_ruins`（进入自定义群系）、`ruin_slayer`（击杀 10 不死生物）、`relic_collector`（收集 3 苔藓石砖）；criterion 全部用原版 trigger（location/player_killed_entity/inventory_changed），不依赖未注册 sf 物品。
- `quest_hooks.js` 初始化声望持久 NBT（`sf_rep_<势力>`，默认 0），新增 `/sf reputation` 查看命令；主动接取、无惩罚放弃。
- **边界**：JustQuests 0.7.4 内部直接监听原版事件推进目标，未对外暴露“任务完成/接取/放弃”事件或读取 API；任务时限、放弃规则、完成触发剧情字幕、声望增减，当前仅预留 NBT 字段，需后续在 sfbridge Java 模组挂 NeoForge 事件或编译 sfq 扩展接入。

**离线校验结论**
- 数据包全部 JSON `json.load` 0 非法；5 个 KubeJS 脚本 `node --check` 全部通过。
- 重建 `sfbridge-1.3.0-neoforge-1.21.1.jar`：212 条目，`testzip` 无损坏；主类 `SFBridge.class` 与 mods.toml 未变；成就 4、群系标签 1 已内置；已同步到两个存档 datapacks。
- **待重启实测**：本次 GUI 通道不可用，未重启读日志。下次启动需确认：无成就/标签/结构集解析报错，`/datapack list` 见到 sf 包，`/locate structure sf:ancient_ruin` 可定位，成就树可见。

## 7.7 注册表加载失败修复（2026-12-19 17:52 启动实测）

**现象**：点单人/新建世界即崩，崩溃报告 `IllegalStateException: Failed to load registries due to above errors`，新旧世界都进不去。

**根因**（`logs/latest.log` 注册表段）：
- 11 个世界生成结构 `worldgen/structure/*.json` 的 `type` 写成无效值 `minecraft:structure`，1.21.1 结构类型注册表（`worldgen/structure_type`）无此键；且缺配套 jigsaw 池与正确 NBT 绑定。
- 2 个自定义群系 `sf_ancient_ruins` / `sf_amber_forest` schema 非法：`features` 误用 `{steps:[...]}` 对象（合法为 11 步数组的数组）；`spawners` 用了非法键 `water`/`water_creative`；effects 缺 `water_fog_color`；顶层多出 `height`、`structures`、`sounds` 等非法字段。

**处理**：
- 停用未就绪的结构链：11 个结构 JSON + 结构集 `sf_ruins.json` + 群系标签 `has_structure/sf_ruins.json`，备份到实例 `backup-disabled-worldgen/`（数据包源外，不参与注册表加载）。结构 NBT 模板留在 `data/sf/structures/`，未被 worldgen 引用，无害。
- 按原版 `the_void`/`plains` 合法 schema 重写 2 个群系：features 11 个空步骤、spawners 8 个合法键、effects 补齐 `water_fog_color`、移除非法顶层字段；保留自定义温度/颜色/僵尸生成。
- 三处载体同步：数据包源 → 两个存档副本（rsync --delete）→ 重跑 `build.sh` 重建 `sfbridge` jar 并覆盖到 mods；旧 jar 备份 `sfbridge-old-regfix-*.jar.bak`。
- 离线校验：数据包 + 副本 JSON `json.load` 0 非法；群系三处（源/jar/副本）md5 一致；成就 parent 链闭合（root→explore_ruins/ruin_slayer→relic_collector）；无悬空 `sf:` 结构/群系引用。

**启动实测**：游戏 90.9 秒到主菜单，`mod/sfbridge` 已挂载；日志中 `Failed to parse sf:`、`Failed to load registries`、`Registry loading errors` 计数 **0**，无新崩溃报告；两个存档 `level.dat` 完好。

**遗留 / 受限**：
- 结构遗迹暂未接入世界生成：需在游戏内用结构方块搭建导出合法 NBT + jigsaw 池后，再按 1.21.1 结构 schema 重新接入；离线手写 NBT 二进制有坏档风险，未采用。
- 两个自定义群系已合法注册，但未接入主世界群系注入链（无 biome modifier/标签放行），不会自然出现；成就 `explore_ruins` 的群系条件随之暂不可达成。
- 进存档的世界内运行时验证（`/datapack list`、找 NPC、成就树）待在游戏内点入存档后确认；MC GLFW 窗口 AX 不可达，自动点击进世界不可行。

## 7.8 模组汉化补全 + 任务链依赖/生物误用修复（2026-12-19 18:52）

### ① 汉化资源包
- 盘点基线：逐 jar 解析 `assets/<ns>/lang/`，叠加 jar 自带 `zh_cn.json` 与资源包已有译文，按 key 集合 + 值含中文双层核对。
- 本轮补译并合并进资源包 `resourcepacks/shy-frontier-assets/`：
  - 第一批：tectonic/terrablender/xaeroworldmap/justquests。
  - 第二批 14 个小缺口模组：curios/moreculling/xaerobetterpvp/cloth-config2/patchouli/create_new_age/create/iris/dynamic_fps/mts/distanthorizons/customnpcs/modernfix/inventoryprofilesnext。
  - 第三批：xaerominimap 128、biomesoplenty 161、epicfight 269、jei 370、framedblocks 330（178 条界面/提示/配置/物品 + 152 方块名规则化，32 条 Flat/Large/Small/Corner 等复合方块名手工补齐）。
  - 值级缺口补译：epicfight 305 条（属性/技能/GUI/提示/音效/数据包编辑器界面）、terralith 19 条配置项、create 成就 1、irons_spellbooks 咒语/武器/等级标签 3、inventoryprofilesnext 批量重命名 1。
- 校验：31 个 `zh_cn.json` 共 3103 词条，`json.load` 0 错误；en/zh key 集合缺 0 多 0；`%s/%1$s/%d/%%` 占位符与 `§` 颜色码、`\n` 换行全部保留一致。
- **关键修复**：资源包 `pack_format` 原为 48（对应更高 MC 版本），被 1.21.1 判为不兼容并列入 `incompatibleResourcePacks`，导致汉化不加载；已改为 **34**（1.21.1 资源包格式），并从 `options.txt` 不兼容列表移除 `file/shy-frontier-assets`；启用列表保留该包。旧 `pack.mcmeta` 备份 `pack.mcmeta.bak-48`。
- 剩余未译英文均属应保留内容：唱片/乐曲作者名、单位缩写（mB/FE/RPM/˚T/⚡/t）、命令名与参数、键位名（SHIFT/CTRL/ALT）、渲染引擎名（OpenGL/Blaze3D）、罗马数字、注释 key、纯占位符串。

### ② 任务链依赖断裂修复
- **现象**：18:07 日志批量 `justquests/ WARN`：主线 main.02→main.20 共 19 个任务 `requires` 指向的任务不存在，提示 `did you mean sf:main/main.01?`，整条主线链永远无法解锁。
- **根因**：`requires` 写成 `sf:main.01`（点分隔），而 JustQuests 任务注册 ID 为路径 `sf:main/main.01`（斜杠分隔）。
- **处理**：数据包源 `datapacks/shy-frontier-data/.../main/main.XX.json` 19 个文件，`sf:main.` → `sf:main/main.`；改后全量校验所有 `requires` 均可解析到存在的任务 ID，残留错误 0。备份在 `backup-questchain-20261219/`。

### ③ 生物实体被误用作物品/图标修复
- `daily/daily.009`、`daily/daily.014`：目标原为 `collect_item` + `item: minecraft:zombie`（生物不是物品，目标永不计数），按任务本意改为 `kill_mob` + `entity: minecraft:zombie`。
- 6 个任务图标用生物实体（zombie/spider/bat/wolf），JustQuests 图标需物品，统一改为对应刷怪蛋：`zombie_spawn_egg`/`spider_spawn_egg`/`bat_spawn_egg`/`wolf_spawn_egg`。
- 全量复查：98 个任务 JSON `json.load` 0 非法；41 个物品/奖励物品全部为原版物品，无生物实体；`categories.json` 的 main/side/daily/hidden 四类齐全，任务分类均有对应。

### ④ 同步与重建
- 数据包源 rsync `--delete` 同步到三个存档副本（新的世界 / 新的世界 (1) / 新的世界 (2)），副本 `main.02` requires 已校验为 `sf:main/main.01`。
- 重跑 `sf-mod/build.sh`：编译 Java → 内置 `data/sf` → 打包；新 jar 199 条目、`testzip` 无损坏，任务依赖/目标/图标抽样正确；已覆盖 `mods/sfbridge-1.3.0-neoforge-1.21.1.jar`，旧 jar 备份 `sfbridge-old-questchain-174943.jar.bak`。

### ⑤ 遗留 / 待重启实测
- 本轮改动（汉化包格式、任务链、生物误用）需重启游戏加载；进存档世界内验证（任务书主线链可逐级解锁、日常猎杀计数、图标显示、界面中文）待游戏内点入存档后确认。MC GLFW 窗口 AX 不可达，自动点击进世界不可行。
- 日志中仍存在、判定为模组自带瑕疵、离线不改 jar：create_connected/createdieselgenerators 掉落表未知物品 ERROR；两条空配方 WARN（空 ingredient/空 template）；ultramarine/c/oc 标签缺失 WARN；epicfight `air_slash` 技能与 `wooden_sword` 反序列化 WARN；DH 远景着色器 NPE（历史已缓解）；ironslib HTTP 连接超时（网络项）。
- 历史受限未闭环：遗迹结构链仍停用（缺 jigsaw 池与合法 NBT）；两个自定义群系未接入主世界注入链。

## 7.9 三轮启动日志瑕疵修复（2026-12-19 19:10，实例已进存档）

> 日志：`logs/latest.log`（18:56:15→19:00:06，已进存档）。本轮按"可离线修复 / 模组 jar 内渲染瑕疵"分类处置；我方数据包（sfbridge + 存档 shy-frontier-data）justquests、advancement、注册表类 ERROR 为 **0**。

### ① 已离线修复（资源包 / 数据包 / 配置覆盖，不改模组 jar 核心逻辑）

| 项 | 现象（日志计数） | 根因 | 处置落点 |
| --- | --- | --- | --- |
| Epic Fight 4 个武器模型加载失败 | ERROR ×4：`forge:separate_transforms` / `forge:obj` 未注册 | jar 内嵌旧包 `packs/epicfight_legacy/` 沿用旧 Forge 命名空间；NeoForge 21.1.251 只注册 `neoforge:` | 资源包覆盖 `assets/epicfight/models/item/{glove,iron_greatsword,uchigatana,uchigatana_sheath}.json`，loader 前缀 `forge:`→`neoforge:`；引用的 `.obj` 在主包内齐全 |
| 掉落表未知物品 | ERROR ×17：16 个 `create_connected:dye_depot_*_fan_dyeing_catalyst` + `createdieselgenerators:andesite_girder_strut`，`Unknown registry key in item` | 这些物品依赖未安装的扩展色/前置，条件注册跳过，但掉落表仍打包引用 | 数据包按标准路径生成 17 张空掉落表（`pools:[]`）覆盖；已 rsync 三存档副本（各 17 个，md5 一致）；`build.sh` 改为内置 `data/` 全量，下次重建 jar 一并打包 |
| DH 远景通用物体渲染 NPE | ERROR ×1：`shaderProgram is null`（render pass OPAQUE_AND_TRANSPARENT）；WARN：Generic rendering not supported by Mac | macOS 不支持 DH 通用物体渲染（云/信标束），shader 未初始化即被调用 | `config/DistantHorizons.toml`：`enableGenericRendering=false`、`enableCloudRendering=false`、`enableBeaconRendering=false`；旧配置备份 `DistantHorizons.toml.bak-generic` |
| CustomNPCs 4 个物品模型缺贴图 | WARN ×4：`npcmailbox/2/3`、`npccarpentybench` Missing textures | 模型 particle 贴图前缀写错（`block(s)/mailbox1`），实际贴图在 `textures/models/mailbox1.png` 等 | 资源包覆盖 `assets/customnpcs/models/item/` 4 个模型，particle 指向存在的 `models/mailbox1/2/3`、`models/carpentrybench` |

### ② 判定为模组自带 / 前置缺失，离线不改 jar（记录为已知限制）

| 类别 | 日志表现 | 离线边界 |
| --- | --- | --- |
| IR (cam72cam) 机车图标渲染 | ERROR ×54：`We broke something: 1280`（GL_INVALID_OPERATION），无堆栈，UMC 内部 catch；机车物品栏图标渲染 | jar 内 GL 渲染逻辑，数据包/资源包/配置无法根除；不崩溃，图标可能缺细节 |
| MTS 载具模型/音频 | `engineamci4` legacy compat 失败、`For input string: "roller2"`（OBJ 对象名被当数值解析）、`IV AUDIO RESET` ×2、preload 166 models | 前者为官方包旧 OBJ 格式与 MTS 解析层兼容瑕疵，仅影响该引擎灯光/履带细节；后者为 OpenAL 上下文重连，噪音级 |
| create_connected 催化剂模型缺贴图 | WARN ×5：`fan_enriched/glooming/soul_stripping/transmutation/ending_catalyst_dragons_breath` | 与 dye_depot 同源，前置扩展色未装，模型/贴图连带缺失，无离线贴图来源 |
| MTS `scout_netherite` 物品模型 | WARN ×1 缺贴图 | 模型 parent `mts:item/basic` 贴图层透传链细节，属官方包打包问题 |
| Patchouli 配方未注册 | WARN ×2：`irons_spellbooks:cryomancer_helmet` / `pyromancer_helmet` crafting 配方找不到 | irons_spellbooks 自身配方未启用/前置缺失，非我方数据包 |
| 标签缺失 | WARN：`ultramarine:incorrect_with_porcelain`(block)、`c:ingots/cobalt`、`oc:datacard1`、`oc:materialtransistor`(item) | 他人物品模型/配方引用未定义标签，模组自带 |
| 数据映射类型不存在 | WARN：`create_dragons_plus:fan_processing_catalysts/coloring` data map 类型不存在 | 模组配置引用，离线难修 |
| 空 ingredient / 空 template 配方 | WARN ×2：`ultramarine:cobalt_dust_compat` 空 ingredient、`incendium:upgrade_elytra` 空 template | 模组 jar 内 KubeJS 脚本生成的兼容配方，非我方脚本 |
| 其他引擎层 WARN | GeckoLib 动画文件名格式、mixin `Shift.BY=2` 超限、ShaderInstance uniform 缺失、sprite unused frames、texture mip 降级、epicfight `wooden_sword` 反序列化、ModernFix 错误时序、JEI 注册耗时、Flywheel indirect→instancing 回退、DH G1 GC / 内存低提示 | 均为模组/优化层提示，不影响进世界；其中 Flywheel 回退与 30fps 档、8GB 内存环境相符 |
| 网络项 | ironslib HTTP 连接超时 | 离线环境不可达，不影响单机游玩 |

### ③ 本轮复核（对照提示词 16.5 测试校验项）

- ✅ 已通过离线/日志：模组依赖注册、配置路径、语言键（我方 RP 31 包 3104 词条，key 集合一致，0 JSON 错误）、我方配方 10 个合法、掉落表未知项已空覆盖、16 地形方块注册与放置拦截、存档 `level.dat` 完好、sfbridge 已挂载、世界自动加载 `shy-frontier-data`。
- ✅ 汉化覆盖复核：游戏语言 `lang:zh_cn`；我方 RP 未单独建文件的 9 个模组（create_connected / createdieselgenerators / entityculling / fetziscommon(fetzisasiandeco) / immersive_aircraft / jade / libipn / ultramarine / yacl）jar 内**自带完整 zh_cn**，en/zh key 集合 0 缺译，随 `mod_resources` 自动加载；加上我方 RP 补漏词条，界面/物品/配置中文基本全覆盖。
- 🔶 需进世界运行时确认：任务书主线链逐级解锁、日常猎杀计数、成就树可见、NPC 实体、地形方块掉落按族产出。
- ❌ 历史受限未闭环：遗迹结构链停用（缺 jigsaw 池与合法 NBT）；2 个自定义群系未接入主世界注入链；聚落/道路/植被/气候/Boss/经济/剧情分支仍为 `config/` 规格草稿；服务端启动、联机、世界生成一致性、载具/NPC 持久化实测未做（GUI 通道不可达）。

### ④ 生效前提（改动已落地，重启客户端加载）

- 资源包覆盖模型（epicfight / cnpcs）、DH 配置：重启客户端后加载；进世界后可 `/reload` 重载数据包掉落表。
- **已执行（游戏退出后）**：新 `sfbridge-1.3.0-neoforge-1.21.1.jar`（222 条目，testzip 无损坏，17 张空掉落表 + 192 条 sf）已覆盖 `mods/` 同名 jar；旧 jar 备份 `sfbridge-old-loottable-1910.jar.bak`。`options.txt` `simulationDistance` 已由 12 降到 8（备份 `options.txt.bak-simdist`）。
- 30fps 档现状：`maxFps=30`、`renderDistance=5`、`simulationDistance=8`、`graphicsMode=0`、`particles=0`、`clouds=false`、DH 线程 1 / `PRE_EXISTING_ONLY`、`lang=zh_cn`。退出时无残留 java 进程、无新崩溃报告（crash-reports 内两份为 17:38/17:45 早期 OOM/冲突阶段遗留）。

### ⑤ 重启后回归验证清单

1. 启动日志不再出现 epicfight `forge:separate_transforms/forge:obj` 未注册、4 个武器模型加载失败。
2. 不再出现 17 条掉落表 `Unknown registry key in item`；cnpcs 4 个物品模型不再 Missing textures。
3. DH 远景渲染不再抛 `shaderProgram is null`。
4. 我方 justquests / advancement 仍 0 报错；任务书主线链可逐级解锁、日常猎杀正常计数。
5. 观察帧率：30fps 档封顶 30，进世界初期峰值卡顿后回落；仍卡则按 #27 继续降实体/视距。


## 7.10 四轮：遗迹世界生成链落地 + 群系填充 + 任务字段/成就补齐（2026-12-19 19:40）

> 范围：纯数据包/资源包/桥接模组内置数据，未新增 Java 类、未改模组核心逻辑（提示词规则 3）。数据源 `datapacks/shy-frontier-data/data`，已 rsync 三存档副本（各 198 个 JSON）。

### ① 已离线落地

| 项 | 内容 | 校验结果 |
| --- | --- | --- |
| 结构 NBT 模板修复 | 11 个遗迹模板由规整 SNBT 重建为合法原始 NBT（未 gzip，DataVersion 3953）；修正未注册方块 `ultramarine:roof_tile`→已注册 `ultramarine:gray_roof_tiles` | 解码器回读：size/palette/blocks 全部对齐，State 索引不越界，0 未注册方块；旧 NBT 备份 `backup-nbt-20261219/` |
| 遗迹世界生成链 | 11 个 `template_pool`（single_pool_element → `sf:<模板>`）+ 11 个 `structure`（jigsaw，`start_pool`=池路径 id，`biomes` 带 `#` 标签引用，surface_structures / beard_thin）+ 3 个 `structure_set`（random_spread，spacing 32–36 / separation 11–13，盐值唯一）+ 3 个 `has_structure` 群系标签，绑定原版 plains/forest/taiga/meadow/savanna/river/beach 等 | 交叉引用 0 错误：池→NBT、结构→池、集合→结构全部指向存在条目；JSON 198 份 0 解析错误 |
| 群系特性与生物填充 | `sf:sf_amber_forest`（温带林：羊/猪/鸡/牛/狐 + 僵尸/骷髅/蜘蛛/苦力怕/末影，植被 trees_plains/forest_flowers/patch_grass_forest/forest_rock/vines）；`sf:sf_ancient_ruins`（荒野遗迹：狼/兔 + 僵尸/骷髅/蜘蛛/苦力怕/女巫/末影，patch_grass_plain/patch_dead_bush/forest_rock）；11 个装饰槽位对齐 | 引用的 placed_feature 与实体均取自模组群系白名单，0 未核实条目 |
| 任务字段清理 | 98 个任务移除 JustQuests 0.7.4 不识别的 `auto_accept`、`count_earlier`（共 196 处）；保留已核实合法键：title/description/category/requires/repeatable/cooldown_hours/sort/objectives/rewards/icon/team/requires_min/reset_on_death/groups/labels | 8 类目标（collect_item/kill_mob/interact_entity/submit_item/trade_villager/find_structure/place_block/stat）与 4 类奖励（give_item/xp/title/message）字段与对应类逐一匹配；主线前置链 0 断裂；20 个日常 `repeatable=true` + `cooldown_hours=24` 已正确 |
| 成就补齐 | 新增 5 个可达成原版 trigger 成就：`resource_iron`(收铁锭)→`resource_gem`(钻石)、`builder`(石砖)、`combat_skirmish`(杀骷髅)、`explorer_village`(进原版村庄)；均挂 `sf:root` | 成就树 parent/requirements/criteria 一致性校验通过；不依赖未注入主世界的自定义群系 |

### ② 仍受模组能力 / 环境限制，未做到提示词完整度

| 受限项 | 原因 | 可行路径（超出本轮纯数据包范围） |
| --- | --- | --- |
| 两个自定义群系未注入主世界权重 | TerraBlender 4.1.0.8 仅提供 Java API（`EndBiomeRegistry`/`IExtendedBiomeSource`）注册群系；纯数据包 `biome_modifier` 只能改已有群系的特性/生物，不能把新群系加入 multi_noise biome source 选择权重 | 需 NeoForge Java 注册群系或自定义 biome source；遗迹结构已绑定原版群系，可在主世界正常生成，不依赖这两个新群系 |
| `explore_ruins` 成就暂不可达成 | 其条件检查 `sf:sf_ancient_ruins`/`sf:sf_amber_forest` 两个未注入群系 | 群系注入主世界后自动可达成；或改为检查已生成的 `sf:` 遗迹结构 |
| NPC 对话/交易/日程路线/外貌体型服装 | CustomNPCs 世界数据，需游戏内 GUI 配置；无纯数据包文本注入通道 | 游戏内逐个配置 NPC 数据 |
| 声望 / 经济 / 买卖供需 / 关系奖励 | 需服务端 Java 逻辑读写；JustQuests 0.7.4 奖励 codec 不支持金钱/声望/关系类型 | 服务端模组或脚本事件扩展 |
| NPC AI 日常导航/避让/守卫换班、Boss 多阶段与阶段转换/专属掉落、同伴招募升级复活、道路系统与聚落实体布局/农田植被按聚落匹配 | 属实体 AI / 服务端生成逻辑，数据包无法实现 | 对应服务端模组或 Java 开发 |
| 任务时限 / 放弃标记 / 声望奖励 / 关系奖励 | JustQuests 0.7.4 record codec 无对应字段（硬塞会被忽略或报错） | 更换任务模组或扩展其数据类 |
| 任务目标-标题语义错配 | 个别支线目标物品与剧情不符（如 side.001 找山羊却收石头、side.022 找孩子收石头、side.034 采药收石头、side.047 射箭比赛用 anvil 统计）；属内容层调整，按规则 1 未擅自脑补 | 待确认目标物后统一改 JSON |
| 服务端启动 / 联机 / 世界生成一致性 / 载具与 NPC 持久化实测 | GUI 通道与在线环境不可达，本轮离线完成 | 进专用服务端或联机环境实测 |

### ③ 生效前提（本轮改动已落地）

- **存档内数据包**：三副本已同步。任务/成就/掉落表可在游戏内 `/reload` 重载；**世界生成结构（structure/set/pool/群系标签）与新群系需重启世界后在新区块生效**，已生成区块不会回溯补结构。
- **sfbridge 内置数据包**：当前运行中 jar（222 条目）仍为旧数据，本轮世界生成链/池/新成就/新 NBT 尚未打入。**需退出游戏后**执行 `bash sf-mod/build.sh` 重建并覆盖 `mods/sfbridge-1.3.0-neoforge-1.21.1.jar`（build.sh 已全量复制 `data/`）；Java 源码本轮无改动。
- 重启后回归：启动日志无 `worldgen`/`justquests`/`advancement` 报错；新遗迹在林地/平原/山地自然出现；成就树新增 5 个条目；日常任务 24h 冷却生效。


## 7.11 收尾：jar 重建覆盖 + 命名规范化 + 全量交叉引用扫描（2026-12-19 20:45）

> 7.10 ③ 中"需退出游戏后重建"的待办已完成。

- **jar 已重建并覆盖**：游戏退出后执行 `sf-mod/install_jar.sh`，旧活跃 jar 自动备份为 `sfbridge-old-204322.jar.bak`；新包 `mods/sfbridge-1.3.0-neoforge-1.21.1.jar`（131853 字节）校验通过。包内计数：结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9。
- **命名规范化**：孤立掉落表 `terrain_ore_关联.json`（中文文件名、无任何引用）重命名为 `terrain_ore_mixed.json`，源与三存档副本同步；包内剩余非 ASCII 文件名 0。
- **全量扫描**：`tools/final_scan.py` 遍历 198 个 JSON 解析合法性，并核对 池→NBT、结构→池、结构→群系标签、集合→结构、成就 parent、任务 requires 前置链，交叉引用 0 缺失（`minecraft:` 前缀视为原版内置节点）。
- **生效前提**：任务/成就/掉落表下次启动即加载；**世界生成结构（structure/set/pool/群系标签）需在新区块自然生成**，已生成区块不回溯补结构；两个自定义群系仍未注入主世界权重（受限，见 7.10 ②）。
- **待进游戏实测**（离线无法闭环）：启动日志无 `worldgen`/`justquests`/`advancement` 报错；新遗迹在林地/平原/山地出现；成就树新增 5 个条目；日常任务 24h 冷却；30fps 档稳定帧率（#27）。


## 7.12 支线任务语义核对清单（待用户确认，未擅自改）

> 规则 1：不脑补剧情内容。以下为标题/目标语义不一致或弱替代条目，确认目标后再统一改 JSON。

### A. 目标物品/统计与标题明显不符（建议修正）

| 任务 | 标题 | 当前目标 | 问题 |
| --- | --- | --- | --- |
| side.001 | 寻找走失的山羊 | collect_item stone | 收石头与寻山羊无关 |
| side.022 | 寻找迷路的孩子 | collect_item stone | 收石头与寻孩子无关，宜为 interact_entity 村民 |
| side.034 | 沼泽采药 | collect_item stone | 应收沼泽植物类物品 |
| side.047 | 射箭比赛 | stat interact_with_anvil | anvil 交互不在 JustQuests StatObjective 内置统计内，可能永不计数；宜改为击杀骷髅/收集箭矢类目标 |

### B. 弱替代（原版无对应实体/结构，用原版近似项）

| 任务 | 标题 | 当前替代 | 说明 |
| --- | --- | --- | --- |
| side.011 | 清剿盗匪营地 | kill zombie | 原版无盗匪实体 |
| side.039 | 驱逐遗迹盗匪 | kill zombie | 同上 |
| side.016 | 侦察废弃据点 | find_structure #minecraft:village | 原版无据点结构 |
| side.035 | 沙漠商队护送 | find_structure #minecraft:village | 原版无商队结构 |
| side.032 | 采集啤酒花 | collect wheat | 原版无啤酒花作物 |
| side.021 | 修缮木桥 | place stone_bricks | 木桥宜用木板/木栅栏 |
| side.037 | 修筑农田水渠 | collect water_bucket | 水渠宜为放置水/方块目标 |
| side.018 | 洞穴除蝠 | kill bat | 原版蝙蝠非洞穴主要怪物 |

### 说明
- 这些条目的 JSON 字段合法、可被 JustQuests 加载，只是剧情语义与目标未对齐；不影响主线链与日常任务运行。
- A 组中 side.047 存在"可能无法完成"的计数风险，建议优先确认。


## 7.13 数据包受限项的落地路径矩阵（2026-12-19）

> 结论：受限项不是"做不了"，而是分属四条不同出路。按"现有配置 / 数据包+命令 / 补装模组 / 写 Java"归类。当前实例 NeoForge 1.21.1、8GB、30fps 档。

### 路径一：现有模组 + 游戏内 GUI 配置（零新代码、零新模组）

| 受限项 | 已装承载模组 | 落地方式 | 局限 |
| --- | --- | --- | --- |
| NPC 对话/按钮/命令链 | CustomNPCs（noppes） | NPC 编辑 GUI 对话页签加台词、命令按钮、挂交易 | 对话/NPC 数据存世界存档，无法纯数据包批量注入 |
| NPC 交易 | CustomNPCs | 交易页签设买卖条目 | 同上 |
| NPC 外貌/体型/服装/手持穿戴 | CustomNPCs | 皮肤页签、模型缩放、装备穿戴 | 自定义模型需额外模型资源 |
| NPC 基础 AI（跟随/返回/游荡/注视/守卫/攻击目标） | CustomNPCs（内置 AI 类：Follow/Return/Wander/Look/Guard/AvoidTarget 等） | AI 页签勾选 | 内置 AI 无复杂换班/昼夜排班 |
| 战斗轻攻击/格挡/闪避/技能/武器差异 | epic-fight | 其配置与装备配置 | 招式/数值需调试 |
| 载具操作/改装/持久化 | MTS Official Pack + Immersive Vehicles + immersive_aircraft | 模组自身世界数据保存 | 跨存档持久化需实测 |
| 加工设备/资源链/配方 | create / connected / new-age / diesel | 数据包 recipes（现有 10 条） | 高级设备链需补配方 |

### 路径二：数据包 + 记分板/命令/KubeJS（不补新模组，桥接层可落地一部分）

| 受限项 | 可行做法 | 依据 |
| --- | --- | --- |
| 声望/关系值 | 记分板存 `sf_reputation` 等；任务奖励用 JustQuests 原生 `CommandReward`（字段 `command`，grant 时在 ServerPlayer 执行）跑 `scoreboard players add @s ...` | 已反编译确认 CommandReward 存在且仅一条 command 字段 |
| 经济/金币 | 记分板金币 + 村民交易/命令兑换；动态供需仍需脚本 | 同上 |
| 扩展奖励 | 数据包可配 `LootTableReward`(战利品表)、`EffectReward`(药水效果)、`BadgeReward`(徽章)、`ChoiceReward`(分支选择)、`CommandReward`(命令) | 已确认奖励类齐全 |
| 任务时限/失败/放弃标记 | KubeJS 监听任务接取与定时检查，超时用命令移除/标记 | JustQuests record codec 无对应字段 |
| 自定义怪物掉落/精英词缀 | 掉落表 + KubeJS 实体属性/掉落事件 | 数据包掉落表已就位 |
| 任务类型扩充 | 除现有外，JustQuests 还提供 FindBiome/GainAdvancement/ReachLocation/BreedAnimal/Cook/Craft/Fish/ReachLevel/Consume/Brew/Enchant/Mine/Smelt 等目标类型 | 已反编译确认目标类 |

### 路径三：补装服务端模组（Modrinth 1.21.1 NeoForge 已核实版本）

| 需求 | 候选模组 | 版本 | 必填依赖 | 备注 |
| --- | --- | --- | --- | --- |
| Boss 多阶段/阶段转换/专属掉落 | L_Ender's Cataclysm | 1.21.1-3.33 | Lionfish-API（未装，需补）+ Curios（已装） | 重型，先加实测帧率 |
| 敌对/友方生物扩充（替代部分自定义怪物） | Friends&Foes | neoforge-5.0.8+mc1.21.1 | 无 | 含铜傀儡/女巫/幻术师等 |
| 守卫/战斗随从 | Guard Villagers | 2.4.14-1.21.1 | 无 | 村民守卫作战 |
| 同伴/婚姻/关系 | MCA Reborn | 7.8.4+1.21.1 | 无 | 关系/家庭体系 |
| 宠物同伴 | Critters and Companions / Chested Companions | 待核 | 待核 | 跟随宠物 |

> 性能提醒：8GB、30fps 档已加载约 70 模组；Boss/生物/随从模组都会增加实体与渲染负载，建议逐项加入、进游戏测帧率后再保留。

### 路径四：在 sfbridge 写 Java（桥接壳已预留 RegisterEvent 扩展点）

| 受限项 | Java 落地方式 | 成本/风险 |
| --- | --- | --- |
| 自定义实体（荒野狼/巨魔/食人魔/沙虫/冰狼/火蜥蜴/魔像/诅咒骑士/法师） | 注册 EntityType + 模型动画（geckolib 已装）+ 属性/AI 目标/掉落 | 模型/动画/数值调试量大，需进游戏反复测 |
| 两个自定义群系注入主世界权重 | TerraBlender API 注册或自定义 biome source（已有 TerraBlender 依赖） | 纯数据包无法加权重 |
| 复杂 NPC AI（避让/换班/守卫调度） | 自定义 Goal 目标类 | 需服务端 AI 逻辑 |
| 道路系统/聚落布局/农田植被匹配 | 自定义 worldgen decorator 或 jigsaw 结构拼图 | 聚落整体布局需生成层配合 |

### 路径五：单机离线无法闭环，需环境实测

服务端启动/联机同步/世界生成一致性；载具/NPC 跨存档持久化；多人下复杂调度状态保存。

### 即时可修（数据包层，不依赖上述路径）

- `side.047` 射箭比赛误用 `stat:interact_with_anvil`（不在 StatObjective 白名单，可能永不计数），应改为 KillMob(骷髅/弓箭手) 或 CollectItem(箭)。

## 7.14 路径三本地落地 + 路径四 Java 第一批（2026-12-20）

### ① 路径三：本地模组校验结果

| 模组 | 本地文件 | 完整性 | 备注 |
| --- | --- | --- | --- |
| Friends&Foes | 5.0.8 | OK | 云主机另存有 5.0.9，未强制升级 |
| Guard Villagers | 2.4.14 | OK | 无依赖 |
| MCA Reborn | 7.8.4 | OK | Melodies 为可选依赖 |
| Chested Companions | 1.3.1 | OK | 无依赖 |
| Critters and Companions | 2.7.1 | OK | Architectury/Geckolib/YACL 已装 |
| Immersive Melodies | 0.8.6 | 已修复 | 本地原包损坏（非 zip），已重下 5.44MB 校验通过；FerriteCore 可选 |
| Lionfish-API | 3.1 | OK | Cataclysm 未装时为纯 API |
| Cataclysm 3.33 | 未安装 | — | 本地原 2.47MB 半成品已删除；完整 71.6MB 在云主机待同步，按决策不入默认 30fps 档 |

本地已装依赖：Architectury 13.0.12、Curios 9.5.1、Geckolib 4.9.6、YACL 3.8.2、FerriteCore 7.0.3、TerraBlender 4.1.0.8。

### ② 路径四：sfbridge Java 第一批（已编译打包进 jar）

- **自定义物品注册**（`sf.bridge.item.SFItems`）：`sfbridge:sf_herb` 草药、`sfbridge:sf_hop` 啤酒花，堆叠 64，加入原版 ingredients 创造标签页。
- **资源包配套**：`assets/sfbridge/models/item/` 两个 generated 模型（原版贴图占位：草药=dandelion、啤酒花=wheat_seeds）；`lang/zh_cn.json`、`lang/en_us.json` 语言条目。
- **任务计数框架**（`sf.bridge.quest.SfQuestCounter`）：玩家持久化数据 `sfbridge_counts` 子标签，`kill:<实体id>` / `pickup:<物品id>` 计数，支持 increment/get/reset。
- **服务端事件监听**（`sf.bridge.quest.QuestEvents`，挂 NeoForge 游戏总线）：击杀生物计数、拾取物品计数，仅服务端写数据。
- 编译：JDK21 + NeoForge 21.1.251 离线编译通过；jar 已备份旧版后覆盖到 `mods/`，结构/任务/成就校验通过。

### ③ 本轮未覆盖（路径四后续批次）

- 自定义实体（盗匪/山羊/孩子/蝙蝠等）：EntityType + 模型渲染 + AI 目标 + 生成 + 掉落，调试量最大。
- 射箭靶方块 + 投射命中事件计数（恢复 side.047 原设定）。
- 自定义结构（商队/木桥/水渠）与道路聚落 Feature。
- 两个自定义群系经 TerraBlender 注入主世界低权重。
- Boss 多阶段 + 专属掉落；NPC 排班/同伴缺口（招募门槛/升级树/复活祭坛）。
- 草药/啤酒花的自然采集途径（野生植物掉落/作物方块）：当前仅有保底合成配方（草药=小麦+蒲公英；啤酒花=小麦+木棍），已进 jar 与三存档。

### ④ 已定路线

- 支线 **C**：保留近似目标，Java 扩展落地后按 7.12 清单逐条恢复原设定。
- 同伴分工：MCA 关系/婚姻、Guard 守卫巡逻、Chested 宠物储物、Critters 友好生物；sfbridge 只补缺口。
- 群系低权重注入主世界，不替换原版群系。
- Cataclysm 入独立高画质/全功能档；30fps 裁剪档用 sfbridge 轻量 Boss。

### ⑤ 生效前提与待实测

- 重启客户端加载新 jar；进游戏后在创造标签页确认草药/啤酒花可见、语言显示中文。
- 计数框架需进游戏击杀/拾取后读玩家 NBT 验证；KubeJS 记分板 API 写法同样待日志确认。
- 新模组逐项加载后记录帧率，卡顿按 MCA → Guard → Critters → Chested/Friends&Foes 顺序回退。

## 7.15 启动阻断修复与资源包启用（2026-12-20）

### ① 启动致命根因（已隔离）

- latest.log 全部 FATAL 指向同一模组 `villageroverhaul 3.10.17.16` 的 mixin `VillagerModelVisibilityMixin`：注入 `VillagerModel` 渲染方法时描述符不匹配（期望 `(PoseStack, VertexConsumer, III, CallbackInfo)`，实际被转成 `(Object, Object, III, CallbackInfo)`），抛 `InvalidInjectionException → MixinApplyError → ModLoadingException`。
- 该异常发生在 UniversalModCore 派发 RegisterEvent 阶段，导致注册表初始化中断（"Failed to wait for future Registry initialization, 1 errors found"）并回滚到 VANILLA state；回滚连锁造成 friendsandfoes/critters/epicfight/irons_spellbooks/customnpcs 等大批实体 "no attributes"、epicfight/MTS 模型 loader 注册被阻断——这些均为连锁反应，非独立故障。
- 本地已是 1.21.1 NeoForge 最新版（3.10.17.16，2026-06-12），无可升版本；全量扫描无任何模组硬依赖 villageroverhaul。已将该 jar 移至 `mods-disabled/`（可恢复），mods 由 64 个降至 63 个。村民外观优化由原版渲染接管；Guard/MCA 村民体系不受影响。

### ② 外部资源包此前未启用（已启用）

- `options.txt` 原为 `resourcePacks:[]`，导致汉化 lang、贴图、自定义模型全部未生效。已改为 `resourcePacks:[file/shy-frontier-assets]`（备份 `options.txt.bak-rp-*`）。资源包内含 50+ 模组中文 lang、地形/任务书贴图与自定义模型。

### ③ sfbridge 物品资产双保险

- 原物品模型/语言仅在外部资源包，jar 内无 `assets/`。已把 `assets/sfbridge/models/item/sf_herb.json`、`sf_hop.json`、`lang/zh_cn.json`、`lang/en_us.json` 补入 jar；`build.sh` 同步增加内置资产复制段，避免下次全量重建丢失。
- 依赖在位复核：Architectury 13.0.12、Geckolib 4.9.6、YACL(v3) 3.8.2、Curios 9.5.1、Lionfish 3.1、FerriteCore 7.0.3、TerraBlender 4.1.0.8、irons_lib 2.1.1；Critters 三项 required 依赖齐备。

### ④ 待重启实测

- 隔离 villageroverhaul 后，注册事件应正常完成，连锁的实体属性/模型 loader 告警应随之消失。
- 进主菜单后核对：无 mixin/注册表 FATAL；创造标签页可见草药/啤酒花且中文显示；外部资源包加载后各模组中文正常。
- 若仍有报错，以新 latest.log 中首个非连锁 FATAL/Exception 为准继续定位。

### ⑥ 主界面/向导页英文修复（2026-12-20 二次排查）

启动后截图停在英文首次向导页（Narrator / Accessibility / Language / Continue）。两层根因：

1. **资源包条目格式错误未被加载**：`options.txt` 原写 `resourcePacks:[file/shy-frontier-assets]`，缺引号，不是合法 JSON 字符串数组，解析失败被忽略；ResourceManager 重载列表里也确实没有该外部包。已改为 `resourcePacks:["vanilla","mod_resources","file/shy-frontier-assets"]`（历史成功写法同此格式）。
2. **本地缺少原版中文语言包**：1.21.1 client jar 内仅含 `en_us.json`，无 `zh_cn.json`，assets index 停留在旧版 1.12，故 `lang:zh_cn` 无本地中文可回退。已从 Mojang assets（`resources.download.minecraft.net`，hash `de1ae476…`）拉取官方 1.21.1 `zh_cn.json`（8803 条），与资源包原有 232 条自定义词条合并为 9035 条写回 `assets/minecraft/lang/zh_cn.json`；原文件备份为 `zh_cn.json.bak-custom`。向导页标题/复述/辅助功能/语言/完成词条均已覆盖。资源包内 44 个 JSON 全部校验合法。

### ⑦ 模板池解析失败导致存档无法加载（2026-12-20 三次排查）

进存档弹窗「数据包出现错误，世界无法加载」。日志定位唯一阻断点：

- **根因**：11 个 `sf:worldgen/template_pool/*.json` 的 `single_pool_element` 缺少 1.21.1 必填的 `processors` 字段，反序列化报 `No key processors in MapLike[...]`，模板池注册表 11 个值未绑定，世界数据加载中断。
- **修复**：给每个元素补 `"processors": "minecraft:empty"`（原版内置空处理器列表），字段顺序 element_type/location/processors/projection。源数据包备份于 `backup-datapack-093203/`。
- **同步**：三存档副本（新的世界 / (1) / (2)）全量 rsync 覆盖；sfbridge jar 经 `build.sh` 全量重建后覆盖到 mods（272 项、4 class、200 JSON，内置 assets 双保险）。
- **交叉引用扫描 0 缺失**：11 structure → 11 start_pool → 11 NBT；3 structure_set → structure；3 个 has_structure biome tag 齐备。源 + 三存档各 200 JSON 全部合法。
- **非阻断项记录**：`villageroverhaul → MISSING` 仅为存档旧 mod 版本对比 WARN；irons_spellbooks `sit` 动画 Molang 缓动 `easeinoutsine` 不被 GeckoLib 4.9.6 识别，仅影响该生物坐下动画，不阻断加载。

### ⑧ 结构群系标签非法群系引用（2026-12-20 四次排查）

进世界后日志：`Couldn't load tag sf:has_structure/ancient_ruins as it is missing following references: minecraft:old_growth_taiga`。

- **根因**：`ancient_ruins` 标签引用了 `minecraft:old_growth_taiga`，该 ID 在 1.21.1 不存在（新版合并改名），标签加载失败，结构群系白名单整体失效。
- **核对**：以官方语言文件 68 个合法群系为白名单逐一比对，仅该项非法；`city`、`guzhong` 两标签全部合法。
- **修复**：替换为 1.21.1 合法的 `minecraft:old_growth_spruce_taiga`。源数据包备份于 `backup-datapack-tag-*`；三存档 rsync 同步；sfbridge jar 重建覆盖（272 项，非法旧名 0 处）。

### ⑨ 静态确认的两个遗留缺口

1. **结构集自然生成链路（2026-12-20 五次核验后已闭环，机制判断更正）**：早期曾判断"结构集未挂群系、需覆盖群系 JSON 或 Java 注入"。离线对照 1.21.1 代码与本地可正常生成的纯结构模组 irons_spellbooks（10 个结构集）后更正：**1.21.1 结构集注册后即自动参与主世界生成，结构→群系过滤靠 Structure JSON 自身的 `biomes` 标签完成，群系 JSON 不需要列 `structures`，也不需要 NeoForge 群系修饰符或 world preset 声明**（NeoForge 21.1.251 的 BiomeModifier 仅 carvers/features/spawns/spawn_costs，确无 add_structures，但本就不需要它）。全链路静态核验 0 断裂：3 结构集 → 11 结构 → 11 模板池 → 11 NBT；3 个 has_structure 群系标签引用全部合法；结构字段（type/step/terrain_adaptation/heightmap/start_height）与原版 village_plains 对齐；placement random_spread 参数合法、salt 唯一；jar 内置包与 file 数据包、三存档副本一致（11/3/11/11）。现实约束：结构只在新区块生成，已生成区块不回溯；运行中的旧进程需完全退出重开才会加载 09:52 重建后的新包。
2. **内存不足导致严重卡顿**：DH 提示 Insufficient memory；服务端单 tick 94165ms、247 ticks behind，watchdog 转储。当前分配 2GB，叠加 DH 远景与多模组，需在 30fps 档进一步裁剪或上调内存。

### ⑩ 本轮日志中确认无害的 ERROR

- IronsLib `Failed to handle Data response: HTTP connect timed out`：离线版本检查/数据拉取超时，不影响游戏。
- Immersive Railroading `We broke something: 1280`：车厢图标纹理加载，历史已知非阻断。
- MTSERROR（模型兼容/音频重置/roller2 解析）：载具模组历史已知告警。

### ⑪ 缺口1 遗迹生成链路离线核验明细（2026-12-20）

**参照基准**：本地 `irons_spellbooks-1.21.1-3.16.4.jar`（纯结构模组，10 个结构集可正常生成）。其结构集直接放在 `data/<ns>/worldgen/structure_set/`，无群系覆盖、无 preset 覆盖、无挂结构的 biome_modifier；群系过滤走 `tags/worldgen/biome/has_structure/<name>` 标签，与本包做法同构。

**核验结果（源数据包 / sfbridge jar / 三存档副本一致）**：

| 环节 | 数量 | 校验 |
| --- | --- | --- |
| structure_set | 3 | set.structures 引用的结构 ID 全部存在 |
| structure | 11 | start_pool 全部指向存在的模板池；枚举字段合法 |
| template_pool | 11 | element.location 指向的 NBT 全部存在且非空 |
| NBT 模板 | 11 | 5.6KB–38KB，无空文件 |
| has_structure 标签 | 3 | 引用群系全部在 64 个原版合法群系白名单内 |

- 结构字段对照原版 `village_plains.json`：`type=jigsaw`、`step=surface_structures`、`terrain_adaptation=beard_thin`、`project_start_to_heightmap=WORLD_SURFACE_WG`、`start_height.absolute=0`，取值均在合法枚举内。
- placement：ancient_ruins salt 410011 / spacing 34 / separation 12；city salt 410033 / 36 / 13；guzhong salt 410022 / 32 / 11；salt 无重复。
- 无残留 NeoForge 群系修饰符目录；KubeJS 6 个脚本均无 worldgen/structure/biome 注入逻辑。
- pack.mcmeta `pack_format=48`（1.21.1 数据包格式）。

**重启后验证步骤**：
1. 完全退出游戏（当前 09:42 启动的旧进程仍载入修复前资源，结构集注册表只在资源加载时读一次）。
2. 重新启动实例，进世界前先看日志无 `worldgen` / `tag` / `structure` ERROR。
3. 遗迹只在**新区块**生成：远离出生点跑图，或执行 `/locate structure sf:ancient_ruin`（另两组：`sf:city_wall_tower`、`sf:guzhong_hall`）定位。
4. 旧存档已生成的区块不会回溯补结构；若要干净验证遗迹生成，可新建一个测试世界。

**仍未闭环**：缺口2（2GB 内存 + DH 远景致单 tick 卡顿、watchdog 转储）未处理；自定义实体/Boss/同伴缺口属路径四 Java 后续批次。

### ⑫ 路径四 Java 批次 T1/T2 落地（2026-12-20）

**T1 两自定义群系 TerraBlender 低权重注入主世界**（对应原"两群系未注入"缺口）
- 新增 `sf.bridge.worldgen.SFBiomeRegion`：继承 TerraBlender `Region`，`RegionType.OVERWORLD`，权重 2（低权重，不挤占原版群系）。
- `addBiomes` 内用 `addBiomeSimilar` 把 `sf:sf_amber_forest` 挂到 `minecraft:forest` 参数点、`sf:sf_ancient_ruins` 挂到 `minecraft:plains`；我方群系未注册时静默跳过，不抛 NPE。
- 主类构造器 `Regions.register(sfbridge:overworld, new SFBiomeRegion())`；`neoforge.mods.toml` 声明 `terrablender` required / AFTER；build.sh classpath 纳入 mods 下 TerraBlender、GeckoLib jar。
- 启动日志实证：`Registered region sfbridge:overworld to index 1 for type OVERWORLD`（与 `minecraft:overworld` index 0 并列）。

**T2 射箭靶方块 + 命中计数**（支线 side.047）
- 新增 `sf.bridge.block.SFBlocks`：注册 `sfbridge:sf_archery_target` 方块及同名 BlockItem，加入原版「物品原料」创造标签页。
- 新增 `sf.bridge.quest.ArcheryEvents`：监听 `ProjectileImpactEvent`，命中方块为靶且发射者为玩家时，向玩家持久化 NBT 写 `archery:hit` 计数（复用 SfQuestCounter 框架）；事件不取消，箭矢行为不变。
- 资源：`blockstates/sf_archery_target.json`、`models/block/sf_archery_target.json`（cube_all 复用 `minecraft:block/hay_block` 纹理）、`models/item/sf_archery_target.json`、中英文 lang。
- 说明：JustQuests 原生目标类型不含「箭矢命中自定义方块」；`archery:hit` 计数写入玩家 NBT，任务侧对接（命令/记分板/后续扩展）留待 T5 批次。

**本轮启动验证（latest.log）**：mod 清单含 `sfbridge` 1.3.0；资源重载列表含 `mod/sfbridge` 与 `file/shy-frontier-assets`；无 sfbridge 自身 ERROR/Exception/缺失模型贴图；后段报错均为历史已知无害项（IronsLib 联网超时、GeckoLib `sit` 动画、MTS 模型/音频、IR 物品模型、ModernFix 线程 WARN、SSL 证书）。

**T5-a Cataclysm（L_Ender's Cataclysm 1.21.1-3.33）Boss 本地各档装载**（口径更新：推翻早期"Cataclysm 只留高画质档、2GB 不装"旧决策；新口径——Boss 本地各档也装，所有档玩法一致，仅画面/渲染距离/光影/粒子/云不同；Boss 复用 Cataclysm 现成多阶段实体，不自造 sfbridge Boss）
- 产物：`mods/cataclysm-1.21.1-3.33.jar`，73,375,667 字节，sha1 `f0310277167c82fd16a5c2bab220b5c5c262f133`，zip 完好（4236 条目，`neoforge.mods.toml`/`cataclysm.mixins.json`/`accesstransformer.cfg` 齐全）。
- 传输：云主机内网无公网出口、对外端口均为平台代理无可挂静态目录；经框架文件通道（FileBatchUpload）上传后由本地 curl 下载，下载后 sha1/字节/zip 三项复核一致。
- 必填依赖（toml 解析）：neoforge `[21.1.0,)`（本地 21.1.251 ✓）、minecraft `1.21.1` ✓、curios `[9.2.2+1.21.1,)`（本地 9.5.1 ✓）、lionfishapi `3.1` ✓；无 GeckoLib/Architectury 必填。
- 启动日志实证：`Found mod file cataclysm-1.21.1-3.33.jar`、清单 `L_Ender's Cataclysm 1.21.1 3.33 (cataclysm)`；资源重载列表含 `mod/cataclysm`、`mod/lionfishapi`、`mod/curios`；实体声音事件 `cataclysm:lacerton_hurt/death` 已注册；无缺失依赖/版本范围不符/重复 modId/注册失败。
- 已知无害告警：`cataclysm.refmap.json` 读不到（开发环境类 refmap WARN，同 TerraBlender/BOP）；少量 `cataclysm:*` 音效 Missing sound WARN（音效文件未打包/被资源包裁剪，非致命）。
- 待世界内实测：Boss 召唤祭坛/原生刷怪规则、2GB 内存档进世界后的显存/堆压力；启动期主菜单阶段进程稳定、无新 crash-report、无 OOM。

**仍未闭环**：Cataclysm 世界内召唤与性能实测；同伴跟随/战斗实体、复活祭坛方块与复活实体实体化；同伴等级/声望档位的游戏内可见反馈；Bandit 白天差异化 AI；T3 结构在已生成旧区块不回溯（需新开世界/未探索区块）。

---

## 2026-12-20 批次：T3 三离散结构 + T4 山羊挂表 + T5-b 同伴/排班桥接 + FF 5.0.9 替换

### T3 商队驿站 / 木桥 / 水渠（纯代码生成，无 NBT 模板）
- 公共地表判定 `worldgen/SFGenGround.isReplaceableGround`（可替换：grass/dirt/coarse_dirt/gravel/sand/red_sand/podzol/moss）。
- `SFCaravanStationFeature`：5×5 营地，整平 coarse dirt、中央营火、四角原木柱+羊毛顶、四边 oak 围栏、两侧木桶货箱、北侧羊毛遮阳篷。
- `SFWoodBridgeFeature`：轴向 10–14 格、宽 3；地面段铺橡木木板，跨水段圆石桥墩+抬高桥面，两侧原木护栏。
- `SFWaterChannelFeature`：轴向 12–16 格、宽 3；中沟圆石渠底蓄静态水，两侧石砖渠壁。
- `SFFeatures` 注册 `caravan_station / wood_bridge / water_channel`（NoneFeatureConfiguration）；数据包配 3 个 configured_feature + 3 个 placed_feature（rarity_filter chance 16/12/14 + heightmap WORLD_SURFACE），挂两群系 features 第 9 层（vegetation）。

### T4 山羊（复用原版，显式挂群系 spawners）
- `sf_amber_forest` creature：sheep/pig/chicken/cow/fox/**goat**/sfbridge:child；`sf_ancient_ruins` creature：wolf/rabbit/**goat**/sfbridge:child；两群系 monster 均含 `sfbridge:bandit`。goat weight 4、minCount 1、maxCount 2。

### T5-b NPC 昼夜排班 + 同伴招募/声望/等级桥接（骨架）
- `SfQuestCounter` 扩展 `setInt / getString / setString`（root 写回需 `data.put(ROOT, root)`）。
- `CompanionBridge`（游戏总线）：`PlayerInteractEvent.EntityInteract` 交互村民或 ChildEntity 时，读声望记分板合计 `sf_rep_village + sf_rep_town`；未招募且合计 ≥5 写 `companion:recruited=1 / companion:level=1 / companion:type=实体id`；已招募按档位升级（≥10 级2、≥20 级3）。复活状态位 `companion:revive_ready` 预留，本轮不做复活实体。
- `ChildEntity` tick 内按 `level.getDayTime()%24000` 判定夜晚（12000–23999），夜晚 `getNavigation().stop()` 静止（nightResting 防重复停路），白天恢复游荡；Bandit AI 未改（受原版/群系刷怪规则控制）。
- 数据包 `functions/init_objectives.mcfunction`：建 dummy objective `sf_rep_village / sf_rep_town / sf_gold`，挂 `tags/functions/load.json`，避免任务奖励命令 add 时目标不存在报错。

### T70 Friends&Foes 5.0.8 → 5.0.9 替换
- 本地旧包 `friendsandfoes-neoforge-5.0.8+mc1.21.1.jar`（5,294,990 字节）备份至 `mods-disabled/*.jar.bak`（.bak 后缀不被 NeoForge 加载，可回滚）。
- 新包 `friendsandfoes-neoforge-5.0.9+mc1.21.1.jar`，5,294,996 字节，sha1 `5d032f0155db118134406ce3cd9ba065b3d8edac`，zip 完好 1547 条目；toml 依赖 neoforge `*` / minecraft `[1.21,)` / yacl `*`（本地 yacl 3.8.2 ✓，MC 1.21.1 ✓），无新增依赖。

### 启动核验（latest.log）
- mod 清单同时识别 `Friends&Foes 5.0.9 (friendsandfoes)`、`L_Ender's Cataclysm 1.21.1 3.33 (cataclysm)`、`SkyFrontier Bridge 1.3.0 (sfbridge)`；资源重载列表含 `mod/friendsandfoes`、`mod/cataclysm`、`mod/sfbridge`、`file/shy-frontier-assets`。
- jar 内复核：三结构 configured/placed feature 齐全、`init_objectives.mcfunction` 在、两群系 creature 含 goat、class 含 CompanionBridge/SFGenGround/三 Feature/ChildEntity/BanditEntity；三存档（新的世界 / (1) / (2)）数据包 rsync 一致（goat、3 结构 feature、function 均在位）。
- 无 sfbridge 致命 ERROR / 缺失依赖 / 重复 modId / 注册表失败；剩余告警均为历史已知无害项（FF/Cataclysm refmap WARN、SSL 联网、GeckoLib sit、MTS 模型音频、IR 物品模型、ModernFix 线程 WARN、Iris 版本检查）。
- 注意：结构/刷怪只在新开世界或未探索区块生成，旧区块不回溯。

### 收尾一致性复核（2026-12-20 12:12）
- 源数据包 `datapacks/shy-frontier-data/data/` 与三存档 `diff -rq` **0 差异**；20 个源码 java ↔ jar 内 20 个 class，一一对应；jar 内 273 个数据包条目。
- `verify_install_jar.py` 复核通过：结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9。
- 实体注册名与群系引用一致：`sfbridge:bandit`（MONSTER）、`sfbridge:child`（CREATURE），两群系各引用 1 次；无实体注册失败日志。
- 加载目录复核：`cataclysm-1.21.1-3.33.jar`、`friendsandfoes-neoforge-5.0.9+mc1.21.1.jar`、`sfbridge-1.3.0-neoforge-1.21.1.jar` 各一份，无 villageroverhaul 残留、无重复 modId；本轮（12-20）无新 crash-report。
- 历史备份整理：14 个 `sfbridge-old-*.jar.bak` 从 `mods/` 归拢到 `mods-disabled/sfbridge-backups/`（移动保留，未删除，可回滚）；`mods/` 内 .bak 残留 0；`install_jar.sh` 后续新建备份仍写入 `mods/`，脚本行为未改。
- 本轮日志无 sfbridge/FF/Cataclysm 致命 ERROR；剩余 Missing sound（Cataclysm 音效裁剪、goat_horn、epicfight/irons spellbooks 空音效）、crittersandcompanions mixin WARN、MTS 音频重置均为已知无害项。

---

## 2026-12-20 批次二：同伴跟随实体化 + Bandit 昼夜 AI + 射箭记分板双通道

### 同伴跟随实体化（ChildEntity）
- 实体持久化数据新增 `sf_owner`（主人 UUID）、`sf_companion_level`（等级 1–3）；瞬态缓存玩家引用，重进世界后按 UUID 经 `ServerLevel.getPlayers` 恢复。
- 内部 `FollowCompanionGoal`：距主人 ≤8 格停留并面向主人；8–20 格导航跟随；>20 格直接传送至主人附近；夜晚原地休息不跟随。等级映射速度：1 级 0.55 / 2 级 0.70 / 3 级 0.85。同伴被动不攻击，无攻击目标。
- `CompanionBridge` 改造：招募时若交互对象为 ChildEntity，`setCompanion(player, 1)` 绑定实体；升级时同步 `setCompanion(player, targetLevel)`；招募/升级均通过 `displayClientMessage(..., true)` 发 actionbar 反馈。村民分支仅写玩家 NBT，不实体化跟随。

### Bandit 昼夜差异化 AI
- 目标选择器：`HurtByTargetGoal`（全天受击反击）+ 内部 `NightAttackPlayerGoal`（继承 `NearestAttackableTargetGoal<Player>`，`canUse` 先判夜晚 12000–23999 再 `super.canUse()`）。白天退回巡逻游荡、不主动寻敌，夜晚主动追击玩家。

### 射箭命中记分板双通道
- `ArcheryEvents` 命中靶后除 NBT `archery:hit` 外，同步累加 dummy 记分板 `sf_archery_hits`（objective 不存在时跳过，不报错）。
- `init_objectives.mcfunction` 补建 `scoreboard objectives add sf_archery_hits dummy`。

### 构建与核验
- 编译：20 个源码 java ↔ jar 22 个 class（含 `ChildEntity$FollowCompanionGoal`、`BanditEntity$NightAttackPlayerGoal` 两个内部 Goal）；`verify_install_jar.py` 通过：结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9。
- 三存档 `diff -rq` 0 差异；jar 内 init_objectives 含 `sf_archery_hits`。
- 启动日志：sfbridge 1.3.0 加载、TerraBlender region 注册、资源重载列表含 `mod/sfbridge`；无 NoClassDef/NoSuchMethod/链接异常、无缺失依赖/重复 modId/注册失败；无 12-20 新崩溃报告。
- 备份：本轮新增 1 个 `.bak` 归拢至 `mods-disabled/sfbridge-backups/`（合计 15）；加载目录 sfbridge/Cataclysm/FF 各一份。

### 仍未闭环（需世界内实测或后续批次）
- 跟随/昼夜/招募反馈为启动期类加载核验通过；实体 AI 实际跟随、距离传送、昼夜切换、actionbar 显示需进世界实测（新开世界/未探索区块刷出 child/bandit）。
- 复活祭坛方块与复活实体实体化；同伴协助战斗（当前被动）；Bandit 白天巡逻路径细化；射箭记分板目标对接 JustQuests（原生无记分板目标类型）。

---

## 2026-12-20 批次三：修复「新建世界即退出」——mod 总线挂载缺失导致实体/Feature 未注册

### 崩溃现象与直接报错
- 点击「创建新世界」进入 `CreateWorldScreen.openFresh` → `WorldLoader.loadLayer` → `RegistryDataLoader.load`，抛 `IllegalStateException: Failed to load registries due to above errors`，游戏退出。
- 群系 `spawners` 报 `Unknown registry key ... entity_type: sfbridge:child`、`sfbridge:bandit`（各两次）。
- `configured_feature` 冻结时 `Unbound values in registry configured_feature: [sf:sf_road, sf:sf_caravan_station, sf:sf_wood_bridge, sf:sf_water_channel]`；逐条解析失败，`Caused by: Unknown registry key ... worldgen/feature: sfbridge:road / caravan_station / wood_bridge / water_channel`。

### 根因（已实证）
- `@Mod` 主类 `SFBridge` 的五个 mod-bus `@SubscribeEvent` 处理器（`onRegister` / `onAttributes` / `onPlacements` / `onRegisterRenderers` / `onCreativeTab`）**未挂载到 mod 总线**。
- 运行时 FML 为 `net.neoforged.fml`（fancymodloader 4.0.44）：实例化 @Mod 主类后，`AutomaticEventSubscriber.inject` 只扫描标注 `@EventBusSubscriber` 的类并注册；主类实例**不会**被自动注册到 mod bus。原构造器只把 `QuestEvents/ArcheryEvents/CompanionBridge` 三个事件类注册到游戏总线 `NeoForge.EVENT_BUS`，mod-bus 处理器从未派发。
- 后果：实体类型、Feature、物品、方块、实体属性、放置规则、客户端渲染器均未进入注册表；注册代码、ID、JSON 引用、编译与 API 签名此前均核对通过，故问题只在「进世界冻结注册表」时暴露（主菜单阶段不触发）。

### 修复
- 主类加 `@EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.MOD)`（顶层独立类 `net.neoforged.fml.common.EventBusSubscriber`，非 `@Mod` 嵌套）；五个处理器由实例方法改为 **static**（FML 自动订阅仅接受静态方法，非静态会抛 `IllegalArgumentException`）。
- 总线归属由 FML 按事件类型是否实现 `IModBusEvent` 自动判定：`RegisterEvent` / `EntityAttributeCreationEvent` / `RegisterSpawnPlacementsEvent` / `EntityRenderersEvent.RegisterRenderers` / `BuildCreativeModeTabContentsEvent` 均已核实实现 `IModBusEvent`，自动进入 mod bus；`bus` 字段在新版已被标记 deprecated（实际不参与分总线）。
- 构造器保持无参：TerraBlender 群系 region 注册与游戏总线三事件类注册不变。

### 核验（启动器 MCP，日志通道）
- 启动日志出现 `[SFBridge] mod 总线 RegisterEvent 派发：注册物品/方块/实体/Feature`；`sfbridge:sf_herb`、`sfbridge:sf_archery_target` 模型被 ModelManager 正常解析（物品/方块注册生效，仅缺贴图纹理）。
- 注册表加载阶段无 `Unknown registry key` / `Unbound values` / `IllegalStateException` / `NoClassDef` / `NoSuchMethod`；无实体/Feature 注册失败；进程稳定，无 12-20 新崩溃报告。
- 编译 `verify_install_jar.py` 通过：结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9；旧 jar 备份归拢至 `mods-disabled/sfbridge-backups/`。

### 遗留 / 已知无害
- `onRegister` 随 `RegisterEvent` 多次派发，每次全量重注册同一批注册表键（注册表同键覆盖、无副作用）；后续可按 `event.getRegistryKey()` 分类型注册以精简调用。
- 实体 AI 实际跟随/昼夜/刷怪、自定义实体渲染器、结构与 Feature 在新区块的实际放置，仍需进世界实测（旧区块不回溯生成）。
- 物品/靶方块 `Missing textures` 为资源素材缺口，非注册问题；GeckoLib `sit` 动画 easeinoutsine、IR/装饰模组模型缺失、SSL/Version Check 联网告警为历史已知无害项。

---

## 批次四：主菜单启动后自行退出（macOS 全屏）排查与对照

### 现象
- 实例窗口以全屏打开，主菜单资源重载完成后约 20 秒自行 `Stopping!` 退出；关闭阶段报 `Shutdown failure! ConcurrentModificationException`（`TextureManager.close` 遍历纹理 map）。
- 启动器日志记进程退出 **exit status 0**（正常退出路径，Main.main:236 → destroy → close），非被信号杀死。

### 排除项（日志实证）
- 无 `OutOfMemoryError` / heap space；磁盘余量充足；2GB 堆未抛 OOM。
- 无 `Unknown registry key` / `Unbound values` / `IllegalStateException` / 注册表加载失败（批次三问题已修复，本次主菜单阶段未触发）。
- 无世界加载 / quickPlay 连档记录；启动器侧无主动 stop/kill 指令；sfbridge 源码无 `System.exit` / `shouldClose` 调用。
- 退出阶段的 `ConcurrentModificationException` 是关闭时后台资源重载线程仍在改纹理 map 的**次生**异常，不是退出原因。

### 根因（对照实验实证）
- 对照变量：仅把 `options.txt` 的 `fullscreen:true` 改为 `fullscreen:false`（备份 `options.txt.bak-fullscreen-154836`），其余配置、jar、数据包不变。
- 全屏状态：重载完约 20 秒自行 Stopping；窗口化状态：启动耗时 69.9s 后稳定留在主菜单，观察 2 分以上无 Stopping、无错误，进程存活（PID 11736）。
- 结论：**退出与 macOS 独占全屏（fullscreen Space）初始化有关**——窗口以全屏启动，GLFW 在进入/重入全屏 Space 时窗口上下文出问题，poll 到 windowShouldClose，主线程走正常退出路径。

### 处理
- 保留窗口化设置（`fullscreen:false`）；如需全屏，进入主菜单后再按 F11 切换，避开启动期全屏初始化。
- 启动参数初始窗口 854×480（`--width/--height`）；启动器 `maximize_window:false`。

---

## 批次五：实体战利品表挂载 + 复活祭坛闭环骨架

### 实体掉落表（bandit / child）
- 历史遗留：两个实体在数据包内已有掉落表 JSON，但 Java 实体未把表指过去，死亡不掉落。
- API 约束（反编译 NeoForge 21.1.251 client jar 核实）：`EntityType.Builder` 无 `lootTable` 方法；`Mob.getLootTable()` 为 **final 不可重写**；`Mob` 内部实例字段 `lootTable` 为 null 时回退 `getDefaultLootTable()`，而 `protected ResourceKey<LootTable> getDefaultLootTable()` 非 final、可重写。
- 落地：`BanditEntity` / `ChildEntity` 各重写 `getDefaultLootTable()`，返回 `ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation(sfbridge, "entities/<id>"))`。
- 掉落：bandit 腐肉 1-2 / 铁锭 1-2（0.35）/ sf_herb（0.25）；child 小麦 1-3 / 蒲公英（0.3）。

### 复活祭坛（sfbridge:revive_altar）闭环骨架
- 注册：`SFBlocks` 新增 `revive_altar` 方块 + 同键 BlockItem，加入创造栏「原料」标签页。
- 死亡写状态：新增 `ReviveAltarEvents`（游戏总线）监听 `LivingDeathEvent`；倒下的同伴 ChildEntity 若已绑定主人，向主人玩家 NBT 写 `companion:revive_ready=1`，保留 `companion:recruited / level / type`；主人离线时跳过，不写。
- 右键复活：监听 `PlayerInteractEvent.RightClickBlock`；服务端判定方块为祭坛后，校验 `recruited==1` 且 `revive_ready==1`，取原等级，在祭坛上方 `EntityType.spawn(ServerLevel, BlockPos, MobSpawnType.MOB_SUMMONED)` 重新生成 ChildEntity，`setCompanion(player, level)` 绑定主人与等级，清 `revive_ready=0`；上方空间不足时提示且不生成。
- 资源：`blockstates/revive_altar.json`、`models/block|item/revive_altar.json`（占位贴图 `minecraft:block/quartz_block`），中英语言条目已补；jar 内置 data/assets 双保险。
- 校验：编译仅两条历史已知 deprecated 警告；install `verify_install_jar.py` 通过（结构 11 / 池 11 / 集合 3 / 群系 2 / 任务 98 / 成就 9）；javap 复核 `onCompanionDeath / onRightClickAltar / getOwnerUuid / setCompanion / REVIVE_ALTAR_*` 均在位。

### 本轮未闭环 / 待实测
- 复活实体归属校验、复活消耗（道具 / 声望）、场地条件判定未做；复活位置与上方实体遮挡需进世界实测调整。
- 同伴仍为被动跟随，不协助战斗；Bandit 白天巡逻路径未细化。
- 射箭命中记分板对接 JustQuests：原生无记分板目标类型，离线受限。
- 物品 / 靶 / 祭坛专属贴图素材缺口（离线无素材源，当前复用原版贴图占位）；自定义实体渲染器仍为原版占位模型。
- 2GB 堆 + DH 远景单 tick 卡顿 / watchdog 转储尚未做配置裁剪或加内存。

### 内存分配调整（2GB → 4GB）
- 日志实证：DH 聊天提示 `Low memory detected. Stuttering or low FPS may occur. Please increase Minecraft's available memory to 4 GB or more.`；MTS 资源重载时 `Detected 2048MB of memory free`。
- `axolotl_config.json` 的 `launch_overrides.memory.maximum` 由 2048 改为 4096（单位 MB，机器 32GB）；旧配置备份 `axolotl_config.json.bak-mem-<HHMMSS>`；JSON 合法性已校验。
- DH 的 `maxGenerationRequestDistance / maxSyncOnLoadRequestDistance`（1024）与 `realTimeUpdateRadiusInChunks`（64 区块）暂未裁剪，属画质档权衡，留待实测后决定。

### onRegister 按注册表类型精简分派
- 原实现：RegisterEvent 对每个 registry 各派发一次，每次全量重注册同一批键（同键覆盖、无副作用）。
- 重构：`onRegister` 读 `event.getRegistryKey()`，分派到 ITEM / BLOCK / ENTITY_TYPE / FEATURE；各入口拆为 `registerItems / registerBlocks / registerEntities / registerFeatures`，只在匹配类型时注册。
- 校验：编译仅两条已知 deprecated 警告；install `verify` 通过；javap 复核新方法名与实体类型字段在位，旧 `register(` 调用无残留。

### Bandit 白天巡逻 AI 细化
- 定位不变：白天不主动寻敌，被攻击后全天反击；夜晚主动追击。
- 新增 goal：`LookAtPlayerGoal`（注视 8 格内路过玩家，白天警戒感）、`RandomLookAroundGoal`（空闲环顾）；保留近战、游荡、受击反击、夜晚追击目标。
- 校验：编译通过、install `verify` 通过；javap 常量池复核五个 goal 类引用在位。

### 支线任务目标接线（7 条明确项）
- 已把原生类型支持、映射无歧义的支线目标从原版占位改到自定义实体/物品，存档副本与 jar 内置 data 已同步：
  - side.001 寻找走失的山羊 → interact_entity `minecraft:goat`
  - side.022 寻找迷路的孩子 → interact_entity `sfbridge:child`
  - side.034 沼泽采药 → collect_item `sfbridge:sf_herb` ×5
  - side.011 清剿盗匪营地 → kill_mob `sfbridge:bandit` ×6
  - side.039 驱逐遗迹盗匪 → kill_mob `sfbridge:bandit` ×4
  - side.032 采集啤酒花 → collect_item `sfbridge:sf_hop` ×8
  - side.021 修缮木桥 → place_block `minecraft:oak_planks`
- 数据包源备份 `datapacks/shy-frontier-data.bak-quests-<HHMMSS>`；改后三存档（新的世界 / (1) / (2)）rsync 同步，存档 (3) 走 jar 内置；install `verify` 通过（任务 98）。

### 仍受限 / 待决策的支线
- side.047 射箭比赛：JustQuests 原生无记分板目标类型，无法直接接射箭命中计数 `archery:hit`，暂保留 kill_mob skeleton。
- side.016 / 035 侦察据点 / 商队护送：驿站为代码生成 Feature，未注册 worldgen structure，`find_structure` 探测不到；需把驿站补成可探测结构，或改任务类型，属玩法+世界生成决策。
- side.037 修筑水渠：水流放置原生 `place_block` 判定不稳，暂保留 water_bucket。
- side.018 洞穴除蝠：已对齐原版蝙蝠，无需改。
- 禁用 advanced 13 条复核结论：10 条 `sfq:talk_npc` 在正式包里**已被原生 `justquests:interact_entity`（标签 `#minecraft:villagers`）等价覆盖**，禁用目录只是旧 sfq 原型残留，无需启用、无需写扩展。剩 3 条 `sfq:escort`（main.07 / side.006 / side.035）护送任务原生无类型，正式版以 `find_structure` 村庄过渡；真正实现护送需写 sfq 自定义目标（JustQuests 0.7.4 暴露 `QuestObjective.register(typeId, MapCodec)` 扩展点），但要对接事件计数并进世界实测，离线单轮风险高，未动。

## 批次六：实体模型 / 护主与祭坛细化 / 野生采集 / 结构可探测条目 / Boss 骨架（2026-12-21）

### GeckoLib 实体模型接入（bandit / child）
- 实体类 `implements GeoEntity`：`AnimatableInstanceCache`、`registerControllers`、`getAnimatableInstanceCache`；模型类 `DefaultedEntityGeoModel`、渲染器 `GeoEntityRenderer`；`SFRenderers` 绑定 `::new`。
- 资源入 jar：`assets/sfbridge/{geo,textures,animations}/entity/{bandit,child}`，geo 为 7 骨骼 6 方块低模，贴图 64×64，anim 为最小 idle（loop、空 bones）。

### 同伴护主战斗 AI（ChildEntity）
- 目标谓词 `HOSTILE_TARGET` 仅判定原版 `Monster` 且存活；`HurtByTargetGoal` + 内部 `GuardOwnerTargetGoal`。
- 等级递进：1 级仅受击反击；2 级反击主人最近攻击者（`owner.getLastHurtByMob()`，谓词复核）；3 级主动搜寻主人附近 12 格内怪物。夜晚（dayTime%24000 ≥12000）不接战；野生无主人不接战；`MeleeAttackGoal`；child 属性 `ATTACK_DAMAGE 2.0`。

### 复活祭坛消耗与归属（ReviveAltarEvents）
- 归属校验：`companion:recruited==1`、`revive_ready==1`；场地校验：祭坛上方两格为空气。
- 消耗档位：1 级 2 草药；2 级 2 草药 + 2 啤酒花；3 级 3 草药 + 3 啤酒花。背包遍历 `getContainerSize/getItem/is/removeItem` 扣减，不足时 actionbar 提示缺什么并中止；通过后 spawn、`setCompanion(player, level)`、清 `revive_ready`。

### 野生采集植物（sf_herb_plant / sf_hop_plant）
- `SFPlantBlock extends BushBlock`：`Supplier<Item>` 延迟取值规避方块先于物品注册的空引用；覆写 `getDrops` 内置掉落、`mayPlaceOn` 限松软地表；补 `codec()` 与 `CODEC`。
- 两个 `configured_feature`（simple_block + state provider）+ 两个 `placed_feature`（rarity_filter + WORLD_SURFACE）挂两自定义群系第 9 层；配套 blockstates、cross 方块模型、手持 item 模型、中英语言条目。

### 驿站 / 木桥 / 水渠可探测结构条目（#97 折中落地）
- 三份 structure json：`type minecraft:jigsaw`、`start_pool minecraft:empty`、`biomes #sf:has_structure/<id>`、`project_start_to_heightmap WORLD_SURFACE_WG`、step `surface_structures`；一份 `structure_set`（`random_spread`，spacing 30 / separation 10）；三份 `has_structure` tag（两自定义群系 + plains/forest/taiga/meadow/savanna/river/beach）。
- 折中口径：空起步池不放置实体方块，营地 / 木桥 / 水渠仍由对应代码 Feature（SFCaravanStationFeature / SFWoodBridgeFeature / SFWaterChannelFeature）散布；`/locate structure` 可识别条目，但返回的结构种子位置与 Feature 实际落点不一定重合。
- verify 基线更新：结构 14 / 池 11 / 集合 4 / 群系 2 / 任务 98 / 成就 9。

### Bandit 巡逻细化 + 水渠挡水收尾
- `PatrolGoal`：首次激活位置为锚点 home，半径 8 格内游走，超 16 格回家；冷却 60–120 tick；有攻击目标时让位给近战目标。
- 水渠：两侧渠壁在地表层石砖之上再叠一格挡水沿，中沟静态水夹在渠槽内，避免向两侧漫出。

### Boss 多阶段骨架（sfbridge:ruin_guardian，sfbridge 轻量自定义，不依赖 Cataclysm）
- 独立 MONSTER 实体：1.4×2.6，120 血 / 6 攻 / 4 甲 / 20 跟随；GeoEntity 简化 geo 低模（7 骨骼 6 方块）+ 石灰色贴图 + idle anim。
- 专属掉落表 `data/sfbridge/loot_tables/entities/ruin_guardian.json`：铁锭保底 2–4，铁块 30%，草药 / 啤酒花各 50%；两群系 monster 权重 1（稀有）。
- 三阶段按血量比例，只升不降：阶段 1（100%–60%）近战追击；阶段 2（≤60%）周期召唤 bandit（场上上限 3，冷却 200t）；阶段 3（≤30%）周期对 4 格内玩家造成 4 点范围伤害（冷却 100t）。阶段切换向 16 格内玩家 actionbar 播报。
- 注册链路：ENTITY_TYPE / 属性 / 地面放置；GuardianModel + GuardianRenderer 绑定；中英语言条目。击杀经通用 `QuestEvents` 写入 `kill:sfbridge:ruin_guardian` 计数。编译 verify 通过，jar 内 anim/geo/贴图/掉落表/class 抽查在位。

### 仍待世界内实测（离线不可闭环）
- geo 模型 UV 对齐与 idle 姿态；植物方块世界内十字模型 / 手持贴图；护主 AI 接战距离与昼夜切换；祭坛扣减与复活实体绑定；新植物 / 结构 / Boss 在新区块生成（旧区块不回溯）。
- Boss 数值（血量 / 攻击 / 召唤间隔 / AOE 半径与伤害）为离线骨架，进游戏调；Boss 击败解锁成就 / 区域需后续任务链对接（JustQuests 记分板目标对接受限，见支线受限条目）。
- #97 空池折中：locate 位置与 Feature 落点不重合；若需严格按实体结构定位，后续写 Java `Structure` 子类（`findGenerationPoint` / `type()` + 起步 piece）并注册 `Registries.STRUCTURE` 与 `STRUCTURE_TYPE` codec。

### 附：Cataclysm 现状更正（原 4.2「半成品未落地」结论已过时）
- `mods/cataclysm-1.21.1-3.33.jar` 实为完整包：73.3MB、4236 文件、`neoforge.mods.toml` 在位，`unzip -t` 无错误；`lionfishapi-3.1.jar` 在位。
- 旧日志确认 Cataclysm 已被资源管理器加载（`mod/cataclysm`），仅声音缺失、配方分类、方块标签等无害 WARN，未见致命报错。
- 定位：Cataclysm 自带多阶段 Boss 与 sfbridge `ruin_guardian` 并存（不同实体，不冲突）；sfbridge 骨架为不依赖 Cataclysm 的兜底实现。其 73MB 资源与大型 Boss 实体渲染对 8GB / 30fps 档的负载需进世界实测，离线不做卸载决策。
