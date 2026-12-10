# 旧残月 (SRE 4.0.0) 角色修改机制文档

> 本文档基于 `star_rail_express-4.0.0.jar` 反编译提取，记录用户之前在旧版本中修改过的角色机制。
> 后续需用新残月 (60s/4.3.0) 的代码重新实现相同效果。

---

## 一、REPLACE 角色（6个 — 完全替换原角色）

### 1. 彩虹苦力怕 (Creeper)
- **目标ID**: `bouns:creeper` → 替换为 `vanilla_override:creeper`
- **阵营**: 杀手 (canUseKiller=true)
- **颜色**: 彩虹色（随时间变化的 HSB 颜色）
- **商店**:
  | 物品 | 价格 |
  |------|------|
  | 刀 (KNIFE) | 130 |
  | 撬锁器 (LOCKPICK) | 130 |
- **技能**: 
  - **引燃**: 花费300金币，6秒后爆炸，范围5格
  - **立即引爆**: 引燃后再次按技能键，花费75金币，范围6格
- **特殊机制 (旧版独有)**:
  - 被枪击中 → 进入downed状态 → 3秒后自爆 (CreeperGunShotMixin)
  - 死亡消息: `message.noellesroles.creeper.downed_by_gun`
  - 自爆死因: SELF_EXPLOSION
- **与新版差异**: 新60s去掉了被枪击触发的机制，只保留了引燃爆炸

### 2. 潜行者 (Stalker)

- **目标ID**: `noellesroles:stalker` → 替换为 `vanilla_override:stalker`
- **阵营**: 杀手 (canUseKiller=true)
- **颜色**: 暗紫 #4B0082
- **无限冲刺**: `StalkerPlayerComponent.MAX_SPRINT_TIME_IntSupplier`
- **三阶段系统**:
  | 阶段 | 名称 | 效果 | 升级条件 |
  |------|------|------|----------|
  | 1 | 观察 | 抗性提升，凝视附近玩家积累能量 | 能量达到 `ph1_energy_need` |
  | 2 | 猎杀 | 减速4级，获得潜行匕首 (STALKER_KNIFE)，可右键蓄力处刑 | `phase2Kills >= ph2_kill_need` |
  | 3 | 处刑 | 可在主手/副手使用匕首冲刺 (Dash)，phase3Timer 倒计时后回到阶段2 | 自动退化 |
- **凝视机制**: 
  - 角度: `GAZE_ANGLE` 度
  - 距离: `GAZE_DISTANCE` 格
- **处刑**:
  - 最少蓄力: `MIN_CHARGE_TIME` ticks
  - 最多蓄力: `MAX_CHARGE_TIME` ticks
  - 攻击冷却: `PHASE_2_ATTACK_COOLDOWN` ticks
  - 成功消息: `message.noellesroles.stalker.execution_success`
- **冲刺 (Dash)**:
  - 基础距离: `BASE_DASH_DISTANCE`
  - 每秒增加: `DASH_DISTANCE_PER_SECOND`
  - 冷却: `DASH_COOLDOWN` ticks
- **商店**: 无自定义商店（使用杀手默认商店）
- **消息键**:
  - 阶段2升级: `message.noellesroles.stalker.phase2_advance`
  - 阶段3升级: `message.noellesroles.stalker.phase3_advance`
  - 阶段退化: `message.noellesroles.stalker.phase_regress`
- **与新版差异**: 新60s的Stalker只是简单的双手匕首切换，没有三阶段系统

### 3. 滞时鬼 (Delayer)

- **目标ID**: `noellesroles:delayer` → 替换为 `vanilla_override:delayer`
- **阵营**: 杀手 (canUseKiller=true)
- **颜色**: 紫色 #4A0080
- **标记系统**:
  - 技能键标记玩家 `toggleMark(player, target)`
  - 标记后目标获得发光效果
  - 标记消息: `message.noellesroles.delayer.mark_added`
  - 取消标记: `message.noellesroles.delayer.mark_removed`
  - 被标记提示: `message.noellesroles.delayer.you_are_marked`
  - 玩家主动移除标记: `message.noellesroles.delayer.mark_removed_from`
- **不死不休 (Temp Life)**:
  - 被枪击时触发 → 存活 TEMP_LIFE_DURATION ticks
  - 期间获得速度提升和抗性提升
  - 被标记的玩家被枪击时也会触发 `markedPlayerTempLife`
  - 激活消息: `message.noellesroles.delayer.temp_life_activate`
  - 被标记玩家激活: `message.noellesroles.delayer.marked_temp_life_activate`
  - 结束时死亡（死因: voodoo）: `message.noellesroles.delayer.temp_life_ended`
- **时间延长**:
  - `timeBoostTriggered`: 对局剩余时间≤85秒时，自动延长30秒（全局仅一次）
  - 击杀玩家延长20秒
- **商店**: 无自定义商店（使用杀手默认商店）
- **与新版差异**: 新60s的Delayer是简单NormalRole，无任何特殊机制

### 4. 雇佣兵 (Mercenary)

- **目标ID**: `noellesroles:mercenary` → 替换为 `vanilla_override:mercenary`
- **阵营**: 杀手中立 (isInnocent=false, canUseKiller=false, isNeutrals=true, neutralForKiller=true)
- **颜色**: 灰色 #4A4A4A
- **契约系统**:
  - 玩家可右键雇佣兵签署契约 → 指定目标
  - 雇佣兵接受后进入 TASK_ACTIVE 状态
  - 目标获得发光标记 (GLOW_REFRESH_TICKS)
  - 契约冷却: `CONTRACT_COOLDOWN_TICKS`
  - 冷却消息: `message.noellesroles.mercenary.cooldown`
- **攻击限制**:
  - 只能攻击契约目标 (`contractedTarget`)
  - 可反击攻击者 (`canRetaliate`)
  - 攻击锁定消息: `message.vanilla_override.mercenary.attack_locked`
- **强制目标**: `forcedTargetUuid` / `forcedTargetName`
- **护盾系统**:
  - 基础空闲护盾: `BASE_IDLE_SHIELDS` 层
  - 可购买额外护盾: `boughtShieldThisContract`
  - 被非契约目标击杀时消耗护盾层数
- **胜利条件**: `canFollowFactionWin()` — 跟杀手阵营一起获胜
- **商店**:
  | 物品 | 价格 | 备注 |
  |------|------|------|
  | 雇佣兵契约 (MERCENARY_CONTRACT) | 75 | 署名道具 |
  | 守卫 (mercenary_guard) | 120 | 购买护盾层数 |
  | 撬锁器 (LOCKPICK) | 50 | |
  | 德林加 (DERRINGER) | 150 | |
  | 刀 (KNIFE) | 80 | |
- **与新版差异**: 新60s的Mercenary是简单NormalRole，无契约/护盾/攻击限制系统

### 5. 亡灵之主 (Undead Lord)

- **目标ID**: `noellesroles:undead_lord` → 替换为 `vanilla_override:undead_lord`
- **阵营**: 杀手 (canUseKiller=true)
- **颜色**: 深绿 #004000
- **商店 (半价折扣 — 旧版独有)**:
  | 物品 | 旧版价格 | 新版价格 |
  |------|----------|----------|
  | 骨杖 (BONE_STAFF) | 50 | ~100 |
  | 瘟疫雾 (plague_fog) | 30 | ~60 |
  | 亡灵符 (undead_call) | 50 | ~100 |
  | 感染增幅器 (infection_amp) | 75 | ~150 |
  | 亡灵召唤符 (summon_charm) | ~40 | ~80 |
  | 撬锁器 (LOCKPICK) | 50 | 100 |
  | 刀 (KNIFE) | 80 | ~80 |
  | 左轮 (REVOLVER) | 275 | ~290 |
  | 德林加 (DERRINGER) | 330 | ~330 |
  | 狂暴模式 (PSYCHO_MODE) | 200 | ~200 |
- **技能/机制**:
  - **骨杖感染**: 右键玩家→添加感染值35→扣1耐久
  - **瘟疫雾**: 放置瘟疫雾区域，范围内每秒+5感染值
  - **亡灵复活**: 右键尸体→消耗一层召唤符→复活为僵尸
  - **亡灵召唤**: 召唤最多3个僵尸跟随
  - **感染增幅器**: 30秒内僵尸速度+感染值翻倍
  - 击杀玩家得25金币感染奖励
  - 感染值满后自动死亡转化为亡灵
  - 护符冷却消息: `message.noellesroles.undead_lord.charm_cooldown`
  - 护符已满: `message.noellesroles.undead_lord.charm_full`
  - 亡灵召唤: `message.noellesroles.undead_lord.undead_call`
  - 感染满: `message.noellesroles.undead_lord.infection_full`
- **与新版差异**: 新60s版价格更高，旧版都是半价

### 6. 仇杀客 (Blood Feudist)

- **目标ID**: `noellesroles:blood_feudist` → 替换为 `vanilla_override:blood_feudist`
- **阵营**: 杀手 (canUseKiller=true)
- **颜色**: 血红 #8B0000
- **进度系统 (旧版独有)**:
  - 警察/平民被枪杀 → +1 `accidentalKillCount`
  - 每级杀人数加100金币奖励
  | 进度 | 效果 | 消息键 |
  |------|------|--------|
  | 1 | 速度I | `message.noellesroles.blood_feudist.speed1` |
  | 2 | 急迫II | `message.noellesroles.blood_feudist.haste2` |
  | 3 | 额外150金币 + 速度II | `message.noellesroles.blood_feudist.extra150` + `speed2` |
  | 5 | 免疫负面效果 | `message.noellesroles.blood_feudist.immunity` |
- **效果开关**: 技能键切换 `toggleEffects`
  - 开启: `message.noellesroles.blood_feudist.effects_enabled`
  - 关闭: `message.noellesroles.blood_feudist.effects_disabled`
  - 无效果: `message.noellesroles.blood_feudist.no_effects`
- **商店**:
  | 物品 | 价格 | 说明 |
  |------|------|------|
  | 假左轮 (fake_revolver) | 50 | 无法开枪，只有纯杀手阵营可拾取 |
  | 拾取障碍药水 (pickup_block) | 100 | 末影之眼图标，对所有玩家施加30秒拾取障碍 |
  | 刀 (KNIFE) | 80 | 普通刀具 |
  | 左轮 (REVOLVER) | 275 | 标准左轮手枪 |
  | 德林加 (DERRINGER) | 150 | 德林加手枪 |
  | 撬锁器 (LOCKPICK) | 50 | 开锁工具 |
  | 狂暴模式 (PSYCHO_MODE) | 150 | 疯魔模式 |
- **与新版差异**: 新60s无进度/效果系统

---

## 二、MODIFY 角色（11个 — 修改原角色机制）

### 7. 老人 (Oldman)

- **目标ID**: `noellesroles:oldman`
- **修改**: 购买轮椅时5%概率额外获得千里驹召唤器
- **旧版轮椅商店**: WheelchairItem 150金币，20%概率 easter egg rod
- **新版差异**: 新60s轮椅20%概率彩蛋竿

### 8. 小镇做题家 (Exampler)

- **目标ID**: `noellesroles:exampler`
- **旧版修改**: 做题失败免死费=纯杀手50金币，其余阵营200金币
- **旧版原始**: 做题失败扣100金币免死，不够100则死亡
- **新版差异**: 新60s中做题失败扣100金币（固定值）

### 9. 刽子手 (Executioner)

- **目标ID**: `noellesroles:executioner`
- **修改**:
  - 5金币重选目标
  - 目标击杀奖励改为150金币
  - 疯魔枪械冷却 3.75秒（旧版从 PsychoModeCooldown=275s 改为特定值）
- **旧版商店** (从旧版 RoleShopHandler):
  - Psycho模式 60金币（有自定义onBuy）
  - 刀 150金币
  - 德林加 150金币
  - 撬锁器 50金币
  - 狂暴模式 400金币
- **新版差异**: 新60s无5金币重选技能

### 10. 乘务员 (Attendant)

- **目标ID**: `noellesroles:attendant`
- **修改**: G技能开灯保留60秒冷却，同时净化周围5格玩家黑暗/失明并给予夜视
- **旧版原始**: 仅开灯功能
- **新版差异**: 新60s乘务员仅开灯

### 11. 故障机器人 (Glitch Robot)

- **目标ID**: `noellesroles:glitch_robot`
- **修改**: 任何玩家佩戴可转移夜视眼镜时持续净化黑暗和失明
- **旧版原始**: 30秒一次恶心，戴眼镜在client端去除恶心
- **新版差异**: 新60s去掉了恶心+眼镜机制

### 12. 暗卫 (Shadow Guard)

- **目标ID**: `habi_role_port:shadow_guard`
- **修改**: 仅补全职业描述文本
- **无需游戏逻辑修改**

### 13. 红海军 (Better Vigilante)

- **目标ID**: `noellesroles:better_vigilante`
- **修改**: 变身为红海军时播放专属音乐 `red_navy.ogg`
- **旧版原始**: 远征队修饰符触发→剩2好人→变成红海军→播放red_navy.ogg
- **旧版物品**: 最后防线激活→给DERRINGER+GRENADE
- **新版差异**: 新60s播放的是TRIDENT_THUNDER通用音效

### 14. 忍者 (Ninja)

- **目标ID**: `noellesroles:ninja`
- **修改**: 降低物价
- **旧版商店**:
  | 物品 | 旧版价格 | 新版价格 |
  |------|----------|----------|
  | 苦无 (NINJA_KNIFE) | 130 | 130 |
  | 手里剑 (NINJA_SHURIKEN) | 275 | 275 |
  | 关灯 (BLACKOUT，40%折扣) | 50 | 50 |
  | 撬锁器 (LOCKPICK) | 75 | 75 |
- **用户要求的修改后价格**: 苦无100，手里剑200，撬锁器50

### 15. 风精灵 (Wind Yaose)

- **目标ID**: `noellesroles:wind_yaose`
- **修改**: 商店新增隐身药水250金币
- **旧版商店**: 风弹 (WIND_CHARGE) 50金币
- **新版商店**: 同上（仅风弹 50金币）

### 16. 赌徒 (Gambler)

- **目标ID**: `noellesroles:gambler`
- **修改**: 一次性手枪价格从500→400金币
- **旧版原始**: ONCE_REVOLVER, 500金币
- **新版**: ONCE_REVOLVER, 500金币 (via getShopEntries override)

### 17. 巡警 (Patroller)

- **目标ID**: `noellesroles:patroller`
- **修改**: 左轮手枪价格从325→275金币
- **旧版商店**: REVOLVER 325金币
- **新版商店**: REVOLVER 325金币

---

## 三、总结 — 需要重新实现的核心差异

| 角色 | 最关键的旧版独有机制 |
|------|---------------------|
| Creeper | 被枪击3秒自爆 + 彩虹颜色 |
| Stalker | 三阶段(能量/猎杀/处刑) + 凝视 + Dash |
| Delayer | 标记系统 + 不死不休 + 时间延长 |
| Mercenary | 契约系统 + 护盾 + 攻击限制 |
| UndeadLord | 商店半价 + 骨杖/瘟疫/亡灵/增幅器 |
| BloodFeudist | 进度系统(5级) + 效果开关 + 假左轮 |
| Oldman | 轮椅5%千里驹 |
| Exampler | 免死费50/200 |
| Executioner | 5金币重选 + 击杀150金币 + CD 3.75s |
| Attendant | 净化+夜视 |
| GlitchRobot | 眼镜净化黑暗失明 |
| ShadowGuard | 文本说明 |
| BetterVigilante | red_navy.ogg音乐 |
| Ninja | 降价 |
| WindYaose | 隐身药水250 |
| Gambler | 一次性手枪400 |
| Patroller | 左轮275 |
