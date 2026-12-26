# SkyFrontier-1.3.0 模组清单与优化记录

- 实例：NeoForge 21.1.251 / Minecraft 1.21.1
- 模组目录：`/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0/mods`
- 备份目录（未加载）：`../backup-pre-opt/`
- 活跃模组：53 个 jar（52 + MTS 官方内容包 OCP V30），完整性校验全部有效；无缺失必需依赖、无已安装的不兼容模组。

## 一、本次新增 / 保留的优化类模组

| modId | 版本 | 文件 | 状态 |
| --- | --- | --- | --- |
| modernfix | 5.28.0+mc1.21.1 | modernfix-neoforge-5.28.0+mc1.21.1.jar | 新增，内存/加载/缓存优化 |
| dynamic_fps | 3.11.4 | dynamic-fps-3.11.4+minecraft-1.21.0-neoforge.jar | 新增，后台/失焦降帧 |
| sodium | 0.6.9+mc1.21.1 | sodium-neoforge-0.6.9+mc1.21.1.jar | 保留稳定基线版 |
| iris | 1.8.12-snapshot+mc1.21.1-local | iris-neoforge-1.8.12+mc1.21.1.jar | 保留稳定基线版（光影当前关闭） |
| lithium | 0.15.4+mc1.21.1 | lithium-neoforge-0.15.4+mc1.21.1.jar | 服务端 tick 优化 |
| ferritecore | 7.0.3 | ferritecore-7.0.3-neoforge.jar | 内存压缩 |
| immediatelyfast | 1.6.15+1.21.1 | ImmediatelyFast-NeoForge-1.6.15+1.21.1.jar | 批处理加速 |
| entityculling | 1.12.3 | entityculling-neoforge-1.12.3-mc1.21.1.jar | 实体剔除 |
| moreculling | 1.0.4 | moreculling-neoforge-1.21.1-1.0.4.jar | 方块剔除 |
| geckolib | 4.9.6 | geckolib-neoforge-1.21.1-4.9.6.jar | 动画库 |

## 二、已撤下、放入备份目录（未加载）

| 文件 | 撤下原因 |
| --- | --- |
| reeses-sodium-options-neoforge-2.2.9+mc1.21.1.jar | 依赖 Sodium ≥0.8.15 |
| sodium-extra-neoforge-0.9.7+mc1.21.1.jar | 依赖 Sodium ≥0.8.15 |
| sodium-neoforge-0.8.15+mc1.21.1.jar | 要求 NeoForge ≥21.1.262，当前为 21.1.251 |
| iris-neoforge-1.8.14-beta.1+mc1.21.1.jar | 与 Sodium 0.8 配套的 beta 版，随 0.8 栈一并撤下 |

### 根因与后续条件

- Reese's Sodium Options、Sodium Extra 的所有 1.21.1 NeoForge 版本都绑定 Sodium 0.8.x，而 Sodium 0.8.15 内嵌的 fabric_api_base / fabric_renderer_api 要求 **NeoForge ≥21.1.262**。
- 当前实例加载器为 **21.1.251**，且 NeoForge 官方 maven 当前不可达，无法在线升级加载器。
- 若以后要装回这两个附属模组，需要先把实例加载器升到 ≥21.1.262，再同时换成 Sodium 0.8.15 + Iris 1.8.14-beta.1；备份 jar 都在 `backup-pre-opt/`，可直接还原。

## 三、完整活跃模组（52）

### 渲染 / 性能 / 库
- architectury 13.0.12
- cloth_config 15.0.166
- curios 9.5.1+1.21.1
- ezactions 2.0.3.5
- geckolib 4.9.6
- irons_lib 1.21.1-2.1.1
- mezz_config 0.6.10（standalone，JarJar 内嵌）
- playeranimator 2.0.1+1.21.1
- rhino 2101.2.7-build.85
- yet_another_config_lib_v3 3.8.2+1.21.1-neoforge
- UniversalModCore 1.3.2
- TrackAPI 1.3
- glitchcore 2.1.0.2
- lithostitched 1.8.1

### 世界生成
- BiomesOPlenty 21.1.0.14
- Incendium 5.4.3
- Nullscape 1.2.14
- TerraBlender 4.1.0.8
- Terralith 2.6.2
- tectonic 3.0.28
- ultramarine 0.7

### 玩法 / 内容 / 工具
- create 6.0.10
- create_connected 1.3.4-mc1.21.1
- create_new_age 1.2.0+mc1.21.1
- createdieselgenerators 1.3.16
- immersiverailroading 1.11.0
- mts（Immersive-Vehicles）25.0.0
- mtsofficialpack（MTS 官方内容包）30 —— MTS Official Pack-1.21.1-V30.jar
- immersive_aircraft 1.7.0+1.21.1
- epicfight 21.17.3.1
- irons_spellbooks 1.21.1-3.16.4
- villageroverhaul 3.10.17.16
- customnpcs 20241226
- justquests 0.7.4
- patchouli 93
- fetzisasiandeco 1.8.2.2-1.21.1
- framedblocks 10.6.3
- kubejs 2101.7.2-build.381
- jei 19.76.1.484
- jade 15.10.6
- mousetweaks 2.26.1
- xaerominimap 26.6.0
- xaeroworldmap 1.47.0
- distanthorizons 3.4.1

## 四、实测启动验证结果（14:47 实跑一轮）

- 启动器拉起实例（NeoForge 21.1.251，-Xmx2048M），进程正常运行至主菜单。
- **52 个主模组全部被 FML 识别并注册**：资源重载列表中出现全部 modId（含 universalmodcore、mezz_config 两个 JarJar/占位结构库）。
- 校验结论：**0 条缺失必需依赖、0 条致命错误（FATAL/ModLoadingError/Unable to launch）、0 份新增崩溃报告**。
- KubeJS startup / client 脚本：**0 错误 0 警告**。
- 声音引擎初始化成功，ModernFix 记录启动耗时 192.7 秒，结束后无新异常。

### 残留告警（均不阻断加载，可忽略）

| 类别 | 表现 | 性质 |
| --- | --- | --- |
| Mixin 软依赖/可选集成 | target class not found（create_connected、createdieselgenerators、jetbrains 注解等） | 找不到可选目标类，跳过注入，良性 |
| 联网校验失败 | Iris / NeoForge 更新检查 SSL PKIX 证书失败 | 后台联网，离线不影响 |
| 资源/贴图/动画格式 | GeckoLib 文件名格式、贴图未用帧、mip 等级、模型 json 缺失 WARN | 资源提示，不阻断 |
| MTS（Immersive-Vehicles） | MTSERROR：版本欢迎、音频重置；缺车辆内容包弹窗 | 非阻断，游戏内仍可用载具物品 |
| IR 图标生成 | "We broke something: 1280"，随载具图标 1%→100% 逐条打出 | 内部图标渲染返回码，流程跑完到 100% |
| ModernFix 提示 | 某 mod 在错误线程调用 registerReloadListener | 提示性 Exception，ModernFix 在时不崩溃 |
| 已知优化让位 | ModernFix 与 Lithium 的 getTemperature 覆盖冲突，跳过其一 | 仅该单项缓存优化让位，其余生效 |

## 五、进存档实测结果（15:04 进入「新的世界」）

- 成功进入主世界：8609 个配方、4088 个进度、1 个 Curios 饰品实体加载完成；进程持续运行，**0 新增崩溃报告、0 致命错误**。
- 主菜单到游戏内 48.7 秒；总加载并打开世界 294.7 秒。
- 世界内物品栏可正常显示载具物品；EntityCulling 对 mts:builder_renderin 实体做正常剔除。

### 世界内残留问题（按严重程度）

| 问题 | 日志表现 | 性质 / 影响 |
| --- | --- | --- |
| MTS 缺车辆内容包 | 弹窗提示无内容包；旧存档载具实体 NBT 恢复失败（`Failed to load entity on builder from saved NBT` + Map.get null），反复尝试 | **已修复**（见第七节，补装 OCP V30）；旧存档 NBT 报错与缺包弹窗不再出现 |
| DistantHorizons 远景着色器 | `shaderProgram is null` NPE，渲染 OPAQUE/TRANSPARENT pass，共 3 次后未再刷屏 | Apple GPU / 光影关闭下的远景渲染告警；未崩溃，可能远景画面异常 |
| IR 铁路物理卡顿 | 两次 Can't keep up（55 / 161 ticks 落后）；物理单次 21–1356ms，伴 Server/Client desync 跳帧 | 已知服务端主线程瓶颈，现有优化模组无法消除 |
| JEI 注册耗时 | 运行时注册 5.001 秒告警 | 一次性加载耗时，非错误 |

## 六、已知边界（不影响模组阵容，影响帧率）

- 服务端卡顿主因是 ImmersiveRailroading 铁路物理计算，单次可达数百毫秒；现有服务端优化模组（Lithium 等）无法把该物理计算并行化。
- 机器为 M2 / 8GB 物理内存，交换占用偏高；新增 ModernFix 首次启动会重建缓存，加载偏慢属正常。

## 七、MTS 缺车辆内容包修复（15:47 实测）

### 根因
MTS（Immersive-Vehicles）25.0.0 主模组只提供载具框架，车辆模型/配方/贴图需由独立内容包提供；本机此前 mods 内无任何 MTS 内容包，故进入世界时弹出红色「错误」缺包弹窗，旧存档里的载具实体因找不到定义而 NBT 恢复失败。

### 安装内容包
- 官方内容包：**OCP（Immersive Vehicles Official Content Pack）V30**，1.21.1 / NeoForge，release。
- 文件：`MTS Official Pack-1.21.1-V30.jar`（68.0 MB，71.3 MB 落盘），放入 `mods/`。
- 来源：Modrinth `immersive-vehicles-official-content-pack`（project_id C7TiPPJz）；SHA1 `076f89000cdf4faac1d4b291f7723e8405ee986e`，已与官方比对一致，ZIP 完整性测试通过。
- 依赖核对：要求 mts ≥22.6.0（本机 25.0.0 ✓）、neoforge ≥21.1（本机 21.1.251 ✓）；JarJar 无额外强制依赖。

### 实测验证（quickPlay 进入「新的世界」）
- FML 识别注册 `Immersive Vehicles (MTS/IV) - Official Content Pack 30 (mtsofficialpack)`；资源重载列表含 `mod/mtsofficialpack`。
- **配方 8632**（缺包时 8609，+23 个 OCP 车辆/配方）；进度 4088；**MTS 预加载 166 个模型缓存**。
- 旧存档载具 NBT 恢复报错（`Failed to load entity on builder from saved NBT` / Map.get null / `Did a pack change`）**不再出现**；无缺失依赖、无 FATAL、无新增崩溃报告。
- 主菜单到游戏内 14.2 秒；总加载并打开世界 98.2 秒。

### 附带调整：EntityCulling 白名单
- 配置 `config/entityculling.json` 备份为 `.bak-mts`。
- `tickCullingWhitelist` 此前已含 `mts:builder_existing / builder_rendering / builder_seat`；本次把同三项补入渲染裁剪用的 `entityWhitelist`，避免载具在视野外被错误剔除（配置下次启动生效）。

### 残留告警（不阻断，与缺包弹窗无关）
- `MTSERROR: Could not do model-based legacy compats on mtsofficialpack:engineamci4`、`For input string: "roller2"`：单个 OCP 模型的旧版兼容层告警，缺车灯/履带兼容层，不影响其余载具。
- DH `shaderProgram is null` NPE：macOS 下 DH 3.4.1 已知问题，本轮未处理；DH 渲染器自动停用以避免 GL 状态损坏。
- IR 图标生成 "We broke something: 1280"：已知良性返回码。

---

## 八、性能缓解 + 模组汉化 + 资源包兼容（2026-12-19 下午，进行中）

### 硬件与内存实测
- Mac14,2 Apple M2，**物理内存 8.0GB**（profile 自述 32GB 不采信），启动后系统+豆包+启动器已占大部分，free+inactive 约 0.9GB，已有 swap pageouts。
- 启动器 `axolotl_config.json` 仅暴露 `memory.maximum`，**无自定义 JVM args / GC 字段**（对比其余实例配置一致），无法经配置注入 ZGC/Shenandoah；GC 保留默认 G1。

### 已落地的性能配置（备份于 `backup-perf-20261219-160459/`）
| 项 | 文件 | 原值 | 现值 | 目的 |
| --- | --- | --- | --- | --- |
| 堆上限 | instances.db / axolotl_config.json | 2048 | **保留 2048MB**（2560 被启动器回写为 2048；持久化值在 db 的 msgpack 变体 blob，不手改以防损坏启动器存储） | 8GB 系统下不强行提堆，减载重点放在服务端模拟距离/实体/载具/后台生成 |
| DH 渲染器 | config/DistantHorizons.toml | rendererMode=DEFAULT | **DISABLED** | 关闭 LOD 远景渲染，规避 macOS shaderProgram NPE 并省 GL/渲染开销 |
| DH 线程 | 同上 | numberOfThreads=4 | **2** | 减后台负担 |
| DH 距离 | 同上 | maxSync/maxGenerationRequestDistance=4096 | **1024** | 减后台生成/同步负担 |
| IR 车厢加载 | config/immersiverailroading.cfg | keepStockLoaded=true | **false** | 不动车厢也卸载，减 tick/区块加载 |
| IR 加载预留 | 同上 | megabytesReservedPerStockLoadingThread=1024 | **256MB** | 2.5GB 堆下避免每线程预留 1GB 挤占 |
| 画质/距离 | options.txt | 既有 | renderDistance=5 / simDistance=4 / entityDist=0.4 / biomeBlend=0 / particles=0 / clouds=false / entityShadows=false / graphicsMode=快速 / **maxFps=30** | 钳帧到 30 降持续负载与波动；目标帧率由 60 下调为稳定 30 |

### 汉化落地：并入已加载的 shy-frontier-assets 内置包（不动 jar，未覆盖键自动回退英文）
- 机制：`assets/<modid>/lang/zh_cn.json` 覆盖翻译键；未收录键游戏回退 en_us，不写空翻译、不崩。
- 已并入 shy 包并逐键校验（JSON 合法、无空值），本次共 **615 键**：
  - sodium 66 / irons_lib 70 / irons_patreon_lib 2 / villageroverhaul 20 / fetziscommon 19 / justquests 176（界面/提示/奖励/徽章，任务内容名回退英文）/ xaeroworldmap 196（高频按钮/开关/颜色/路点，长 tooltip 回退）/ tectonic 66（标题/分类/选项/预设，地形参数 tooltip 回退）。
- 已自带中文、无需补：immersiverailroading（zh_cn.lang 333 条中英对等）；fetzisasiandeco 主域 3539 键已有中文。
- 其余缺 zh_cn 的多为无界面纯库（architectury/rhino/kubejs/geckolib/ferritecore/lithium 等），不暴露可见文本。

### 方案变更记录（独立汉化包为何并入 shy）
- 首版独立包 `resourcepacks/zh-cover-pack/`，`pack.mcmeta` 误用数据包格式号 48（1.21–1.21.1 数据包=48）；资源包正确格式号为 **34**（已联网核实：1.21–1.21.1 资源包 34 / 数据包 48，两套独立体系）。格式号改 34 后，日志判定 "now compatible" 并从不兼容名单移除，但该独立文件夹包**仍未进入 ResourceManager 活动列表**（权限/xattr/JSON 均正常，根因未能在启动器层定位）。
- 最终方案：把 8 个语言目录合并进已被证明进入活动列表的 `shy-frontier-assets` 包（`cp -Rn` 不覆盖 shy 原有 minecraft/kubejs 资源）；options.txt 的 `resourcePacks`/`incompatibleResourcePacks` 移除 `file/zh-cover-pack` 引用；独立包目录移出 resourcepacks 存于 `backup-perf-30fps/zh-cover-pack-moved` 与 `zh-merge-*`。
- 备份：`backup-perf-30fps/zh-merge-162424/`（改前 options 与独立包副本）。

### 本次启动验证（69.1 秒到主菜单，ModernFix 记录；PID 87134）
- 无 FATAL、无 `Missing or unsupported mandatory`、无 DH `shaderProgram` NPE、无新增崩溃报告、无语言/JSON 解析错误；日志无 zh-cover 残留引用。
- 53 个模组 jar 全部注册，优化链（Sodium 0.6.9 / Dynamic FPS / EntityCulling / More Culling / ImmediatelyFast / Lithium / FerriteCore / ModernFix）与 MTS + OCP 内容包均在。
- 资源重载列表仅含活动包 `file/shy-frontier-assets`（汉化随其读取）。
- 良性告警：一批 Mixin/软依赖 ClassNotFoundException；更新检查 SSL PKIX 失败；IR 图标 "We broke something: 1280"；IR blockstate/预览模型缺失 WARN（模组自身资源，不影响运行）；Lithium 自洽性关闭若干 block_caching 项。
- **尚未进存档**：DH DISABLED 后远景表现、IR 减载后的 tick/卡顿、实际帧率与 `Can't keep up` 次数，需进世界从日志/F3 复测。游戏 GLFW 窗口 AX 不可达，进世界步骤需人工操作。

### 未决取舍（超时按推荐假设，用户回来可改）
- DH：当前关闭 LOD 渲染并停后台生成（推荐，规避 macOS NPE、省 GL/生成开销）；备选降级 DH 3.3.3-1.21.1 release 恢复远景。
- 8GB + 重型模组（IR/DH/Create×4/MTS/aircraft）下目标帧率已由 60 **下调为稳定 30**；IR 物理计算无法被现有优化模组并行化，若进世界后仍掉帧，只能进一步裁撤重型模组或降模拟距离。
- 待人工进世界复测：实际帧率/`Can't keep up` 次数、汉化界面显示、MTS 载具弹窗是否复现。
