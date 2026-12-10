# 哈比列车核心 (HabiTrain Core) — 历史 API 参考手册（不可作为当前接入依据）

> 2026-12-04：此文件是 2026-07-26 的历史快照，下面的 v1 角色覆盖类型已从 Core 移除，示例不可复制到当前生产代码。当前依赖固定 Core 2.0.40 / role API v2。以本项目 `.claude/skills/using-habitrain-role-override/SKILL.md`、`VanillaRoleExtensions`、`ReplacementDefinitions`、`VanillaModifyDefinitions` 的实际 v2 声明及工作区 `.trellis/spec/habitrain_core/api/role-extension-api-v2.md` 为准。不得按历史文档恢复六 REPLACE、直接全局注册角色或引用 Core 内部实现。


> **模组 ID:** `habitrain_core`  
> **平台:** Minecraft 1.21.1 · Fabric · Java 21  
> **公开包:** `com.habitrain.core.api`  
> **配置:** `config/habitrain_core.json`  
> **文档日期:** 2026-07-26

本手册描述 **DLC / 附属模组可依赖的公开 API**。`task/`、`game/`、`network/`、`config/` 等包为内部实现，**不保证**跨版本稳定，请勿直接依赖。

---

## 目录

1. [概述](#1-概述)
2. [功能能力一览](#2-功能能力一览)
3. [任务系统](#3-任务系统)
4. [游戏模式](#4-游戏模式)
5. [SRE 集成抽象](#5-sre-集成抽象)
6. [投票 API](#6-投票-api)
7. [道具回收](#7-道具回收-itemreclaimhelper)
8. [端到端示例](#8-端到端示例)
9. [约束与陷阱](#9-约束与陷阱)
10. [类索引](#10-类索引)
11. [角色替换与修改 API](#11-角色替换与修改-api)

---

## 1. 概述

### 1.1 职责边界

| 层级 | 包 | 用途 |
|------|-----|------|
| **公开 API** | `com.habitrain.core.api` | 注册任务/模式、投票、胜负结果、道具回收、角色替换与修改 |
| 内部引擎 | `task/`、`game/`、`network/`、`config/`、`client/` | 核心实现，勿当稳定 API |

### 1.2 初始化与冻结

在 `ModInitializer.onInitialize()` 中注册任务与游戏模式。核心在加载完成后会 **freeze** 注册表：

| 注册表 | freeze 后 |
|--------|-----------|
| `TaskRegistry` | 不可再 `register`；会 `TaskPoolBuilder.invalidateAll()` |
| `GameModeRegistry` | 不可再 `register` |

**务必在本模组 `onInitialize` 阶段完成注册**（Fabric 保证依赖顺序时，DLC 的 `onInitialize` 在依赖声明正确的前提下会按序执行）。

### 1.3 旧名对照（已无兼容层）

| 旧 (habitrain_taskapi) | 新 (habitrain_core) |
|------------------------|---------------------|
| `HabiTaskRegistry` | `TaskRegistry` |
| `HabiTaskDefinition` | `TaskDefinition` |
| `HabiTaskInstance` | `TaskInstance` |
| `HabiTaskCategory` (枚举) | `TaskCategory` (类 + 标准常量) |
| mod id `habitrain_taskapi` | `habitrain_core` |
| 配置 `habitrain_taskapi.json` | `habitrain_core.json` |
| 颜色 `java.awt.Color` | `int` ARGB |

### 1.4 本仓库已注册的 GameMode 示例

| Registry fullId | `GameMode.getId()` | 说明 |
|-----------------|--------------------|------|
| `habitrain_core:sre:murder` | 由实现返回 | SRE 谋杀 |
| `habitrain_core:sre:repair` | 由实现返回 | SRE 修机 |
| `habitrain_core:habitrain:blackout` | `habitrain:blackout` | 停电模式 |

注意：`GameModeRegistry.register(modId, modeId, mode)` 的 **存储键** 为 `modId + ":" + modeId`，与 `mode.getId()` **可以不同**。启停时使用的是 **Registry fullId**（`start`/`get` 的参数）。

---

## 2. 功能能力一览

| 子系统 | 能力 | 入口类型 |
|--------|------|----------|
| **任务注册** | 注册/查询/按模式或分类过滤/冻结 | `TaskRegistry`, `TaskDefinition` |
| **任务运行时** | 进度、限时失败、tick 生命周期、NBT | `TaskInstance` |
| **任务分类** | 标准分类 + per-mode 自定义分类 | `TaskCategory` |
| **任务回调** | 分配/完成/移除/失败/回收/tick/可分配/进度变化 | `TaskDefinition.Builder` |
| **时间影响声明** | 停电相关轴与 delta 元数据（声明本身不执行时间修改） | `TaskDefinition.TimeImpact` |
| **方块扫描元数据** | 透视用 `scanBlocks` / `scanBlockIds`、`instinctColor` | `TaskDefinition` |
| **游戏模式** | 生命周期、胜负、任务拦截钩子 | `GameMode` |
| **模式注册与调度** | 注册、start/stop、tick、按世界查 active | `GameModeRegistry` |
| **胜负结果** | 获胜者列表 + 原因 | `WinResult` |
| **SRE 桥** | 自定义胜通知；停电启动解耦 | `GameStateProvider`, `SREGameLauncher` |
| **通用选项投票** | 非玩家 UUID 的选项投票 | `OptionVoteApi`, `VoteOption`, `VoteResult` |
| **模式→地图投票** | 大厅两阶段投票编排 | `ModeMapVoteApi`, `ModeMapVoteConfig`, `ModeMapVoteSnapshot` |
| **道具回收** | grant NBT 标记、取消路径回收 | `ItemReclaimHelper` |
| **角色覆盖** | 完整替换角色；修改名称、职业文本、最终商店、flags、生成参数与受管技能；Mod Menu 启停与冲突协调 | `RoleOverrideApi` |

---

## 3. 任务系统

### 3.1 `TaskCategory`

**职责:** 任务分类（按 `id` 相等）。标准常量覆盖 SRE 旧枚举场景；停电等模式可自建实例。

| 常量 | id | displayName | gameModeId |
|------|-----|-------------|------------|
| `MURDER` | `sre:murder` | 谋杀模式 | `sre:base` |
| `REPAIR` | `sre:repair` | 修机模式 | `sre:base` |
| `ALL` | `sre:all` | 通用任务 | `sre:base` |
| `CUSTOM` | `sre:custom` | 自定义任务 | `sre:base` |

**构造:**

```java
new TaskCategory(String id, String displayName, String gameModeId)
```

**方法:**

| 方法 | 说明 |
|------|------|
| `getId()` | 分类唯一 id |
| `getDisplayName()` | 显示名 |
| `getGameModeId()` | 所属游戏模式 id（逻辑归属，非 Registry fullId） |
| `equals` / `hashCode` | 仅比较 `id` |

**停电模式示例（本仓库）:**

```java
new TaskCategory("habitrain:blackout_good", "好人任务", "habitrain:blackout");
new TaskCategory("habitrain:blackout_bad",  "坏人任务", "habitrain:blackout");
```

---

### 3.2 `TaskDefinition`

**职责:** 不可变任务定义（元数据 + 回调）。通过 `Builder` 构建，由 `TaskRegistry` 注册。

**fullId:** `modId + ":" + taskId`（例如 `habitrain_core:pet_cat`）。

#### 3.2.1 元数据 Getter

| 方法 | 类型 | 默认 (Builder) | 说明 |
|------|------|----------------|------|
| `getFullId()` | `String` | — | `modId:taskId` |
| `getModId()` / `getTaskId()` | `String` | — | 命名空间与本地 id |
| `getDisplayName()` | `String` | `taskId` | 显示名 |
| `getCategory()` | `TaskCategory` | `ALL` | 主分类 |
| `getCustomCategory()` | `TaskCategory` | `null` | 补充分类元数据；当前查询/任务池不读取 |
| `getGameModeId()` | `String` | `"sre:base"` | 逻辑所属模式 |
| `getWeight()` | `float` | `1.0f` | 权重池权重 |
| `getBlockTypeId()` | `int` | `-1` | SRE 方块类型兼容 id；`-1` 无 |
| `getInstinctColorRGB()` | `int` | `0xB4C8C8C8` | 透视/本能色 **ARGB** |
| `canDirectlyWin()` | `boolean` | `false` | 是否可直接触发自定义胜 |
| `getScanBlocks()` | `Set<Block>` | 空 | 扫描方块（运行时 Block） |
| `getScanBlockIds()` | `Set<String>` | 空 | 扫描方块 id 字符串（如 `yuushya:white_cat`） |
| `getTimeLimit()` | `int` | `0` | 限时秒数；`0` = 不限时 |
| `canRepeat()` | `boolean` | `false` | 重复策略元数据；当前引擎不据此禁止重复 |
| `isShareProgress()` | `boolean` | `false` | 共享策略元数据；当前引擎不自动同步进度 |
| `getTags()` | `List<String>` | 空 | 标签元数据；供接入方自定义逻辑读取 |
| `getTimeImpact()` | `TimeImpact` | `null` | 停电时间影响声明；声明本身不执行修改 |

**当前生效边界：** 要让自定义分类参与 `TaskRegistry.getByCategory` 和任务池，请把该分类传给
`category(customCategory)`；`customCategory(...)` 仅保存补充元数据。每玩家动态资格使用
`canAssign(player)`。共享进度、禁止重复和标签规则需要接入方自行实现。

#### 3.2.2 `TimeImpact`

```java
public record TimeImpact(TimeAxis axis, int deltaSeconds)
```

| `TimeAxis` | 含义 |
|------------|------|
| `MAINTENANCE_OR_COUNTDOWN` | 声明增减停电倒计时/维护时间 |
| `TOTAL_TIME` | 声明增减对局总时间 |
| `RESTORE_POWER` | 声明恢复供电；动作不读取 delta |
| `TRANSIENT` | 声明瞬时停电惩罚；动作不读取 delta |

`deltaSeconds` 的正负仅对两个数值时间轴表示增加/减少。当前引擎会读取部分声明计算停电任务的
动态刷新权重，但**不会因为声明了 `TimeImpact` 就自动修改计时器**。实际效果仍须由任务的
`onComplete` 或模式逻辑显式执行。

#### 3.2.3 回调分发

| 方法 | 何时调用 | 无 handler 时 |
|------|----------|----------------|
| `onAssign(player, instance)` | 任务分配给玩家 | 无操作 |
| `onComplete(player, instance)` | 完成检测通过后 | 无操作 |
| `onRemove(player, instance)` | 任务从玩家移除 | 无操作 |
| `onFail(player, instance)` | 失败（含超时 `markFailed`） | 无操作 |
| `onReclaim(player, instance)` | **仅取消/隐藏等回收路径**（非成功完成） | 无操作 |
| `checkCompletion(player, instance)` | 完成判定 | `instance.isFulfilled()` |
| `onTick(player, instance)` | 每 tick（未完成时） | 无操作 |
| `canAssign(player, instance)` | 是否允许分配 | `true` |
| `canAssign(player)` | 无 instance 时的安全重载 | 同上，`instance=null` |
| `onProgressUpdate(player, instance, oldProgress)` | 进度变化 | 无操作 |

`TaskDefinition.onAssign` 是统一分配入口：先绑定实例归属玩家，执行定义自己的 handler，再调用当前
活动 `GameMode.onTaskAssign`。分配路径不要额外手动调用模式钩子，否则会重复触发。

`ProgressUpdateHandler`:

```java
void onProgressUpdate(Player player, TaskInstance task, int oldProgress);
```

#### 3.2.4 `TaskDefinition.Builder`

```java
new TaskDefinition.Builder(String modId, String taskId)
// 或通过 TaskRegistry.register(modId, taskId, consumer)
```

| Builder 方法 | 说明 |
|--------------|------|
| `displayName(String)` | 显示名 |
| `category(TaskCategory)` | 主分类 |
| `customCategory(TaskCategory)` | 补充分类元数据（当前引擎不用于查询/任务池） |
| `gameMode(String gameModeId)` | 逻辑模式 id |
| `weight(float)` | 权重 |
| `blockTypeId(int)` | 方块类型 id |
| `instinctColor(int argb)` | ARGB 整型 |
| `instinctColor(int r,g,b,a)` | 分量打包为 ARGB |
| `canDirectlyWin(boolean)` | 可直接获胜 |
| `scanBlocks(Block...)` | 扫描 Block 集合 |
| `scanBlockIds(String...)` | 扫描 id 字符串 |
| `timeLimit(int seconds)` | 限时 |
| `canRepeat(boolean)` | 重复策略元数据（当前不自动执行） |
| `shareProgress(boolean)` | 共享策略元数据（当前不自动执行） |
| `tags(String...)` | 标签元数据 |
| `timeImpact(TimeAxis, int deltaSeconds)` | 时间影响声明（当前不自动执行效果） |
| `onAssign` / `onComplete` / `onRemove` / `onFail` / `onReclaim` | 生命周期回调 |
| `completionChecker(BiFunction<Player,TaskInstance,Boolean>)` | 完成检测 |
| `onTick` / `canAssign` / `onProgressUpdate` | tick / 过滤 / 进度 |
| `build()` | 生成不可变 `TaskDefinition` |

---

### 3.3 `TaskInstance`

**职责:** 运行时任务实例（进度、失败/完成状态、限时计时）。

| 方法 | 说明 |
|------|------|
| `getDefinition()` | 关联定义 |
| `getFullId()` / `getName()` | 定义 fullId / displayName |
| `getProgress()` / `setProgress(int)` | 进度；变化时触发 `onProgressUpdate` |
| `getMaxProgress()` / `setMaxProgress(int)` | 最大进度；**钳制为 ≥ 1**（防 0/负导致立刻完成或永不完成） |
| `isFulfilled()` / `setFulfilled(boolean)` | 是否已结束（完成或失败都会 fulfilled） |
| `isFailed()` | 是否失败 |
| `markFailed()` | `failed=true` 且 `fulfilled=true` |
| `tick(Player)` | 每服务端 tick：限时 → 定义/模式 tick → 定义/模式完成检测 → `onComplete`/`onFail` |
| `toNbt()` / `fromNbt(CompoundTag)` | 序列化；`fromNbt` 在定义未注册时返回 `null` |

**限时:** `timeLimit > 0` 时，`elapsedTicks >= timeLimit * 20` 则 `markFailed()` + `onFail`。

**进度回调玩家:** `TaskDefinition.onAssign` 会在 handler 执行前绑定 `ownerPlayer`，因此 handler 内
调用 `setProgress` 也有玩家上下文；tick 内使用当前 player，tick 外回退到 owner。
从 NBT 恢复的实例会在恢复后的首次 tick 重新绑定玩家。

---

### 3.4 `TaskRegistry`

**职责:** 全局任务注册表（`LinkedHashMap` 保序）。

| 方法 | 说明 |
|------|------|
| `register(TaskDefinition)` | 直接注册；重复 fullId 抛 `IllegalArgumentException`；已 freeze 抛 `IllegalStateException` |
| `register(modId, taskId, Consumer<Builder>)` | Builder 便捷注册，返回定义 |
| `get(fullId)` | 查询，无则 `null` |
| `getAll()` / `getAllIds()` / `size()` / `isRegistered(fullId)` | 只读视图/统计 |
| `getByGameMode(gameModeId)` | 按 `TaskDefinition.getGameModeId()` 过滤 |
| `getByCategory(category)` | 主分类相等 **或** 主分类为 `TaskCategory.ALL`；不读取 `getCustomCategory()` |
| `freeze()` / `isFrozen()` | 冻结；`freeze` 会 `TaskPoolBuilder.invalidateAll()` |

---

## 4. 游戏模式

### 4.1 `GameMode`（接口）

**职责:** DLC 实现并注册的完整模式契约：生命周期 + 任务拦截。

#### 必选

| 方法 | 说明 |
|------|------|
| `getId()` | 模式逻辑 id（如 `habitrain:blackout`） |
| `getDisplayName()` | 显示名 |
| `getTaskCategories()` | 本模式任务分类列表 |
| `isActive(ServerLevel)` | 被动判定是否在该世界激活（Registry 缓存用） |

#### 生命周期（均有默认空实现，除 `checkWinCondition` 默认 empty）

| 方法 | 说明 |
|------|------|
| `onPreStart(level)` | 准备：地图/角色等 |
| `onStart(level)` | 正式开始 |
| `onTick(level)` | 每 tick（由 `GameModeRegistry.tickAll` 对 **ACTIVE_MODES** 调用） |
| `onPlayerJoin` / `onPlayerLeave` | 玩家进出 |
| `onTaskComplete(player, task)` | 任务完成 |
| `checkWinCondition(level)` | 显式模式每次 `onTick` 后调用；非空结果会自动 `stop` |
| `onEnd(level, result)` | 结束 |
| `onCleanup(level)` | 清理；**start 失败或 stop 时 finally 会尽量调用** |

#### 任务行为拦截

| 方法 | 说明 |
|------|------|
| `filterAvailableTasks(tasks, player)` | 每次取池时按玩家过滤完整静态候选列表；默认原样返回，返回 null 按空列表处理 |
| `onTaskAssign(player, task)` | 定义 `onAssign` 完成后调用 |
| `onTaskTick(player, task)` | 定义 `onTick` 完成后调用 |
| `onTaskProgressChange(player, task, oldProgress)` | 定义 `onProgressUpdate` 完成后调用 |
| `overrideCompletionCheck(player, task)` | 在定义 checker 后调用；非空 `Optional` **覆盖** 定义结果 |

任务侧钩子通过 `getActiveForLevel` 查找模式，因此显式 active 和被动 `isActive` 模式都可以收到。
`filterAvailableTasks` 的结果不进入跨玩家缓存；实时的单任务资格仍应放在
`TaskDefinition.canAssign(player)`。过滤器返回的非候选任务会被忽略，不能借此绕过地图/分类过滤。

---

### 4.2 `GameModeRegistry`

**职责:** 模式注册 + 按世界 active 管理。

| 方法 | 说明 |
|------|------|
| `register(modId, modeId, mode)` | fullId = `modId:modeId`；重复/已 freeze 抛异常 |
| `get(fullId)` / `getAll()` / `getAllIds()` / `isRegistered` / `size` | 查询 |
| `start(fullId, level)` | 若该世界已有 active 则抛异常；`onPreStart`+`onStart`；失败则 remove + `onCleanup` 后重抛 |
| `stop(level, WinResult)` | `onEnd`（捕获异常）+ finally `onCleanup`；invalidate 任务池缓存 |
| `stop(level)` | 等价 `stop(level, WinResult.forceEnd("管理员终止"))` |
| `tickAll(server)` | 遍历 **ACTIVE_MODES**：`onTick` 后执行 `checkWinCondition`，有结果则 `stop` |
| `getActiveForLevel(level)` | 先查 ACTIVE_MODES；否则遍历 `isActive` 并缓存 |
| `isActiveInLevel(level)` | 是否在 ACTIVE_MODES 中（**不含**被动 isActive） |
| `freeze()` / `isFrozen()` | 冻结注册 |

**主动 active vs 被动 isActive:**

- `start` 写入 `ACTIVE_MODES` → `tickAll` / 自动胜利检查 / `isActiveInLevel` 可见
- 仅实现 `isActive`、未 `start` 时，`getActiveForLevel` 仍可能返回该模式（被动缓存，start/stop 时失效）
- 被动模式可收到任务侧钩子，但不会由 `tickAll` 驱动 `onTick` 或 `checkWinCondition`

---

### 4.3 `WinResult`

**职责:** 胜负值对象。

| API | 说明 |
|-----|------|
| `new WinResult(List<UUID> winners, String reason)` | winners 为 null 时使用空列表，否则创建不可变防御性快照 |
| `singleWinner(uuid, reason)` | 单胜 |
| `noWinner(reason)` | 无胜者 |
| `forceEnd(reason)` | 强制结束（winners 空） |
| `getWinners()` / `getReason()` / `hasWinner()` | 访问器 |

---

## 5. SRE 集成抽象

这两个接口用于 **核心内部解耦**（避免 `TaskManager` / `BlackoutMode` 编译期硬绑 SRE 具体类）。DLC 通常 **不直接实现**，除非做自定义绑定层。

### 5.1 `GameStateProvider`

```java
@FunctionalInterface
void triggerCustomWin(ServerLevel level, String customWinnerId, UUID winnerPlayerId);
```

- `customWinnerId` 格式约定：`modId_taskId_win`  
- 本仓库由 `SREGameStateProvider` 注入 `TaskManager`

### 5.2 `SREGameLauncher`

```java
@FunctionalInterface
void startBlackoutGame(ServerLevel level);
```

- 本仓库 `BlackoutMode.setSreGameLauncher(SREBlackoutGameLauncher.INSTANCE)`  
- 用于在停电模式中启动 SRE 侧对局流程

---

## 6. 投票 API

### 6.1 通用选项投票

#### `VoteOption`

```java
record VoteOption(String id, String displayName)
```

- `id` 不可 null/blank  
- `displayName` 空则回退为 `id`  
- 候选项是 **字符串 id**（模式/地图等），不是玩家 UUID

#### `VoteResult`

```java
record VoteResult(String voteId, @Nullable String winnerId, Map<String, Integer> tallies, boolean randomPick)
```

| 字段 | 说明 |
|------|------|
| `voteId` | 投票实例 id |
| `winnerId` | 胜出 option id |
| `tallies` | 各 option 得票（含 0）的不可变防御性快照 |
| `randomPick` | 全员 0 票或并列最高后 **随机** 决出时为 true |

#### `OptionVoteApi`

薄包装 `OptionVoteManager`：

| 方法 | 说明 |
|------|------|
| `start(level, voteId, options, durationSeconds, onResolved)` | 启动；内部标题默认「投票」；参数无效或已有投票时返回 false |
| `cast(level, voter, optionId)` | 对当前 active 投票；`optionId == null` 表示弃票；返回请求是否被接受 |
| `isActive(level)` | 是否进行中 |
| `cancel(level)` | 取消 |

网络路径应使用内部 `OptionVoteManager.cast(..., clientVoteId, ...)` 并校验 voteId；API 的 `cast` 使用当前 level 的 `currentVoteId`。

---

### 6.2 模式 → 地图两阶段投票

#### `ModeMapVoteConfig`

单次投票覆盖项：

| 字段 | 默认 | 说明 |
|------|------|------|
| `modeDurationSeconds` | `-1` | ≤0 表示用全局 `ModeMapVoteSettings` |
| `mapDurationSeconds` | `-1` | 同上 |
| `modeIds` | `null` | null = 已注册且配置启用的全部模式 |
| `mapIds` | `null` | null = 可用地图（仍受 enable / 模式白名单过滤） |

#### `ModeMapVoteSnapshot`

```java
record ModeMapVoteSnapshot(
    String phase,              // IDLE | MODE_VOTING | MAP_VOTING | SWITCHING_MAP | STARTING_MODE
    @Nullable String selectedModeId,
    @Nullable String selectedMapId,
    int remainingSeconds
)
```

#### `ModeMapVoteApi`

| 方法 | 说明 |
|------|------|
| `start(level)` | 默认 config |
| `start(level, config)` | 自定义覆盖；全局禁用、已有投票/对局或无候选时返回 false |
| `cancel(level)` | 仅取消正在运行的模式/地图编排；无会话返回 false，不影响其他通用投票 |
| `isRunning(level)` | 是否运行中 |
| `getSnapshot(level)` | 非 null level 始终有快照，空闲时 phase=`IDLE`；null level 返回 empty |

本仓库命令入口示例：`/habi_api` 相关（见 `CommandRegistrar`）。

---

## 7. 道具回收 (`ItemReclaimHelper`)

**职责:** 任务发放的物理道具在 **取消/隐藏** 时回收，避免未完成仍白嫖强力物品。

| 常量/方法 | 说明 |
|-----------|------|
| `GRANT_TAG_KEY` | `"habitrain_grant"` — CUSTOM_DATA 中的 NBT 键 |
| `tagGrantedItem(stack, fullId)` | 给物品打 grant 标签（1.21 `DataComponents.CUSTOM_DATA`） |
| `matchesGrant(stack, fullId)` | 是否匹配标签 |
| `reclaim(player, fullId)` | 扫描主背包+装备+副手，匹配则 `setCount(0)` |
| `reclaimForTask(player, task)` | 先 `definition.onReclaim`，再按 fullId `reclaim` |

**路径约定:**

| 路径 | 是否回收 |
|------|----------|
| 成功完成 | **否**（保留道具作奖励） |
| 取消 / 隐藏 / 强制替换 / 超时失败等 | **是**（调用 reclaim 路径） |

发放时推荐：`tagGrantedItem` + 任务 `onReclaim` 中 `reclaim(player, fullId)`，或统一走 `reclaimForTask`。

---

## 8. 端到端示例

### 8.1 注册简单任务

```java
// 在 DLC ModInitializer.onInitialize() 中
TaskRegistry.register("my_dlc", "wave_hello", b -> b
    .displayName("挥手问好")
    .category(TaskCategory.MURDER)
    .gameMode("sre:base")
    .weight(1.0f)
    .instinctColor(100, 200, 255, 200)
    .onAssign((player, task) -> task.setMaxProgress(3))
    .onTick((player, task) -> {
        // 自行推进进度；达 max 后由 completionChecker 或默认 isFulfilled 完成
    })
    .completionChecker((player, task) ->
        task.getProgress() >= task.getMaxProgress())
    .onComplete((player, task) -> {
        // 奖励等
    })
);
```

### 8.2 发放可回收道具

```java
TaskRegistry.register("my_dlc", "find_tool", b -> b
    .displayName("找到工具")
    .category(TaskCategory.ALL)
    .onAssign((player, task) -> {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        ItemReclaimHelper.tagGrantedItem(tool, "my_dlc:find_tool");
        player.getInventory().add(tool);
    })
    .onReclaim((player, task) ->
        ItemReclaimHelper.reclaim(player, "my_dlc:find_tool"))
    // 成功完成不调用 onReclaim；引擎取消路径应调用 reclaimForTask
);
```

### 8.3 实现并注册 GameMode

```java
public final class ArenaMode implements GameMode {
    public static final String ID = "my_dlc:arena";
    public static final TaskCategory ARENA =
        new TaskCategory("my_dlc:arena_main", "竞技任务", ID);

    @Override public String getId() { return ID; }
    @Override public String getDisplayName() { return "竞技场"; }
    @Override public List<TaskCategory> getTaskCategories() { return List.of(ARENA); }
    @Override public boolean isActive(ServerLevel level) { /* 你的状态 */ return false; }

    @Override
    public void onStart(ServerLevel level) { /* 分配角色、清场 */ }

    @Override
    public Optional<WinResult> checkWinCondition(ServerLevel level) {
        // 通过 GameModeRegistry.start 启动后，引擎会在每次 onTick 后自动调用。
        // return Optional.of(WinResult.singleWinner(uuid, "最后一人"));
        return Optional.empty();
    }

    @Override
    public List<TaskDefinition> filterAvailableTasks(List<TaskDefinition> tasks, ServerPlayer player) {
        return tasks.stream()
            .filter(t -> ID.equals(t.getGameModeId()) || TaskCategory.ALL.equals(t.getCategory()))
            .toList();
    }
}

// onInitialize:
GameModeRegistry.register("my_dlc", "arena", new ArenaMode());
// Registry fullId = "my_dlc:arena"
// 启停: GameModeRegistry.start("my_dlc:arena", level);
```

### 8.4 通用选项投票

```java
List<VoteOption> opts = List.of(
    new VoteOption("map_a", "车站"),
    new VoteOption("map_b", "车站夜景")
);
OptionVoteApi.start(level, "my_vote_1", opts, 30, result -> {
    // result.winnerId(), result.randomPick(), result.tallies()
});
```

### 8.5 模式→地图大厅投票

```java
ModeMapVoteConfig cfg = new ModeMapVoteConfig();
cfg.modeDurationSeconds = 45;
cfg.mapDurationSeconds = 45;
// cfg.modeIds = List.of("habitrain_core:habitrain:blackout"); // 可选限制
ModeMapVoteApi.start(level, cfg);

ModeMapVoteApi.getSnapshot(level).ifPresent(snap -> {
    // snap.phase(), snap.selectedModeId(), snap.remainingSeconds()
});
```

### 8.6 停电任务时间影响声明

```java
TaskRegistry.register("habitrain_core", "add_coal", b -> b
    .displayName("加煤")
    .category(/* blackout good */)
    .gameMode("habitrain:blackout")
    .timeImpact(TaskDefinition.TimeImpact.TimeAxis.MAINTENANCE_OR_COUNTDOWN, 30)
    // 声明仅供权重/接入逻辑读取；onComplete 仍须通过受支持的计时接口显式执行效果
);
```

---

## 9. 约束与陷阱

1. **Freeze 后禁止注册** — 运行时动态注册会抛 `IllegalStateException`。  
2. **颜色是 int ARGB** — 不要用 `java.awt.Color`；可用 `instinctColor(r,g,b,a)`。  
3. **`onReclaim` ≠ `onRemove`** — `onRemove` 清效果/状态；`onReclaim` 仅取消路径回收道具；完成不 reclaim。  
4. **`setMaxProgress` 最小为 1** — 传入 0/负数会被抬到 1。  
5. **Registry fullId vs `getId()`** — `start`/`get` 用 `modId:modeId`；任务 `gameMode(...)` 常用逻辑 id（如 `habitrain:blackout`）。两边不要混用。  
6. **每 level 同时仅一个 ACTIVE 模式** — `start` 在已有 active 时失败。  
7. **`tickAll` 只 tick ACTIVE_MODES** — 纯被动 `isActive` 不会被 `tickAll` 驱动。  
8. **玩家过滤不缓存** — `filterAvailableTasks` 每次按玩家执行；频繁变化的单任务资格优先放在 `canAssign(player)`。
9. **`TaskRegistry.getByCategory`** — 主分类为 `ALL` 的任务会出现在任意查询结果中；`customCategory` 不参与查询。
10. **部分 Builder 字段是元数据** — `canRepeat`、`shareProgress`、`customCategory`、`tags` 不会被当前引擎自动执行。
11. **`TimeImpact` 不自动改时间** — 声明可参与权重计算，但实际计时效果仍需任务/模式逻辑执行。
12. **旧文档** — `docs/使用教程.md` 仍可能写 `habitrain_taskapi` / `HabiTask*`；以本手册与源码为准。
13. **公开 API 边界** — 不要依赖 `TaskManager`、`OptionVoteManager` 等内部类；优先用本包 `*Api` / `*Registry`。

---

## 10. 类索引

| 类型 | 种类 | 一句话 |
|------|------|--------|
| `TaskCategory` | class | 任务分类 + 标准常量 |
| `TaskDefinition` | class | 任务定义 + Builder + TimeImpact |
| `TaskDefinition.ProgressUpdateHandler` | interface | 进度回调 |
| `TaskDefinition.TimeImpact` | record | 停电时间影响声明 |
| `TaskDefinition.TimeImpact.TimeAxis` | enum | 时间轴 |
| `TaskInstance` | class | 运行时实例 |
| `TaskRegistry` | class | 任务注册中心 |
| `GameMode` | interface | 游戏模式契约 |
| `GameModeRegistry` | class | 模式注册与调度 |
| `WinResult` | class | 胜负结果 |
| `GameStateProvider` | interface | SRE 自定义胜 |
| `SREGameLauncher` | interface | SRE 停电启动 |
| `VoteOption` | record | 投票选项 |
| `VoteResult` | record | 选项投票结果 |
| `OptionVoteApi` | class | 通用选项投票 API |
| `ModeMapVoteConfig` | class | 模式地图投票配置 |
| `ModeMapVoteSnapshot` | record | 模式地图投票快照 |
| `ModeMapVoteApi` | class | 模式地图投票 API |
| `ItemReclaimHelper` | class | 任务道具 grant/回收 |

---

## 11. 角色替换与修改 API

> **公开包:** `com.habitrain.core.api.role`、`com.habitrain.core.api.role.patch`、`com.habitrain.core.api.role.book`
> **入口:** `RoleOverrideApi`  
> **适配基线:** Minecraft 1.21.1、Fabric、Java 21、SRE 4.3.0、HabiTrain Core 2.0.0
> **文档更新:** 2026-07-26

### 11.1 职责与行为

本 API 供 DLC/附属模组声明对已注册 SRE 角色的替换或调整。接入模组只提交定义；是否启用、冲突裁决、配置持久化、服务端权威状态和客户端刷新由 core 管理。

| 类型 | 角色 ID | 行为 |
|------|---------|------|
| `REPLACE` | 新角色使用新的 `provider_mod:role_name` | 生效时目标角色从分配池、角色介绍列表/书和命令角色 ID 中隐藏，新角色取代目标 |
| `MODIFY` | 保留目标角色 ID | 对名称、颜色、详细/简短职业说明、商店、初始物品、flags、生成参数、受管技能以及标准 SRE/停电胜利条件应用可选补丁 |

#### 类型判定原则

`REPLACE` 与 `MODIFY` 按“职业身份和完整行为由谁拥有”判定，不按修改代码量、
功能数量或需求名称中的“改”“大改”判定。

| 需求特征 | 应选类型 |
|----------|----------|
| 需要保留上游职业 ID、对象身份、CCA 组件、事件处理器、商店购买回调、HUD、职业书或其他模组的身份判断 | `MODIFY` |
| 新增被动，修改价格、冷却、数值、初始物品、技能或阵营 flags，同时继续使用上游系统 | `MODIFY` |
| 提供一个具有接入模组自有 ID 的全新 `SRERole`，有意隐藏原职业，并由接入模组完整承担所需机制与兼容桥接 | `REPLACE` |
| 职业完全不变 | 不注册任何覆盖定义 |

因此，“大改”也可以而且经常应该使用 `MODIFY`。例如，一个契约职业即使同时
改变阵营、初始武器、商店、攻击限制、结算规则和技能，只要仍需上游组件、
冷却、HUD、职业书或胜利逻辑按原职业 ID 识别，就应保留原对象并使用
`MODIFY`。阵营变更可以通过 `flagsPatch` 完成，技能可通过
`managedSkillPatch` 管理，其他事件、tick、网络接收器和 Mixin 则必须按
11.10 节使用 `RoleOverrideApi.isModified(targetId)` 门控。

选择 `REPLACE` 前，必须在实际依赖版本的源码或 JAR 中搜索对上游职业常量、
对象和 ID 的精确比较。替换角色拥有不同 ID 和对象，这些调用链不会自动识别
新角色；接入模组必须明确重做或桥接全部仍需保留的路径，否则应改用
`MODIFY`。

不要为同一目标把一个改动拆成同时启用的 `REPLACE` 与 `MODIFY`。Engine 会
把它们判为冲突并使两者都不生效。Mod Menu 显示的真实类型直接来自
`registerReplace(...)` 或 `registerModify(...)`；`displayName` 和
`customTypeLabel` 只能补充说明，不能改变“替换/调整”类型。

关键约束：

- 同一目标同时只能有一个已启用定义。
- 同目标多个已启用 REPLACE、多个已启用 MODIFY，或 REPLACE 与 MODIFY 并存时，全部不生效并显示冲突。
- core 不从 `TMMRoles` 物理删除角色；所有实时结果以 core 的有效快照与过滤结果为准。
- 开关变化不重写已经分配到玩家身上的当前职业，只影响后续查询、展示和分配。

### 11.2 接入依赖

当前若通过本地 jar 接入，在附属模组的 `build.gradle` 中配置：

```groovy
repositories {
    flatDir { dirs "libs" }
}

dependencies {
    modImplementation files("libs/habitrain_core-2.0.0.jar")
    modImplementation files("libs/star_rail_express-4.3.0.jar")
}
```

附属模组的 `fabric.mod.json` 必须声明加载顺序，并安装在服务端和所有客户端：

```json
{
  "environment": "*",
  "depends": {
    "fabricloader": ">=0.18.2",
    "minecraft": "~1.21.1",
    "java": ">=21",
    "fabric-api": "*",
    "habitrain_core": ">=2.0.0",
    "starrailexpress": "*"
  }
}
```

客户端也必须安装接入模组，否则无法构造相同的角色定义、角色书内容、命令建议、名称、颜色、图标和技能显示。

### 11.3 注册生命周期

在附属模组的公共 `ModInitializer.onInitialize()` 中调用 `registerReplace` / `registerModify`。core 在 `SERVER_STARTED` 冻结注册表，冻结后注册会抛 `IllegalStateException`。

正确顺序：

1. `habitrain_core` 初始化公共注册表。
2. 依赖 core 的附属模组在自己的 `onInitialize()` 提交定义。
3. 服务端启动后 core 冻结注册表、加载权威配置并重建有效快照。
4. 后续 Mod Menu 只改变启用状态，不允许运行期新增定义。

提交定义前，必须使用实际安装的依赖源码/JAR 核对目标；运行时核对只能在所有
模组入口执行完成后进行。**不得**在附属模组的 `onInitialize()` 中调用
`TMMRoles.getRole(TARGET)` 并因返回 null 而抛异常：目标所属模组此时可能尚未
完成 `TMMRoles` 注册，即使依赖声明正确也会误判并让游戏启动崩溃。

附属模组应在 `onInitialize()` 中无条件提交定义，由 core 在
`SERVER_STARTED` 重建有效快照时统一校验目标。不存在的目标会成为
`INVALID` 条目，并通过 `RoleOverrideEntry.statusMessage()` 和 Mod Menu
显示原因，不会阻止游戏启动。不得从翻译键、`assets/<namespace>/`、Java
包名或兼容模组附带的资源推断角色归属，也不得静默改用另一个 namespace。

### 11.4 通用字段与稳定条目 ID

REPLACE 与 MODIFY Builder 的公共元数据：

| 方法 | 必需 | 说明 |
|------|------|------|
| `sourceModId(String)` | 是 | 必须等于接入模组的 `fabric.mod.json` ID；core 会校验该 mod 已加载 |
| `entryKey(String)` | 强烈建议 | 接入模组维护的稳定、非本地化 key；用于持久化和逐项开关 |
| `displayName(Component)` | 是 | Mod Menu 中此接入条目的名称，不等同于游戏内角色名 |
| `description(Component)` | 否 | Mod Menu 说明 |
| `icon(ResourceLocation)` | 否 | 预留的接入条目资源 ID；当前 Mod Menu 列表尚不绘制图标 |
| `customTypeLabel(String)` | 否 | 接入模组自定义说明，如“完全替换”“商店平衡调整” |
| `targetRoleId(ResourceLocation)` | 是 | 被替换/调整的真实角色 ID |

`entryKey` 必须是合法的 `ResourceLocation` path 片段，发布后必须保持稳定。修改它会使已有配置被视为新条目。同一接入模组若为同一目标提供多个候选 MODIFY，必须给每个候选设置不同的 `entryKey`；重复的最终 entry ID 会在注册时被拒绝。

为兼容旧接入，REPLACE 省略 `entryKey` 时使用替换角色 path，MODIFY
省略时使用目标角色 path。新接入仍应显式填写，避免以后新增候选时改变
配置身份。

新角色 ID 统一通过 core 的 helper 构造，结果为标准
`source_mod_id:role_name`：

```java
ResourceLocation roleId =
        RoleOverrideApi.roleId("shadow_roles", "shadow_killer");
```

需要与 core 使用完全相同的持久化 ID 时，调用：

```java
String id = RoleOverrideApi.getEntryId(definition);
```

不要在附属模组中复制内部 ID 拼接公式。

### 11.5 REPLACE 完整示例

```java
package com.example.shadowroles;

import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import com.habitrain.core.api.role.book.RoleBookContent;
import com.habitrain.core.api.role.book.RoleBookPage;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ShadowRolesMod implements ModInitializer {
    public static final String MOD_ID = "shadow_roles";
    private static final ResourceLocation TARGET =
            ResourceLocation.parse("sre:killer");

    private static final SRERole SHADOW_KILLER = new NormalRole(
            RoleOverrideApi.roleId(MOD_ID, "shadow_killer"),
            0xFF5A3A8A,
            false,
            true,
            SRERole.MoodType.FAKE,
            Integer.MAX_VALUE,
            true
    ).setDefaultMax(1);

    @Override
    public void onInitialize() {
        RoleSkill.register(
                SHADOW_KILLER,
                RoleSkill.skill(
                        ResourceLocation.fromNamespaceAndPath(MOD_ID, "shadow_step"),
                        "skill.shadow_roles.shadow_step",
                        context -> {
                            // 执行成功返回 true，才会消耗冷却。
                            return true;
                        }
                ).cooldownSeconds(30).showOnHud(true).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(MOD_ID)
                .entryKey("shadow_killer")
                .displayName(Component.literal("暗影杀手替换"))
                .description(Component.literal("以暗影杀手替换原版杀手"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(SHADOW_KILLER)
                .roleBookContent(RoleBookContent.of(
                        RoleBookPage.of(
                                Component.literal("职业介绍"),
                                Component.literal("暗影杀手完全取代原版杀手。")
                        ),
                        RoleBookPage.of(
                                Component.literal("技能与机制"),
                                Component.literal("使用暗影步快速接近目标。"),
                                Component.literal("技能成功后进入 30 秒冷却。")
                        )
                ))
                .build());
    }
}
```

REPLACE 特有规则：

- `replacementRole.identifier()` 必须存在，且 namespace 必须与 `sourceModId` 相同。
- 通常无需调用 `replacementId(...)`；若设置，它必须与
  `replacementRole.identifier()` 完全相同。
- 不要调用 `TMMRoles.registerRole()`；条目首次生效时由 core 注册新角色。
- 直接保存 `new NormalRole(...)` 构造结果并提交给 `replacementRole(...)`。
  提前注册会绕过 core：无效或初始停用的替换角色仍可能泄漏进 SRE 原始角色表。
- 新角色若依赖 CCA，附属模组仍需自行注册组件、配置 `cardinal-components` entrypoint/metadata，并在提交前 `setComponentKey(...)`。
- 附属模组负责角色名、技能名、图标等资源与翻译。
- `roleBookContent(...)` 可选；提供后会完整替换该职业的全部右侧职业书页。

### 11.6 MODIFY 补丁与完整示例

所有补丁均可选：

| Builder 方法 | 接口 | 精确语义 |
|--------------|------|----------|
| `namePatch` | `NamePatch` | 替换 `SRERole.getName()` |
| `colorPatch` | `ColorPatch` | 替换 `SRERole.getColor()`；颜色为 `int ARGB` |
| `descriptionPatch` | `RoleTextPatch` | 替换 `SRERole.getDescription()` 返回的职业详细说明 |
| `simpleDescriptionPatch` | `RoleTextPatch` | 替换职业介绍卡片的简短说明，并在生效期间令 `hasSimpleDescription()` 返回 true |
| `shopPatch` | `ShopPatch` | 在 SRE 完成最终商店解析前，替换 `SRERole.getShopEntries()` 的结果 |
| `shopTransform` | `ShopTransform` | 变换 SRE 已完成解析的最终商店列表，包括角色、自定义配置或默认来源的条目 |
| `defaultItemsPatch` | `DefaultItemsPatch` | 完整替换初始物品列表 |
| `flagsPatch` | `FlagsPatch` | 仅覆盖输出对象中设置为非 null 的 flags |
| `spawnInfoPatch` | `SpawnInfoPatch` | 仅覆盖输出对象中设置为非 null 的生成参数 |
| `managedSkillPatch` | `ManagedSkillPatch` | 按指定模式追加、同 ID 替换或完整替换统一技能；停用/切换时恢复捕获的基线 |
| `skillRegistrar` | `SkillRegistrar` | 仅保留源码/二进制兼容；使用它的条目会标记为 `INVALID`，回调不会执行 |
| `winConditionHook` | `WinConditionHook` | 参与标准 SRE 谋杀与 habitrain_core 停电模式胜利检查；返回 null 表示继续默认检查 |
| `roleBookAppendix` / `roleBookAppendices` | `RoleBookPage` | 保留原职业书，并在最后追加一页/多页接入说明 |

```java
package com.example.civilianplus;

import com.habitrain.core.api.role.ModifyRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import com.habitrain.core.api.role.book.RoleBookPage;
import com.habitrain.core.api.role.patch.ManagedSkillPatch;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.game.KillerKnifeShopEntry;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class CivilianPlusMod implements ModInitializer {
    public static final String MOD_ID = "civilian_plus";
    private static final ResourceLocation TARGET =
            ResourceLocation.parse("sre:civilian");

    @Override
    public void onInitialize() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(MOD_ID)
                .entryKey("armed_civilian")
                .displayName(Component.literal("武装平民调整"))
                .description(Component.literal("调整名称、颜色、物品、商店与技能"))
                .customTypeLabel("属性调整")
                .targetRoleId(TARGET)
                .namePatch((original, server) ->
                        Component.literal("武装平民"))
                .colorPatch((original, server) -> 0xFF35C759)
                .descriptionPatch((original, baseline) ->
                        Component.translatable(
                                "role.civilian_plus.armed_civilian.description"))
                .simpleDescriptionPatch((original, baseline) ->
                        Component.translatable(
                                "role.civilian_plus.armed_civilian.simple_description"))
                .defaultItemsPatch((original, server) ->
                        List.of(new ItemStack(Items.IRON_SWORD)))
                .shopTransform((original, server, resolvedEntries) -> {
                    List<ShopEntry> out = new ArrayList<>(resolvedEntries);
                    out.add(new KillerKnifeShopEntry(100));
                    return out;
                })
                .flagsPatch((original, server, out) -> {
                    out.isInnocent = true;
                    out.canUseKiller = true;
                    out.canUseInstinct = true;
                })
                .spawnInfoPatch((original, server, out) -> {
                    out.defaultMax = 2;
                    out.defaultEnableNeededPlayerCount = 6;
                })
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                ResourceLocation.fromNamespaceAndPath(
                                        MOD_ID, "civilian_boost"),
                                "skill.civilian_plus.civilian_boost",
                                context -> true
                        ).cooldownSeconds(60).showOnHud(true).build()
                ))
                .roleBookAppendix(RoleBookPage.of(
                        Component.literal("修改说明"),
                        Component.literal("现在会获得铁剑，并可购买杀手刀。"),
                        Component.literal("新增强化技能，冷却为 60 秒。")
                ))
                .build());
    }
}
```

`KillerKnifeShopEntry` 在当前 SRE 4.3.0 的构造契约为单个价格参数，例如 `new KillerKnifeShopEntry(100)`。

#### 职业文本补丁

职业介绍界面的三类文本并不等价：

- `descriptionPatch` 修改目标职业原有的详细说明页；回调接收已经解析完成的基线 `Component`，可在基线上包装或直接替换。
- `simpleDescriptionPatch` 修改职业介绍卡片上的简短说明。条目生效时，core 同时让 `hasSimpleDescription()` 返回 true，因此原职业即使没有简短说明，也会显示接入模组提供的内容。
- `roleBookAppendix` / `roleBookAppendices` 新增独立的右侧文本页签，不会替换原有详细说明页。

两个 `RoleTextPatch` 回调都接收原 `SRERole` 与当前基线文本，不接收服务端实例，并且必须返回非 null `Component`。正式内容应优先使用 `Component.translatable(...)`，在接入模组的所有受支持 `lang/*.json` 中提供完整职业介绍。

#### 商店补丁的执行阶段

应按需求选择商店接口：

- `shopPatch` 适合接入模组有意接管目标职业自身的 `getShopEntries()`。它在 SRE 合并角色商店、自定义配置与默认商店之前执行，不表示“最终界面只有这些条目”。
- `shopTransform` 在 SRE 已完成最终商店解析后执行，适合保留上游结果并追加、删除、替换或改价。传入的 `resolvedEntries` 是不可变副本，必须先复制到新列表；回调必须返回非 null 列表，core 会再次保存副本。
- `shopTransform` 的 `MinecraftServer` 参数可能为 null，因为客户端也可能解析商店。
- 若同时配置两者，`shopTransform` 后执行，并能观察到 `shopPatch` 对最终解析结果造成的影响。只有确实需要这种分阶段语义时才应同时使用。

增量修改价格或追加物品的典型写法：

```java
.shopTransform((original, server, resolvedEntries) -> {
    List<ShopEntry> out = new ArrayList<>(resolvedEntries);
    out.add(new KillerKnifeShopEntry(100));
    return out;
})
```

### 11.7 职业书内容 API

公开数据模型：

| 类型/方法 | 用途 |
|-----------|------|
| `RoleBookPage(Component title, List<Component> paragraphs)` | 一个可滚动文本页；标题同时作为右侧页签标题 |
| `RoleBookPage.of(title, paragraphs...)` | 便捷创建一个或多个段落的页面 |
| `RoleBookContent(List<RoleBookPage> pages)` | REPLACE 的完整职业书页集合 |
| `RoleBookContent.of(pages...)` | 按参数顺序创建完整职业书 |
| `ReplaceRoleDefinition.Builder.roleBookContent(...)` | 声明替换职业的全部职业书内容 |
| `ModifyRoleDefinition.Builder.descriptionPatch(...)` | 修改原有详细说明页，不新增页签 |
| `ModifyRoleDefinition.Builder.simpleDescriptionPatch(...)` | 修改职业介绍卡片上的简短说明 |
| `ModifyRoleDefinition.Builder.roleBookAppendix(...)` | 在原职业书最后追加一页 |
| `ModifyRoleDefinition.Builder.roleBookAppendices(...)` | 按集合顺序追加多页 |

精确行为：

- 生效的 REPLACE 若提供 `roleBookContent`，core 会清空上游为该角色生成的全部右侧内容页，并只按声明顺序显示接入模组提供的页面。
- REPLACE 未提供 `roleBookContent` 时，保留 SRE 对替换后角色正常生成的职业书页面。
- 生效的 MODIFY 可用 `descriptionPatch` 补齐或替换上游详细说明，用 `simpleDescriptionPatch` 补齐介绍卡片摘要；二者都随条目停用恢复基线。
- 生效的 MODIFY 保留目标角色全部原职业书页面，并把 `roleBookAppendix` / `roleBookAppendices` 声明的页面追加到最下方（右侧页签末尾）。
- 页面内容只在对应条目状态为 `ACTIVE` 时应用。Mod Menu 开关、冲突裁决或配置同步改变有效快照后，当前已打开的职业介绍书会立即重建；停用后恢复上游内容。
- Core 会在上游 `RoleIntroduceScreen` 每次初始化和构建页签时重新过滤角色并解析当前选择，因此稍后新打开的职业书也必须显示替换对象，而不是重新出现目标原对象。
- `Component.literal(...)` 和 `Component.translatable(...)` 均可使用，样式与翻译会保留；段落会由 core 根据书页宽度自动换行和滚动。
- 当前稳定接口只提供文本页，不暴露 SRE 私有的商店、物品或关联角色交互页实现。需要这类交互时应继续通过角色本身的商店/物品 API 表达，而不是引用 core 的客户端内部类。
- `RoleBookPage` 至少需要一个非 null 段落；`RoleBookContent` 至少需要一页。构造空内容会抛 `IllegalArgumentException`。

附属模组仍必须同时安装在服务端和客户端。定义由公共入口注册，实际书页渲染仅在客户端执行；不要从 API 数据类引用客户端类型。

职业卡上的阵营名称、分类和图标仍由替换后 `SRERole` 的 flags 计算。接入模组必须在 `replacementRole(...)` 提交前正确设置 `isInnocent`、`canUseKiller`、`setNeutrals(...)`、`setNeutralForKiller(...)` 等字段。例如“杀手中立”至少需要 `setNeutrals(true)` 与 `setNeutralForKiller(true)`；Core 负责让上游页面读取替换对象，但不会猜测接入模组想要的阵营。

### 11.8 物理端、nullable、flags 与技能守卫

名称、颜色等角色方法会在物理客户端用于角色介绍 UI。补丁回调的 `MinecraftServer` 参数可能为 null；显示补丁必须客户端安全：

```java
.namePatch((original, server) -> {
    if (server == null) {
        return Component.literal("客户端安全名称");
    }
    return Component.literal("服务端名称");
})
```

`FlagsPatch.MutableFlagsPatch` 当前支持以下 nullable 字段：

| 字段 | 作用 |
|------|------|
| `isInnocent` | 平民阵营标记 |
| `canUseKiller` | 杀手能力/武器权限标记 |
| `isNeutrals` | 中立职业标记 |
| `isVigilanteTeam` | 警察阵营标记 |
| `isNeutralForKiller` | 对杀手侧按中立处理 |
| `isNeutralForInnocent` | 对平民侧按中立处理 |
| `canUseInstinct` | 是否可使用杀手直觉 |
| `instinctNightVision` | 杀手直觉期间是否获得夜视 |
| `canSeeTeammateKiller` | 是否可通过直觉看到杀手队友 |

未设置的字段保持 core 捕获的基线；条目停用或切换后恢复全部基线 flags。

`SpawnInfoPatch.MutableSpawnInfoPatch` 当前支持以下 nullable 字段：

| 字段 | 作用 |
|------|------|
| `defaultMax` | 默认最大生成数量 |
| `defaultEnableChance` | 默认启用概率 |
| `defaultEnableNeededPlayerCount` | 默认启用所需玩家数 |
| `defaultEnableMaxPlayerCount` | 默认启用的最大玩家数限制 |

同样只有非 null 字段覆盖基线，条目停用或切换后恢复基线生成参数。

使用 `managedSkillPatch` 时，core 会在首次激活时保存目标角色的统一技能定义，并在条目停用或切换到另一条目时恢复该基线。合并模式如下：

| `ManagedSkillPatch.Mode` | 构造方式 | 生效期间的结果 |
|--------------------------|----------|----------------|
| `APPEND` | `.managedSkillPatch(original -> definitions)` | 基线技能之后追加受管技能 |
| `REPLACE_MATCHING_IDS` | `ManagedSkillPatch.replaceMatchingIds(...)` | 删除与受管技能同 ID 的基线定义，保留其余基线，再追加受管定义 |
| `REPLACE_ALL` | `ManagedSkillPatch.replaceAll(...)` | 只保留受管定义；传入空列表可在生效期间移除目标的全部统一技能 |

覆盖上游同 ID 技能而保留其他技能时，应使用：

```java
.managedSkillPatch(ManagedSkillPatch.replaceMatchingIds(original -> List.of(
        RoleSkill.skill(
                ResourceLocation.parse("sre:upstream_skill_id"),
                "skill.civilian_plus.upstream_skill_override",
                context -> true
        ).cooldownSeconds(30).showOnHud(true).build()
)))
```

回调必须返回非 null 列表，最终有效列表中的技能 ID 必须唯一。`APPEND` 复用上游 ID 会形成重复并使条目无效；此场景应改用 `REPLACE_MATCHING_IDS`。受管列表内部存在重复 ID 时，三种模式都会判定无效。

`skillRegistrar` 只为旧代码保留源码/二进制兼容。由于其单向回调无法安全撤销，Engine 会把使用它的条目标记为 `INVALID`，且不会执行回调；旧接入必须迁移到 `managedSkillPatch`。

`winConditionHook` 同时接入标准 SRE 谋杀模式和 habitrain_core 停电模式。
为保持 API 兼容，其上下文类型仍名为 `BlackoutWinCheckContext`，但标准 SRE
桥也会传入该类型。core 仅在目标角色实际分配到本局时调用 hook；返回 null
表示继续原胜利判定。

| `BlackoutWinCheckContext` 字段 | 说明 |
|-------------------------------|------|
| `level` | 当前服务端世界 |
| `targetRole` | 当前 MODIFY 的目标 SRE 角色 |
| `roleIsModified` | 目标是否处于修改状态 |
| `roleIsReplaced` | 目标是否处于替换状态 |

当前胜利 hook 只来自生效的 MODIFY 条目，因此现有两个桥传入
`roleIsModified=true`、`roleIsReplaced=false`；`roleIsReplaced` 为兼容扩展保留。

### 11.9 Mod Menu、权限、持久化与冲突

“角色覆盖”页面显示：

- core 判定的真实类型“替换/调整”；
- 接入模组 ID 与 `customTypeLabel`；
- 目标角色 ID；REPLACE 同时显示替换后 ID；
- 接入条目名称、说明和有效状态；
- 全局开关与逐条目开关；
- 冲突横幅。

接入模组只能自定义附加标签，不能把真实 REPLACE 伪装成 MODIFY，反之亦然。

远程服务器编辑要求 permission level 4。客户端页面先只读判断，服务端收到 C2S 后再次校验。合法点击的流程为：

```
点击开关
  ├── 客户端立即更新内存配置并重建本地有效快照
  ├── 立即保存；联机 OP 同时发送完整配置到服务端
  ├── 服务端合并、持久化并重建权威快照
  └── 服务端广播完整配置，客户端应用并刷新已打开页面
```

只有“当前已启用”的同目标定义参与冲突计数。启用一个候选时，Mod Menu 会停用同目标的其他候选；随后冲突应清除。配置保存在 `config/habitrain_core.json` 的 `roleOverrides` 段。

### 11.10 运行时查询

```java
ResourceLocation killer = ResourceLocation.parse("sre:killer");

boolean replaced = RoleOverrideApi.isReplaced(killer);
boolean modified = RoleOverrideApi.isModified(killer);

// 未生效时返回 null。
SRERole replacement = RoleOverrideApi.getReplacement(killer);
ModifyRoleDefinition modify = RoleOverrideApi.getActiveModify(killer);

// 返回全部已注册定义及当前引擎产生的 ACTIVE/DISABLED/CONFLICT/INVALID 状态。
Collection<RoleOverrideEntry> entries =
        RoleOverrideApi.getEffectiveEntries();
```

查询结果是当前物理端的最近有效快照。服务端结果是游戏逻辑权威；客户端结果用于展示与建议。
`OverrideStatus.PENDING` 是保留枚举值，当前 Engine 不会生成该状态。

接入模组自行注册的 Fabric 事件、tick、网络接收器和 Mixin 不属于 core
可自动撤销的声明式补丁。每条外部行为路径都必须先检查有效状态，并确认
玩家当前确实持有目标角色：

```java
ServerTickEvents.END_SERVER_TICK.register(server -> {
    if (!RoleOverrideApi.isModified(TARGET)) {
        return;
    }
    // 执行接入模组自己的调整逻辑。
});
```

否则 Mod Menu 虽会显示已停用，但无条件注册的外部逻辑仍会运行。

### 11.11 限制与兼容注意事项

1. 注册必须发生在公共 `onInitialize()`，且附属模组必须声明对 core 的依赖。
2. REPLACE/MODIFY 开关不会改写已经分配给在线玩家的本局角色。
3. 角色不会从 `TMMRoles` 物理删除；不要直接检查原始全局 Map 来判断有效角色。
4. `shopPatch` 替换角色自身的商店来源，但 SRE 后续仍可合并自定义/默认来源；若要处理最终列表，应使用 `shopTransform`。`defaultItemsPatch` 仍是完整替换。
5. `WinConditionHook` 同时接入标准 SRE 谋杀和停电模式，但兼容上下文类型名仍为 `BlackoutWinCheckContext`。
6. 技能调整必须使用 `managedSkillPatch` 并选择正确合并模式；使用旧 `skillRegistrar` 的条目不会生效。
7. 服务端参数可能为 null，显示补丁不得无条件解引用。
8. 改动已经发布的 `entryKey` 会丢失原逐项配置关联。
9. `getEffectiveEntries()` 返回所有已注册定义及当前状态；使用 `status()` 判断是否真正生效。
10. core 内部 `role.override`、`config`、`client`、`network` 包不是第三方稳定 API。
11. 外部事件/tick/packet/mixin 必须使用 `isModified(target)` 门控；core
    不能自动注销接入模组自行注册的监听器。
12. 职业书公开接口目前只支持由 `Component` 组成的文本页；不要依赖
    `com.habitrain.core.client` 下的渲染实现。

### 11.12 第三方接入验证清单

1. 使用 Java 21 编译附属模组。
2. 用完全相同的 mod 集合启动专用服务端与客户端。
3. 确认页面显示来源 mod、真实类型、自定义标签、目标/替换 ID 和说明。
4. 不关闭 Mod Menu 直接点击开关，确认服务端立即记录配置更新。
5. REPLACE 生效时，确认原 ID 不再进入角色分配池、角色书和命令建议。
6. 确认替换后 ID 在上述三处出现。
7. 停用后确认有效列表恢复。
8. 同目标同时启用两个定义，确认二者冲突且均不生效。
9. 只启用一个候选，确认其他候选停用、冲突横幅消失。
10. 用非 OP 客户端确认页面只读；服务端仍拒绝伪造的更新包。
11. 重启服务端，确认全局与逐项开关持久化。
12. 验证 REPLACE 的原书页全部消失且只显示接入内容；验证 MODIFY 的详细说明、简短说明与附加页三条路径，附加页应位于原页签末尾。
13. 保持职业介绍书打开并切换 Mod Menu 开关，确认书页与两类说明立即恢复/应用。
14. 分别验证 `shopPatch` 的角色级替换和 `shopTransform` 对最终商店的变换，覆盖自定义/默认商店来源。
15. 分别验证受管技能三种模式，尤其是同 ID 替换、重复 ID 拒绝与停用后基线恢复。
16. 在专用服务端分别验证名称、颜色、商店、物品、flags、生成参数、技能，并在标准 SRE 谋杀与停电两种模式验证胜利条件。

### 11.13 内部事件流（调试参考）

```
Mod 初始化
  ├── habitrain_core 初始化 RoleOverrideRegistry
  └── 各接入 mod 在 onInitialize() 注册定义

SERVER_STARTED
  ├── 冻结 RoleOverrideRegistry
  ├── 加载 habitrain_core.json
  └── RoleOverrideEngine.rebuild()
        ├── 过滤全局/逐项停用定义
        ├── 校验目标与冲突
        ├── 首次注册有效 REPLACE 角色
        ├── 协调有效 MODIFY 的受管技能并在停用时恢复基线
        └── 原子发布 EffectiveSnapshot
```

### 11.14 类索引

| 类型 | 说明 |
|------|------|
| `RoleOverrideApi` | 注册入口、稳定 entry ID 和运行时查询 |
| `ReplaceRoleDefinition` | REPLACE 定义与 Builder |
| `ModifyRoleDefinition` | MODIFY 定义与 Builder |
| `RoleBookPage` | 服务端安全的职业书文本页 |
| `RoleBookContent` | REPLACE 的完整职业书页集合 |
| `RoleOverrideEntry` | 全部注册定义的状态视图 |
| `RoleOverrideKind` | `REPLACE` / `MODIFY` |
| `OverrideStatus` | `ACTIVE` / `CONFLICT` / `DISABLED` / `INVALID`；`PENDING` 为保留值，当前不产生 |
| `NamePatch` | 名称补丁 |
| `ColorPatch` | ARGB 颜色补丁 |
| `RoleTextPatch` | 详细说明与简短说明补丁；接收原角色和已解析基线文本 |
| `ShopPatch` | 最终商店解析前的角色商店来源替换 |
| `ShopTransform` | 对最终已解析商店列表进行增量或整体变换 |
| `DefaultItemsPatch` | 完整初始物品列表补丁 |
| `FlagsPatch` | 可选 flags 补丁 |
| `SpawnInfoPatch` | 可选生成参数补丁 |
| `ManagedSkillPatch` | 可启停并恢复基线的受管技能定义与模式工厂 |
| `ManagedSkillPatch.Mode` | `APPEND` / `REPLACE_MATCHING_IDS` / `REPLACE_ALL` |
| `SkillRegistrar` | 仅兼容旧签名；使用它的条目会无效 |
| `WinConditionHook` | 标准 SRE 谋杀与停电胜利条件回调 |
| `BlackoutWinCheckContext` | 兼容名称；标准 SRE 与停电共用的胜利检查上下文 |

---

## 附录 A — 任务 tick 流水线（引擎侧约定）

```
TaskInstance.tick(player)
  ├─ 若 fulfilled → return
  ├─ 绑定 owner / progressUpdatePlayer
  ├─ timeLimit 超时 → markFailed + onFail → return
  ├─ definition.onTick
  ├─ activeMode.onTaskTick
  ├─ definition.checkCompletion
  ├─ activeMode.overrideCompletionCheck（非空则覆盖上一结果）
  └─ 最终为 true → fulfilled + definition.onComplete
```

分配时由 `TaskDefinition.onAssign` 先绑定 owner、执行定义 handler，再调用
`GameMode.onTaskAssign`。`setProgress` 变化时先执行定义的 `onProgressUpdate`，再执行模式的
`onTaskProgressChange`。这些模式钩子统一由引擎派发，调用方不要重复手动调用。

---

## 附录 B — 相关内部文档（非 API 契约）

| 路径 | 说明 |
|------|------|
| `AGENTS.md` | 仓库代理说明、命令、网络表 |
| `docs/superpowers/guides/blackout-task-writing-guide.md` | 停电交互任务编写习惯 |
| `docs/superpowers/specs/2026-06-28-gamemode-api-design.md` | GameMode 历史设计 |
| `docs/使用教程.md` | **可能过时**，优先本手册 |

---

*文档生成自 `src/main/java/com/habitrain/core/api` 源码；若 API 变更请同步更新本文件。*
