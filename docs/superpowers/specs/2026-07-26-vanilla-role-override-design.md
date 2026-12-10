# 哈比列车原版职业修改 — 设计文档

> **模组 ID:** `vanilla_override`  
> **平台:** Minecraft 1.21.1 · Fabric · Java 21  
> **依赖:** `habitrain_core >= 2.0.0`, `starrailexpress >= 4.3.0`, `habi_role_port >= 1.0.0`  
> **日期:** 2026-07-26

---

## 1. 架构概览

创建新 Fabric 模组 `vanilla_override`，通过 `habitrain_core` 的
`RoleOverrideApi` 对 SRE 4.3.0 内嵌的 `noellesroles` 职业和
`habi_role_port` 的暗卫进行替换（REPLACE）和调整（MODIFY）。

### 1.1 模组结构

```
vanilla_override/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── src/main/
│   ├── java/com/habitrain/vanillaoverride/
│   │   ├── VanillaOverrideMod.java              # ModInitializer
│   │   ├── VanillaOverrideModClient.java        # Client initializer
│   │   ├── VanillaOverrideIds.java              # 统一 ResourceLocation 管理
│   │   ├── role/
│   │   │   ├── VanillaOverrideRoles.java        # 注册所有 REPLACE 角色
│   │   │   └── catalog/                        # 6个 REPLACE 角色定义
│   │   │       ├── DelayerRole.java             # 滞时鬼
│   │   │       ├── MercenaryRole.java           # 雇佣兵
│   │   │       ├── CreeperRole.java             # 彩虹苦力怕
│   │   │       ├── UndeadLordRole.java          # 亡灵之主
│   │   │       ├── StalkerRole.java             # 潜行者
│   │   │       └── BloodFeudistRole.java        # 仇杀客
│   │   ├── component/                          # CCA 组件
│   │   │   ├── VanillaComponents.java           # 组件注册
│   │   │   ├── DelayerComponent.java
│   │   │   ├── MercenaryComponent.java
│   │   │   ├── CreeperComponent.java
│   │   │   ├── UndeadLordComponent.java
│   │   │   ├── StalkerComponent.java
│   │   │   └── BloodFeudistComponent.java
│   │   ├── modify/
│   │   │   └── VanillaModifyDefinitions.java    # 6个 MODIFY 注册
│   │   ├── effect/
│   │   │   └── VanillaEffects.java              # 自定义药水效果
│   │   ├── item/
│   │   │   └── VanillaItems.java                # 自定义物品
│   │   ├── event/
│   │   │   └── VanillaEvents.java               # 全局事件监听
│   │   └── net/
│   │       └── VanillaPackets.java              # 网络包
│   └── resources/
│       ├── fabric.mod.json
│       └── assets/vanilla_override/
│           ├── lang/zh_cn.json
│           └── textures/...                     # 物品纹理
```

### 1.2 角色处理策略总表

| 角色 | 策略 | 原 ID | 新 ID / 修改方式 |
|------|------|-------|------------------|
| 滞时鬼 | REPLACE | `noellesroles:delayer` | `vanilla_override:delayer` |
| 雇佣兵 | REPLACE | `noellesroles:mercenary` | `vanilla_override:mercenary` |
| 彩虹苦力怕 | REPLACE | `noellesroles:creeper` | `vanilla_override:creeper` |
| 亡灵之主 | REPLACE | `noellesroles:undead_lord` | `vanilla_override:undead_lord` |
| 潜行者 | REPLACE | `noellesroles:stalker` | `vanilla_override:stalker` |
| 仇杀客 | REPLACE | `noellesroles:blood_feudist` | `vanilla_override:blood_feudist` |
| 老人 | MODIFY | `noellesroles:oldman` | 修改商店 + 事件监听 |
| 小镇做题家 | MODIFY | `noellesroles:exampler` | 修改技能数值 |
| 侩子手 | MODIFY | `noellesroles:executioner` | 修改商店/数值 + 新增技能 |
| 乘务员 | MODIFY | `noellesroles:attendant` | 修改技能效果 |
| 故障机器人 | MODIFY | `noellesroles:glitch_robot` | 修改帽子效果 |
| 暗卫 | MODIFY | `habi_role_port:shadow_guard` | 修改触发条件 |
| 布袋鬼 | 不变 | `noellesroles:ma_chen_xu` | 不修改 |

### 1.3 ID 与生命周期约束

- 上游 ID 以运行时 `SRERole.identifier()` 和 `TMMRoles.getRole(id)` 为准。
  `habi_role_port` 附带的翻译资源不代表它注册了同名职业。
- 六个 REPLACE 角色只构造 `SRERole` 实例，不直接调用
  `TMMRoles.registerRole()`；首次有效注册统一交给 core。
- 附属模组的 `onInitialize()` 只提交定义，不得用
  `TMMRoles.getRole(targetId)` 做启动期硬校验；角色注册顺序可能产生暂时的
  null。目标是否存在由 core 在 `SERVER_STARTED` 重建快照时统一判断，
  缺失目标标记为 `INVALID` 而不使游戏崩溃。
- MODIFY 的 Fabric 事件和 server tick 是常驻监听器，执行前必须检查
  `RoleOverrideApi.isModified(targetId)` 并核实玩家当前角色。
- 暗卫是本设计中唯一使用 `habi_role_port` namespace 的目标。

---

## 2. REPLACE 角色详细设计

### 2.1 滞时鬼 (Delayer)

**阵营:** 杀手 (Killer)  
**颜色:** 暗紫色 `0xFF4A0080`

#### 商店
同官服滞时鬼商店（保持原 `noellesroles:delayer` 的商店配置）。

#### 技能1: 时间延长（被动）
- 游戏时间剩余 1 分 25 秒时自动触发
- 增加 30 秒游戏时间
- 每局仅触发一次

#### 技能2: 不死不休（被动/主动）
- **被动触发:** 被枪击（所有远程武器，包括弓、左轮、TACZ 枪械等）后不会死亡
- 获得 15 秒临时生命（同 Dio 的临时生命机制）
- 临时生命期间无敌，获得速度 I
- 临时生命结束后，玩家死于巫毒魔法（Voodoo Magic）
- **主动使用（G 键）:** 对准其他玩家按下技能键
  - 使目标玩家获得全场高亮标记（Glowing 效果）
  - 目标玩家获得同样的"不死不休"被动技能
  - 场上最多同时存在一个标记
  - 对已有标记的玩家再次按技能键：移除标记
  - 对另一名玩家按技能键：转移标记
  - 标记的给予和转移无 CD

#### CCA 组件状态
- `markedTarget`: UUID | null — 当前标记的玩家
- `hasUsedTimeExtend`: boolean — 是否已使用时间延长
- `tempLifeActive`: boolean — 是否处于临时生命状态

---

### 2.2 雇佣兵 (Mercenary)

**阵营:** 杀手中立 (Neutral for Killer)  
**颜色:** 深灰色 `0xFF4A4A4A`

#### 初始物品
- 一把无法攻击任何人的左轮手枪（伤害为 0）

#### 杀手直觉
- 只能透视杀手阵营的角色（不包括杀手中立）

#### 契约系统

**空白契约（商店 75 金币）:**
- 可丢出（掉落物）
- 其他角色可以捡起，花费 50 金币选取一人后丢出（签订契约）
- 签订后的契约指定了目标玩家

**签订契约的使用:**
- 雇佣兵右键使用签订好的契约 → 获得 50 金币
- 雇佣兵可以透视被契约指定的玩家
- 雇佣兵无视被契约指定玩家的护盾

**任务执行:**
- 雇佣兵接取任务后，被指定的玩家收到字幕提示
- 被指定玩家获得一把特殊手枪"雇佣兵.处刑者手枪"
- 该手枪只能对雇佣兵和发出雇佣任务的玩家使用
- 对其他玩家使用是哑弹（无效果）
- 被指定玩家打开背包，鼠标放在手枪上时，可以看到发出雇佣的玩家名字

**反击机制:**
- 雇佣兵被其他玩家攻击后，可以反击
- 可以击杀攻击自己的非契约书指定玩家

**任务结果:**
- **任务成功（目标死亡）:** 雇佣兵失去护盾，变成"未雇佣"状态
- **未雇佣状态:** 没有任何攻击力，不能击杀任何玩家
- **雇主死亡:** 雇佣兵视为任务失败，获得永久的缓慢 I
- 每次任务失败，缓慢层数提升一层

#### 商店
| 物品 | 价格 |
|------|------|
| 未签订契约 | 75 金币 |
| 临时护盾 | 120 金币 |
| 开锁器 | 50 金币 |
| 德林克手枪 | 150 金币 |
| 刀 | 80 金币 |

#### CCA 组件状态
- `contractState`: enum (IDLE, CONTRACT_HELD, TASK_ACTIVE)
- `contractedTarget`: UUID | null
- `employer`: UUID | null
- `isEmployed`: boolean
- `failStack`: int — 失败层数
- `canRetaliate`: Set<UUID> — 可反击的玩家

---

### 2.3 彩虹苦力怕 (Creeper)

**阵营:** 中立 (Neutral)  
**颜色:** 亮绿色 `0xFF55FF55`

#### 被动技能: 被枪自爆
- 被枪（只有枪械远程武器有效）击中后
- 获得 3 秒临时生命
- 获得缓慢 II
- 3 秒后自爆（造成范围伤害）

#### CCA 组件状态
- `primed`: boolean
- `primeTime`: int — 自爆倒计时 tick

---

### 2.4 亡灵之主 (Undead Lord)

**阵营:** 杀手 (Killer)  
**颜色:** 深绿色 `0xFF004000`

#### 商店
所有物品价格减半。

#### 骨杖
- 点人一次感染值从 25 改为 35

#### 技能: 召集（G 键，花费 10 金币）
- 把在场所有亡灵职业的玩家召唤到身边
- 亡灵职业包括：亡灵之主自身、以及其他亡灵阵营角色

#### CCA 组件状态
- 无额外状态（商店半价通过 shopPatch 实现）

---

### 2.5 潜行者 (Stalker)

**阵营:** 杀手 (Killer)  
**颜色:** 深蓝色 `0xFF000080`

#### 转阶段
- 转阶段不发出声音（无音效提示）

#### 攻击
- 二阶段和三阶段均可左键刀人

#### CCA 组件状态
- `phase`: int — 当前阶段

---

### 2.6 仇杀客 (Blood Feudist)

**阵营:** 杀手 (Killer)  
**颜色:** 暗红色 `0xFF8B0000`

#### 商店新增
| 物品 | 价格 | 说明 |
|------|------|------|
| 假左轮手枪 | 50 金币 | 可扔出来，只有杀手阵营可以捡 |

#### 药水效果: 拾取障碍
- 获得该药水效果的玩家，不可以拾取任何东西
- 注册为自定义 `MobEffect`

#### 被动: 定时检测
- 仇杀客在场时，每 60 秒对全体平民、警察阵营触发一次检测
- 这些阵营的玩家有 50% 概率获得 15 秒的拾取障碍药水效果

#### CCA 组件状态
- `lastCheckTime`: long — 上次检测时间

---

## 3. MODIFY 角色详细设计

### 3.1 老人 (Old Man)

**修改方式:** `managedSkillPatch` + 事件监听

- 购买轮椅时，5% 概率获得一个"千里驹召唤器"
- 千里驹召唤器可以召唤一匹马（名为"千里驹"）
- 千里驹只有老人职业可以骑乘
- 其他职业骑乘时，千里驹直接死亡

### 3.2 小镇做题家 (Exampler)

**修改方式:** `managedSkillPatch`（替换技能逻辑）

- 做题免除死亡的价格：
  - 杀手阵营：50 金币
  - 其他阵营（包括杀手中立）：200 金币

### 3.3 侩子手 (Executioner)

**修改方式:** `managedSkillPatch` + `shopPatch` + `flagsPatch`

- 花费 5 金币重新随机选择一个新目标（新增技能）
- 疯魔减少枪的 CD 为 3.75 秒
- 杀死目标获得 150 金币（原 100 金币）

### 3.4 乘务员 (Attendant)

**修改方式:** `managedSkillPatch`

- 技能可以使周围 5 格玩家解除黑暗和失明效果
- 并且获得夜视效果

### 3.5 故障机器人 (Glitch Robot)

**修改方式:** `managedSkillPatch`

- 帽子戴上后获得夜视
- 解除黑暗和失明效果

### 3.6 暗卫 (Shadow Guard)

**修改方式:** `managedSkillPatch`

- 暗卫技能触发条件也是黑暗和失明效果下触发
- 与乘务员/故障机器人的黑暗/失明解除机制联动

---

## 4. 自定义注册

### 4.1 自定义药水效果

```java
// 拾取障碍 - 玩家无法拾取任何物品
public class PickupBlockEffect extends MobEffect {
    // 覆盖: 禁止拾取物品
}
```

### 4.2 自定义物品

| 物品 ID | 说明 |
|---------|------|
| `blank_contract` | 空白契约书 |
| `signed_contract` | 已签订契约书 |
| `executioner_pistol` | 雇佣兵.处刑者手枪 |
| `fake_revolver` | 假左轮手枪 |
| `kili_summoner` | 千里驹召唤器 |

### 4.3 CCA 组件

| 组件 Key | 绑定角色 | 用途 |
|----------|----------|------|
| `delayer` | 滞时鬼 | 标记目标、时间延长状态 |
| `mercenary` | 雇佣兵 | 契约状态、任务状态 |
| `creeper` | 彩虹苦力怕 | 自爆倒计时 |
| `undead_lord` | 亡灵之主 | （预留） |
| `stalker` | 潜行者 | 阶段状态 |
| `blood_feudist` | 仇杀客 | 检测计时 |

---

## 5. 依赖与构建

### 5.1 build.gradle

```groovy
repositories {
    flatDir { dirs "libs" }
    maven { url "https://maven.ladysnake.org/releases" }
}

dependencies {
    modImplementation files("libs/habitrain_core-2.0.0.jar")
    modImplementation files("libs/star_rail_express-4.3.0.jar")
    modImplementation files("libs/habi_role_port-1.0.0.jar")
    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-base:6.1.1") { transitive = false }
    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-entity:6.1.1") { transitive = false }
    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-world:6.1.1") { transitive = false }
}
```

### 5.2 fabric.mod.json

```json
{
    "id": "vanilla_override",
    "depends": {
        "habitrain_core": ">=2.0.0",
        "starrailexpress": "*",
        "habi_role_port": ">=1.0.0"
    },
    "entrypoints": {
        "main": ["com.habitrain.vanillaoverride.VanillaOverrideMod"],
        "client": ["com.habitrain.vanillaoverride.VanillaOverrideModClient"],
        "cardinal-components": ["com.habitrain.vanillaoverride.component.VanillaComponents"]
    }
}
```

---

## 6. 实现顺序

1. 项目脚手架（build.gradle, fabric.mod.json, 目录结构）
2. 自定义物品 + 药水效果注册
3. CCA 组件注册
4. MODIFY 角色（老人、小镇做题家、侩子手、乘务员、故障机器人、暗卫）
5. REPLACE 角色（按复杂度递增：彩虹苦力怕 → 潜行者 → 仇杀客 → 亡灵之主 → 滞时鬼 → 雇佣兵）
6. 事件监听器
7. 网络包
8. 语言文件
9. 构建测试
