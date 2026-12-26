# SkyFrontier · 苍穹边境：失落文明

Minecraft **1.21.1** / **NeoForge 21.1.251** / Java 21 的开放世界冒险整合包。
核心是一层自研桥接模组 `sfbridge`（1.3.1），把数据包做不到的部分用 Java 落到游戏里：自定义遗迹与 Boss、门后维度、任务系统、逐点挖掘与不规则方块物理。

---

## 一、整合包本体

| 项 | 值 |
|---|---|
| 文件名 | `pack/SkyFrontier-1.3.1.mrpack`（Modrinth 格式，2.9 MB） |
| 模组总数 | 64 个（63 个走 Modrinth CDN 直链，`sfbridge` 随包内置） |
| 依赖 | Minecraft 1.21.1、NeoForge 21.1.251、Java 21 |
| 体积策略 | 只放清单与自制内容，模组安装时由启动器按 sha1 校验下载 |

安装：HMCL / PCL2 / ATLauncher / Prism 等支持 `.mrpack` 的启动器直接「导入整合包」。
手动安装与首次进游戏要做的两件事，见 `pack/安装_看我就行.md`。

### 内置内容

- **遗迹与 Boss**：10 座遗迹（每存档各生成一次），对应 10 把无制作顺序的专属钥匙；上交钥匙在遗迹深处召唤独立 Boss，胜利宝箱可无限开启且首开奖励更高，再次上交可复活 Boss 重刷。
- **门后维度**：`sfbridge:frontier`，高度 2048 ~ -512；10 个群系各配一道传送门，入口景观与资源组合互不相同；击败对应 Boss 解锁群系；资源点在 24000 tick（一个游戏日）后于新位置刷新，需清掉周围怪物才能开启。
- **任务系统**：1000 条任务（主线写定 + 支线 + 门后 20 条），主动接取、可以不做；未完成当日主线时支线按 1–10 天周期刷新；全部完成后自动生成新的每日任务。
- **NPC**：MCA 村民体系 + 自定义盗匪（昼夜差异化 AI）、孩子/同伴（跟随、护主、升级、复活祭坛）、完全自由的 NPC，以及完成大部分支线后揭示守护者真相的固定 NPC。
- **方块与物理**：不规则方块（地形自然起伏、遗迹点缀）、硬度系统与玩家硬度、逐点挖掘（准星邻域优先，保证挖掉整块）、小数材料掉落与手动黏合（强力胶/黏液球/蜂蜜，黏合后硬度按材料与体积重算）、L0–L4 物理分层（静态方块 / 单方块下落 / 碎块 / 结构组 / 动态破损），L5 装配载具接 Create Aeronautics。
- **人物动作**：全角色 RPG 动作层（B 方案）。玩家 16 个动作、盗匪与孩子各 18 个、十位守护者各 20 个（含每人两个专属技）；Player Animator + GeckoLib 双链路，按低/中/高画质自动切 `_lo` / 标准 / `_hi` 三套资源（低档砍挂件、高档给衣摆披风加布料摆动）。闪避绑 **R** 键，只位移不无敌（2.5 格 / 8 tick，冷却 1.2 秒）。
- **画质三档**：`30fps 裁剪档`（默认）/ `high 高画质档`，用 `pack/` 里的切换脚本与实例内 `profile-*` 目录切；另有优化引擎与 CPU 负载策略（可关闭）。
- **汉化与素材**：主要模组界面汉化；自定义方块/怪物/传送门贴图由 Krita 手绘管线产出。

---

## 二、仓库结构

```
pack/   整合包 .mrpack、安装说明、画质档说明、打包清单
mod/    sfbridge 模组源码（src/）、构建与安装脚本、工具脚本（tools/）
docs/   未实现目标清单、模组清单与优化记录、提示词实现对照核验、A1/M3 落地记录
```

## 三、从源码重建

```bash
cd mod
bash build.sh          # 产出 build/sfbridge-1.3.0-neoforge-1.21.1.jar
bash install_jar.sh    # 覆盖到本地 Axolotl 实例的 mods/（游戏需先退出）
```

`build.sh` 依赖 `libs/` 里的编译期依赖（Sable 2.0.7、Create Aeronautics 1.3.3 等），
这些 jar 体积较大未入库，按 `mod/mods-before.txt` 与 `docs/SkyFrontier-模组清单与优化记录.md` 自行放置。

重新打整合包：

```bash
python3 mod/tools/build_mrpack.py --instance "<你的实例目录>" --out SkyFrontier-1.3.0.mrpack
```

脚本会对 `mods/*.jar` 算 sha1、批量问 Modrinth `/v2/version_files`，命中的写 CDN 直链，
没命中的（自建模组、本地魔改）进 `overrides/mods`，再把 config / datapacks / resourcepacks / kubejs / 画质档打包进 `overrides`。

---

## 四、已知限制

- 实例默认**未安装** Sable / Create Aeronautics：`SableIrregularRockBlock`、桨叶方块、L5 装配物理要装上依赖才生效（代码已做反射门控，没装也不会崩）。
- 3 项依赖 Aeronautics 的 Mixin（动态质量折减 / 破损写 SubLevel / 桨叶面积权重）尚未接。
- 自研渲染后端（真正替换 `LevelRenderer` 的 11.14）还没做，当前三档靠原版 + Sodium/Iris + 优化引擎。
- 8 GB 统一内存机器建议只留启动器再玩：整合包加载峰值需要 3–4 GB 可用内存，否则会在模型烘焙阶段被系统内存压力杀掉（不是模组崩溃）。

细节与逐条状态见 `docs/SkyFrontier-未实现目标清单.md`。

## 五、许可

整合包内的第三方模组版权归各自作者，按各自许可分发（仅通过官方 CDN 直链引用，不重打包）。
`sfbridge` 源码与自制数据包/资源包/贴图为本项目产出。
