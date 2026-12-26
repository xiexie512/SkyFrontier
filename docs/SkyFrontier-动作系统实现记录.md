# SkyFrontier 人物动作系统实现记录

版本：sfbridge 1.3.0（本轮为动作层新增，产物仍打进同一 jar）
环境：NeoForge 1.21.1 / GeckoLib 4.9.6 / Player Animator 2.0.1
状态：**代码与资源已全部落地并编译安装完成，未做游戏内实测**（按你的要求「先全部完成再测试」）

---

## 1. 口径（按你的确认）

| 项 | 结论 |
|---|---|
| 动作风格 | B 方案：前摇 / 命中 / 后摇分明，保留方块造型，不写实、不做骨骼 IK |
| 动画库 | 优先用实例里已有的 GeckoLib（实体）+ Player Animator（玩家），不新装模组 |
| 模型 | 保留现有模型，只补骨骼与动画 |
| 闪避 | 绑独立键，**无无敌帧、不减伤**，只位移 + 动画，有冷却 |
| 高画质 | 加复杂骨骼与衣摆/披风布料摆动，低/中档简化 |
| 测试节奏 | 先全部实现，再统一测试 |

---

## 2. 动作清单

### 2.1 实体（GeckoLib）

每个实体一套骨架，共 12 套：`bandit`、`child`、`stone_mason`、`grove_ranger`、`tide_fisher`、`grave_keeper`、`courier`、`artificer`、`gardener`、`bridge_warden`、`star_scholar`、`ruin_guardian`。

- 九位守护者 + 遗迹守卫：每套 **20 个片段**（通用 18 + 专属 2）
- 盗匪、孩子：每套 **18 个片段**（无技能层）
- 基础片段合计 **236 个**；三档变体各一套，共 **708 个片段 / 36 个文件**

通用 18 个：`idle` `walk` `run` `jump` `fall` `swim` `attack` `block` `dodge` `hurt` `death` `mine` `bow` `cast` `sit` `wave` `summon` `pulse`

十位守护者的专属技（`skill_a` / `skill_b`）：

| 守护者 | 专属技 A | 专属技 B |
|---|---|---|
| 石匠 | 举锤蓄力砸地 | 转身横扫 |
| 巡林者 | 满弓射 | 后翻闪避 |
| 渔女 | 挥叉突刺 | 水浪前推 |
| 守墓人 | 举镰 | 低头念咒 |
| 信使 | 冲刺压低 | 投掷 |
| 工匠 | 双臂前伸 | 连续敲击 |
| 园丁 | 挥锄 | 毒藤升起 |
| 桥卫 | 举盾 | 盾击冲锋 |
| 星学者 | 抬手 | 星弹汇聚 |
| 遗迹守卫 | 跳跃砸地 | 双拳重击 |

### 2.2 玩家（Player Animator）

16 个片段：`attack` `block` `bow` `cast` `death` `dodge` `fall` `hurt` `idle` `jump` `mine` `run` `sit` `swim` `walk` `wave`

---

## 3. 时间口径（tick）

| 动作 | 时长 | 备注 |
|---|---|---|
| 普攻 | 10 | 前摇 4 / 命中 2 / 后摇 4 |
| 闪避 | 8 | 位移 8 tick |
| 受击 | 7 | |
| 死亡 | 20 | 播完定格，之后走原消失流程 |
| 召唤 | 18 | Boss 召唤小怪 |
| 范围脉冲 | 22 | Boss 范围技 |
| 专属技 | 24 | A / B 交替 |
| 跳跃 | 8 | |

控制器统一 4 tick（0.2 秒）过渡。

---

## 4. 闪避规则

- 默认键 **R**，可在「选项 → 控制 → 苍穹边境」里改
- 冷却 **24 tick（1.2 秒）**，冷却中按键无效、不播动画
- 总位移 **2.5 格**，分 8 tick（每 tick 0.3125 格），用 `MoverType.SELF` 本地执行
- 方向取当前移动矢量，静止时取视线方向
- 每 tick 清空下落距离，闪避落地不会摔伤
- 界面打开 / 旁观模式不触发

---

## 5. 状态优先级

实体：**单次动作 > 死亡 > 受击 > 环境（水 / 空中 / 载具） > 跑 / 走 / 站**

玩家：**死亡 > 受击 > 闪避 > 格挡 / 拉弓 > 载具 > 涉水 > 空中 > 攻击 > 跑 / 走 / 站**

- 走路不会被攻击顶掉（攻击是单次动作，播完自动回落）
- 普攻额外保持 10 tick，避免原版 6 tick 挥臂把片段截断
- 服务端触发的召唤 / 脉冲 / 专属技通过实体同步字段广播到客户端

---

## 6. 代码改动

### 6.1 新增（`src/sf/bridge/anim/`）

| 文件 | 作用 |
|---|---|
| `SfAnimState.java` | 20 个状态枚举，自带片段名 / 是否循环 / 持续 tick / 是否定格 |
| `SfAnimData.java` | 两个同步字段：单次动作码 + 剩余 tick |
| `SfAnimMachine.java` | 每 tick 推进、单次动作优先级、挥击起点识别、客户端镜像 |
| `SfAnimated.java` | 实体接口：`sfPlay()`、`sfBaseOverride()` |
| `SfPose.java` | 基础层推导（死亡 / 受击 / 覆盖 / 水 / 空中 / 载具 / 跑走站） |
| `SfAnimController.java` | GeckoLib 控制器，状态映射成片段 + 过渡 |

### 6.2 新增（`src/sf/bridge/client/`）

| 文件 | 作用 |
|---|---|
| `SfKeyBindings.java` | 闪避键位定义（默认 R） |
| `SfDodge.java` | 位移、冷却、清下落距离 |
| `SfPlayerAnimator.java` | 玩家动画层注册 + 每 tick 状态推导 |
| `SfClientSetup.java` | 键位注册 + 客户端初始化 |
| `SfClientTick.java` | 客户端 tick 驱动 |
| `SfAnimVariants.java` | 按画质档返回 `""/_lo/_hi` |

### 6.3 修改

- `entity/boss/SfBossEntity.java`、`entity/RuinGuardianEntity.java`、`entity/BanditEntity.java`、`entity/ChildEntity.java`：接入控制器、同步字段、`tick()` 推进；Boss / 守卫阶段切换播 `skill_a` / `skill_b` 交替、召唤播 `summon`、范围技播 `pulse`；孩子夜间 `sit`、被招募 `wave`
- `client/model/{BossModel,BanditModel,ChildModel,GuardianModel}.java`：`getAnimationResource` 拼画质后缀
- `build.sh`：classpath 白名单加 `player-animation*.jar`
- `src/META-INF/neoforge.mods.toml`：补 `geckolib`（必需）、`playeranimator`（可选）
- 语言文件：`zh_cn.json` / `en_us.json` 各加「闪避 / Dodge」与「苍穹边境 / SkyFrontier」键位分类，各 43 条

---

## 7. 三档资源

| 档位 | 文件后缀 | 处理 |
|---|---|---|
| 低画质 | `_lo` | 去掉挂件骨骼（围裙 / 兜帽 / 披风 / 背包 / 篮子 / 盾），幅度 ×0.72，关键帧减半 |
| 中画质 | 无后缀 | 标准骨架与幅度 |
| 高画质 | `_hi` | 衣摆 / 披风 / 兜帽叠加布料二次摆动，头部张望 ×1.35、手臂 ×1.08 |

档位跟随 `PerfAutoTuner.tier()`，切档后重新进入视野的实体自动换变体。

---

## 8. 资源怎么来的

不手写 JSON、不开 Blender 建骨，用脚本按现有 geo 骨架名程序化生成：

```
python3 tools/gen_animations.py          # 重新生成全部动作
python3 tools/gen_animations.py --check  # 只统计不写文件
```

脚本会自动丢弃骨架里不存在的轨道、对通道与值格式做校验，改动作只改脚本。

---

## 9. 校验结果

| 项 | 结果 |
|---|---|
| 编译 | 通过，仅 deprecation 警告 |
| jar 内实体动作文件 | 36 个 |
| jar 内玩家动作文件 | 16 个 |
| `verify_install_jar.py` | 全部通过：结构 14 / 池 11 / 集合 4 / 群系 12 / 维度 1 / 门贴图 10 / 任务 1000（门后 20）/ 成就 9 / Boss 掉落表 12 / 蒙皮贴图 16 / 蒙皮 state 1 / 护目镜 1 |
| 安装 | 已覆盖到实例 `mods/`，旧包备份为 `sfbridge-old-205431.jar.bak` |

---

## 10. 还没做的（如实说明）

1. **运行时未验证**：GeckoLib 能否正确解析全部 708 个片段、Player Animator 能否按 `sfbridge:<片段>` 找到文件，属真机测试项。代码层做了「找不到就静默跳过、退回原版动作」的保护，不会因此崩溃。
2. 手感未调：前摇是否够明显、闪避 2.5 格是否够远，要进游戏试过再改数值。
3. 第一人称手臂遮挡 / 遮挡衰减未做。
4. 原版生物（山羊、蝙蝠、骡马）不接管动作，保持原版。

---

## 11. 复跑命令

```bash
cd ~/Doubao/chats/2026-12-19/new-chat-7/sf-mod
python3 tools/gen_animations.py   # 改动作后
bash build.sh                     # 构建
bash install_jar.sh               # 覆盖安装（游戏运行中会拒绝）
```
