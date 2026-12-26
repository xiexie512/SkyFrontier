# SkyFrontier 本地落地记录：A1 不规则方块 + M3 破损评估 + 11.12 黏合

> 环境：MacBook Air（macOS，完全访问模式），NeoForge **21.1.251**，JDK 21（启动器自带 mojang runtime delta）
> 工程：`~/Doubao/chats/2026-12-19/new-chat-7/sf-mod`
> 时间：2026-12-25

## 1. 本轮做了什么

| 项 | 状态 | 说明 |
|---|---|---|
| 本地编译链补齐 Sable / 航空学 API | 完成 | 新增 `sf-mod/libs/`，放入 `sable-neoforge-1.21.1-2.0.7.jar`、`create-aeronautics-bundled-1.21.1-1.3.3.jar`，`build.sh` 自动并入 classpath |
| A1 不规则方块骨架并入正式模组 | 完成 | 包 `sf.bridge.irregular`，含形状生成、方块实体、Sable 三接口 |
| M3 破损评估器 | 完成 | 包 `sf.bridge.physics.damage`，17 项自检全过 |
| 11.12 黏合重算 | 完成 | 包 `sf.bridge.physics.bond` |
| 11.8 小数材料数据组件 | 完成 | `sfbridge:fragment_material`，codec + stream codec 均可编译 |
| 资源与标签 | 完成 | 方块状态（fracture 0..4）、模型、中英文名、`mineable/pickaxe` |
| 打包与安装 | 完成 | `sfbridge-1.3.0-neoforge-1.21.1.jar` → 实例 `mods/`，旧 jar 备份为 `sfbridge-old-185809.jar.bak` |

## 2. 云端遗留的两个「编译噪音」已定性

上一轮在云主机用**纯原版 srg jar** 拼 classpath，报出两处看似代码错误的问题，本轮在本地真机环境逐一验证，结论是**环境假象，不是代码错误**：

1. `BlockEntityType$BlockEntitySupplier has private access`
   本地 `neoforge-21.1.251-client.jar` 内该类被 NeoForge 补丁为 `public interface`（已 `javap` 确认）。classpath 里 NeoForge jar 排在原版 jar 之前，因此 `BlockEntityType.Builder.of(IrregularBlockEntity::new, block...)` **正常编译通过**。
2. `CreativeModeTab.builder()` 解析不到
   本工程沿用「`RegisterEvent` + 静态字段 + `BuildCreativeModeTabContentsEvent`」的写法，本来就不调用 `CreativeModeTab.builder()`，该问题在本地不出现。

因此云端 README 2.2 节标注的「需真机首编确认」两处，**已在本地关闭**。

## 3. 代码结构（新增部分）

```
src/sf/bridge/
├─ irregular/
│  ├─ IrregularShape.java        2×2×2 八格内缩 + 破损削格，位置散列保证同块同形
│  ├─ IrregularBlockBase.java    破损等级属性 + 形状/碰撞 + Sable 三接口 + BE 工厂
│  ├─ IrregularRockBlock.java    普通岩石（硬度 3.2）
│  ├─ ReinforcedRockBlock.java   加固岩（硬度 6.0，抗爆 12）
│  └─ IrregularBlockEntity.java  保存 ShapeSeed / Material
├─ physics/
│  ├─ IrregularBlockProps.java   硬度表、密度、破损质量折减
│  ├─ MassDelegate.java          质量 = 密度 × 体积 × 折减，上限 20 t
│  ├─ damage/                    FractureLevel / HitContext / DamageInput / DamageResult / DamageEvaluator
│  └─ bond/                      BinderType / BondFragment / BondResult / BondEvaluator
└─ item/
   ├─ FragmentMaterial.java      小数材料组件（amount / hardness / fracture）
   └─ SFDataComponents.java      注册 sfbridge:fragment_material
```

注册沿用工程惯例：`SFBridge.onRegister` 按注册表类型分派，新增 `BLOCK_ENTITY_TYPE` 与 `DATA_COMPONENT_TYPE` 两个分支；方块与物品仍由 `SFBlocks` 用 `event.register(...)` 注册。

## 4. 数值口径（与提示词 11.7 / 11.8 / 11.12 对齐）

**破损评估**

```
impact = 0.15 + 水平速度×0.04 + 下落速度×0.06 + (手持硬度 − 有效方块硬度)×0.12 + 准星偏移×0.10
       + √(0.5·m·v² / 4000) × 0.10
impact ×= (1 + 脆性×0.25) × (1 − 韧性×0.20)
impact ×= 工具匹配 ? 1.0 : 0.72
impact ×= 硬度够 ? 1.0 : 0.55
有效方块硬度 = 基础硬度 × 破损强度系数（1.00 / 0.92 / 0.80 / 0.65 / 0.45）
< 0.55 只加裂纹；0.55–0.80 整体脱落；≥ 0.80 碎裂 2..5 块
```

**黏合重算**

```
total = Σ amount，base = Σ(amount×hardness)/total
结果硬度 = base × 保留率 × clamp(1 − total/4, 0.72, 1) × clamp(1 − 平均破损×0.12, 0.70, 1)
结果韧性 = clamp(黏合剂韧性 × (1 + total×0.05), 0, 1)
保留率/韧性/固化：黏液球 0.55/0.52/40，蜂蜜 0.68/0.61/120，强力胶 0.92/0.84/20
硬约束：合成后硬度不得高于最硬成分 × 保留率
```

## 5. 自检结果（离线运行，不启动游戏）

`/tmp/SfPhysicsSelfTest.java` → **17 项全部 PASS**：

- 保护方块被拒绝；空手只加裂纹且等级 +1；重击碎裂且碎块数落在 2..5
- 同输入裂纹种子恒定；工具不匹配冲击更低
- 1.36 份材料整份保存不拆分；蜂蜜韧性 > 黏液球；强力胶硬度保留最高；空材料失败
- 岩石质量在 500–20000 kg 区间；加固岩更重；破损块更轻

## 6. 已知未做（本轮范围外）

1. **逐点挖掘**：目前仍是原版整块破坏，未接「优先挖准星附近同材质」的逐点采集事件。
2. **掉落**：两个新方块没有战利品表，破坏不掉落任何物品；小数材料组件已就绪，但采集接管逻辑未写。
3. **A2 蒙皮 / 三档桨叶**：`aeronautics:envelope` 多颜色与 `BasePropellerBlock` 继承仍未落代码（jar 已在 `libs/`，可编译）。
4. **A4 护目镜显示、A6 四项 Mixin**：未开始。
5. **视觉外形**：破损等级当前只改碰撞箱，模型仍是整块立方体贴图（选项：接 `FramedBlocks` 或写自定义 blockstate 模型）。
6. **B 线优化引擎接 NeoForge、C4 模型训练、GitHub 推送**：仍按原状态挂起。

## 7. 下次启动可验证的点

- 创造模式「物品原料」页应出现 `不规则岩石`、`加固岩`；
- 放置后 F3 查看方块状态 `fracture=0`，碰撞箱为内缩八格；
- 服务端日志无注册表异常即说明 BE 类型与数据组件注册成功；
- 世界生成暂不会自然出现这两种方块（地形替换逻辑未接）。

---

# 第 2 轮：逐点挖掘与小数材料掉落

## 8. 新增文件

`src/sf/bridge/mining/MiningHandler.java`（注册到 `NeoForge.EVENT_BUS`），两条事件：

| 事件 | 作用 |
|---|---|
| `PlayerEvent.BreakSpeed` | 硬度不足 ×0.55、非对应原版工具 ×0.72、破损等级每级 ×(1+0.15) 提速 |
| `BlockEvent.BreakEvent` | 核心结算：加裂纹 / 修正成不规则方块 / 按小数材料掉落 |

## 9. 玩家可见行为

1. **不能整块秒破**：命中不再直接移除方块，先按破损评估加一级 `fracture`；到 4 级后下一击才脱落或碎裂。
2. **优先挖「上一刻的材料」**：准星在相邻同种方块间抖动时，只要上一块仍在 1.8 格内，就继续结算那一块，避免半块方块永远挖不掉。每个玩家单独记录（`UUID → BlockPos`）。
3. **手持硬度够就修正**：手持任意物品硬度（取原版挖掘速度 ×1.2，空手按 1.0）≥ 目标方块有效硬度时，普通石方块被替换成 1 级破损的 `不规则岩石`，并掉落 0.12 份材料；硬度不够则只走普通挖掘。
4. **掉落是小数的**：每份材料是带 `sfbridge:fragment_material` 组件的 `不规则岩石` 物品，记录 `amount / hardness / fracture`。因为组件不同，不同材料量的堆叠不会自动合并——正好对应「不自动合成，需用黏液球 / 蜂蜜 / 强力胶手动黏合」。
5. **碎裂数量**：`BREAK` 拆成 `fragmentCount-1` 份（至少 1 份），`DISLODGE` 只给 1 份，材料按份均分。

## 10. 判定兜底

可挖掘目标 = 本模组不规则方块 ∪ 标签 `sf:terrain_irregular` ∪ 代码内兜底列表（stone / cobblestone / deepslate / granite / diorite / andesite / tuff / calcite）。

数据包侧补了 **1.21.1 单数目录** 的标签 `data/sf/tags/block/terrain_irregular.json`（原工程只有旧式 `tags/blocks/`），并写入 `minecraft/tags/block/mineable/pickaxe.json`。即使标签没加载，代码兜底也能跑，玩法不依赖数据包路径。

## 11. 本轮验证情况

- 编译：通过（`sf-mod/build.sh`，含 Sable / 航空学 classpath）。
- 打包安装：`sfbridge-1.3.0-neoforge-1.21.1.jar` 已覆盖，旧 jar 备份 `sfbridge-old-190028.jar.bak`，结构/任务校验通过。
- **进游戏验证未完成**：桌面自动化被 macOS 权限拦住（未授予辅助功能 / 屏幕录制），无法驱动 Axolotl Launcher 点启动。需要用户自己点一次启动，或给豆包授权后再自动跑。

## 12. 进游戏后第一轮自测清单

1. 创造模式拿镐子挖 `石头`：方块应变成「不规则岩石」而不是直接消失，背包出现一份带材料组件的岩石。
2. 继续挖同一块：`fracture` 逐级 1→2→3→4，最后碎裂成多份材料，堆叠不自动合并。
3. 空手挖加固岩：几乎挖不动（硬度不足 ×0.55 且无正确工具 ×0.72）。
4. 用木镐（硬度 2.4 < 3.2）挖石头：不会修正成不规则方块，按普通挖掘走。
5. 准星在相邻两块石头间轻微晃动：应继续挖同一块，而不是每次重置进度。

---

# 第 3 轮：三档桨叶接入 + 强化凿子

## 13. 航空学内层依赖落地

原先航空学 jar 是「bundled 包套 jar」，接口类在 `META-INF/jarjar/` 里，直接加 classpath 看不见。本轮解出三层：

```
sf-mod/libs/
├─ sable-neoforge-1.21.1-2.0.7.jar
├─ create-aeronautics-bundled-1.21.1-1.3.3.jar
├─ aero-inner/{aeronautics, simulated, offroad}-neoforge-1.21.1-1.3.3.jar
└─ create-inner/{flywheel, ponder, Registrate}.jar
```

`build.sh` 现在扫描 `libs/`、`libs/aero-inner/`、`libs/create-inner/` 与实例里的 `create-*.jar`。踩到的两个编译坑：

1. `BasePropellerBlockEntity` 继承链需要 **ponder** 里的 `VirtualBlockEntity`，只加 create + aeronautics 不够；
2. 上游 BE 构造签名是 `(BlockEntityType, BlockPos, BlockState)`，`BlockEntityType.Builder.of` 要的是 `(BlockPos, BlockState)` 工厂，必须用 lambda 适配，不能直接方法引用。

## 14. 三档桨叶（A2 部分）

| 方块 | 推力 | 气流 | 半径 | 定位 |
|---|---|---|---|---|
| `sfbridge:light_propeller` 轻质桨叶 | 4.5 | 6.0 | 1.2 | 轻载、省转速 |
| `sfbridge:medium_propeller` 标准桨叶 | 7.5 | 9.0 | 1.5 | 与木质同档 |
| `sfbridge:heavy_propeller` 重型桨叶 | 11.0 | 12.0 | 1.9 | 高载、吃转速 |

实现方式：`SfPropellerBlock extends BasePropellerBlock`，只覆写 `getBlockEntityType()`；`SfPropellerBlockEntity extends BasePropellerBlockEntity`，覆写 `getConfigThrust/getConfigAirflow/getRadius/getOffset`，档位从方块本身读。轴承对接、反转、扳手、护目镜数值全部沿用上游。

三档共用一个 `BlockEntityType`（`sfbridge:propeller`），因为差异只在参数。

**安全阀**：`mods.toml` 里 create / sable / aeronautics 都标成 `optional` + `AFTER`，注册时用 `ModList.get().isLoaded("aeronautics")` 守卫——本机实例没装航空学，不加守卫会直接类加载失败，连带整个模组拒载。

资源：方块状态直接复用 `aeronautics:block/wooden_propeller/block` 的六向变体（facing × reversed），物品模型复用 `aeronautics:block/wooden_propeller/item`，等自有贴图再替换。

## 15. 强化凿子（11.11）

`sfbridge:quarry_chisel`：继承 `DiggerItem`（铁级、镐类），`getDestroySpeed` ×1.8；在 `MiningHandler` 里等效硬度 ×1.5，因此能啃动加固岩。耐久 720，比铁镐低，形成「快 vs 省」的取舍。

## 16. 本轮验证

- 编译通过、打包安装通过（结构/任务校验 OK）；
- 三档桨叶与凿子的 assets、lang 均已写入资源包并打进 jar；
- 仍需进游戏验证：桨叶能否装到轴承上转、推力是否合理、凿子挖掘手感。

## 17. 仍然挂起的（按优先级）

1. **地形自然出现不规则方块**：需要 configured_feature + placed_feature + biome modifier 三份 JSON；本机无法启动游戏验证，数据包写错会导致存档拒载，故未贸然写入。
2. **A4 护目镜 / Diagram 追加显示**、**A6 四项 Mixin**（动态质量折减、破损参数写 SubLevel、护目镜、桨叶面积权重）。
3. **蒙皮多颜色系列**（`aeronautics:envelope` 16 色）未做，当前只接桨叶。
4. **B1/B3/B5**：优化引擎控制层接线、darwin 探测与原生打包、调度算法移植 Java。
5. **C4** 模型训练（需外部 GPU）、**F1** GitHub 推送（需有效凭证）、**#27** 帧率实测（需真机跑图）。


