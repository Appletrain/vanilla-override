# 哈比列车原版职业修改 — 历史实现计划（已失效）

> 本文为七月历史设计，不是当前执行指令。十二月已批准的修复以 Core 2.0.40 v2 双入口、17 MODIFY + 2 REPLACE 为准；禁止照抄下文旧 v1 签名、六 REPLACE 和派生代理指令。当前接入说明见 `.claude/skills/using-habitrain-role-override/SKILL.md`。


> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建 `vanilla_override` Fabric 模组，通过 `habitrain_core` 的 `RoleOverrideApi` 修改 12 个原版职业

**Architecture:** 新模组 `vanilla_override` 依赖 `habitrain_core` + `habi_role_port`，使用 REPLACE 替换 6 个复杂职业（滞时鬼/雇佣兵/彩虹苦力怕/亡灵之主/潜行者/仇杀客），使用 MODIFY 调整 6 个简单职业（老人/小镇做题家/侩子手/乘务员/故障机器人/暗卫）

**Tech Stack:** Minecraft 1.21.1 · Fabric · Java 21 · Cardinal Components API 6.1.1

> **2026-07-26 correction:** All targets in this plan belong to
> `noellesroles` except `habi_role_port:shadow_guard`. REPLACE instances must
> not call `TMMRoles.registerRole()`; core owns their first registration.

## Global Constraints

- 模组 ID: `vanilla_override`
- Java 版本: 21
- Minecraft 版本: ~1.21.1
- Fabric Loader: >=0.18.2
- 依赖: `habitrain_core >= 2.0.0`, `starrailexpress >= 4.3.0`, `habi_role_port >= 1.0.0`
- 所有角色 ID 使用 `vanilla_override:<role_name>` 格式
- CCA 组件使用 `RespawnCopyStrategy.NEVER_COPY`
- 所有 REPLACE 角色通过 `RoleOverrideApi.registerReplace()` 注册
- 所有 MODIFY 角色通过 `RoleOverrideApi.registerModify()` 注册
- 构建输出复制到 `<workspace>\临时\`

---

## 文件结构

```
vanilla_override/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
├── gradle/
│   └── wrapper/
├── libs/
│   ├── habitrain_core-2.0.0.jar          # 从 哈比列车api/build/libs/ 复制
│   ├── star_rail_express-4.3.0.jar       # 从 哈比列车api/libs/ 复制
│   └── habi_role_port-1.0.0.jar          # 从 哈比列车更多职业移植/build/libs/ 复制
└── src/main/
    ├── java/com/habitrain/vanillaoverride/
    │   ├── VanillaOverrideMod.java              # ModInitializer
    │   ├── VanillaOverrideModClient.java        # Client initializer
    │   ├── VanillaOverrideIds.java              # 统一 ResourceLocation 管理
    │   ├── role/
    │   │   ├── VanillaOverrideRoles.java        # 注册所有 REPLACE 角色
    │   │   └── catalog/
    │   │       ├── DelayerRole.java             # 滞时鬼
    │   │       ├── MercenaryRole.java           # 雇佣兵
    │   │       ├── CreeperRole.java             # 彩虹苦力怕
    │   │       ├── UndeadLordRole.java          # 亡灵之主
    │   │       ├── StalkerRole.java             # 潜行者
    │   │       └── BloodFeudistRole.java        # 仇杀客
    │   ├── component/
    │   │   ├── VanillaComponents.java           # 组件注册
    │   │   ├── DelayerComponent.java
    │   │   ├── MercenaryComponent.java
    │   │   ├── CreeperComponent.java
    │   │   ├── UndeadLordComponent.java
    │   │   ├── StalkerComponent.java
    │   │   └── BloodFeudistComponent.java
    │   ├── modify/
    │   │   └── VanillaModifyDefinitions.java    # 6个 MODIFY 注册
    │   ├── effect/
    │   │   └── VanillaEffects.java              # 自定义药水效果
    │   ├── item/
    │   │   └── VanillaItems.java                # 自定义物品
    │   ├── event/
    │   │   └── VanillaEvents.java               # 全局事件监听
    │   └── net/
    │       └── VanillaPackets.java              # 网络包
    └── resources/
        ├── fabric.mod.json
        └── assets/vanilla_override/
            └── lang/zh_cn.json
```

---

### Task 1: 项目脚手架

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\build.gradle`
- Create: `<workspace>\哈比列车原版职业修改\settings.gradle`
- Create: `<workspace>\哈比列车原版职业修改\gradle.properties`
- Create: `<workspace>\哈比列车原版职业修改\src\main\resources\fabric.mod.json`
- Create: `<workspace>\哈比列车原版职业修改\libs\` (目录)

**Interfaces:**
- Consumes: 无
- Produces: 可编译的空模组骨架

- [ ] **Step 1: 创建 build.gradle**

```groovy
plugins {
    id 'fabric-loom' version "${loom_version}"
    id 'maven-publish'
}

version = project.mod_version
group = project.maven_group

base {
    archivesName = project.archives_base_name
}

repositories {
    maven { url "https://maven.ladysnake.org/releases" }
    maven { url "https://api.modrinth.com/maven" }
    maven { url "https://maven.terraformersmc.com/releases/" }
    flatDir { dirs "libs" }
}

dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    mappings loom.officialMojangMappings()
    modImplementation "net.fabricmc:fabric-loader:${project.loader_version}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"

    modImplementation files("libs/habitrain_core-2.0.0.jar")
    modImplementation files("libs/star_rail_express-4.3.0.jar")
    modImplementation files("libs/habi_role_port-1.0.0.jar")

    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-base:6.1.1") { transitive = false }
    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-entity:6.1.1") { transitive = false }
    modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-world:6.1.1") { transitive = false }
}

processResources {
    def version = project.version
    inputs.property "version", version
    filesMatching("fabric.mod.json") {
        filter { String line -> line.replace('${version}', version.toString()) }
    }
}

tasks.withType(JavaCompile).configureEach {
    it.options.release = 21
    it.options.encoding = "UTF-8"
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

jar {
    from("LICENSE") {
        rename { "${it}_${project.archives_base_name}" }
    }
}

def releaseOutputDir = rootProject.file("../临时")

tasks.register("copyReleaseJar", Copy) {
    dependsOn(tasks.named("remapJar"))
    from(tasks.named("remapJar").flatMap { it.archiveFile })
    into(releaseOutputDir)
}

tasks.named("assemble") {
    dependsOn(tasks.named("copyReleaseJar"))
}
```

- [ ] **Step 2: 创建 settings.gradle**

```groovy
pluginManagement {
    repositories {
        maven { url "https://maven.fabricmc.net/" }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "vanilla_override"
```

- [ ] **Step 3: 创建 gradle.properties**

```properties
org.gradle.jvmargs=-Xmx2G
org.gradle.caching=true
org.gradle.parallel=true
loom_version=1.17.13
mod_version=1.0.0
maven_group=com.habitrain.vanillaoverride
archives_base_name=vanilla_override
minecraft_version=1.21.1
loader_version=0.18.2
fabric_api_version=0.116.13+1.21.1
```

- [ ] **Step 4: 创建 fabric.mod.json**

```json
{
  "schemaVersion": 1,
  "id": "vanilla_override",
  "version": "${version}",
  "name": "哈比列车原版职业修改",
  "description": "对哈比列车原版职业的修改与增强",
  "authors": ["Mike"],
  "license": "GPL-3.0-only",
  "environment": "*",
  "entrypoints": {
    "main": ["com.habitrain.vanillaoverride.VanillaOverrideMod"],
    "client": ["com.habitrain.vanillaoverride.VanillaOverrideModClient"],
    "cardinal-components": ["com.habitrain.vanillaoverride.component.VanillaComponents"]
  },
  "custom": {
    "cardinal-components": [
      "vanilla_override:delayer",
      "vanilla_override:mercenary",
      "vanilla_override:creeper",
      "vanilla_override:undead_lord",
      "vanilla_override:stalker",
      "vanilla_override:blood_feudist"
    ]
  },
  "depends": {
    "minecraft": "~1.21.1",
    "fabricloader": ">=0.18.2",
    "fabric-api": "*",
    "habitrain_core": ">=2.0.0",
    "starrailexpress": "*",
    "habi_role_port": ">=1.0.0"
  }
}
```

- [ ] **Step 5: 创建 libs 目录并复制依赖 jar**

```bash
# 创建 libs 目录
New-Item -ItemType Directory -Path "<workspace>\哈比列车原版职业修改\libs" -Force

# 复制依赖 jar
Copy-Item "<workspace>\哈比列车api\libs\star_rail_express-4.3.0.jar" "<workspace>\哈比列车原版职业修改\libs\"
Copy-Item "<workspace>\哈比列车api\build\libs\habitrain_core-2.0.0.jar" "<workspace>\哈比列车原版职业修改\libs\"
Copy-Item "<workspace>\哈比列车更多职业移植\build\libs\habi_role_port-1.0.0.jar" "<workspace>\哈比列车原版职业修改\libs\"
```

- [ ] **Step 6: 创建 VanillaOverrideIds.java**

```java
package com.habitrain.vanillaoverride;

import net.minecraft.resources.ResourceLocation;

public final class VanillaOverrideIds {
    public static final String MOD_ID = "vanilla_override";

    private VanillaOverrideIds() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
```

- [ ] **Step 7: 创建 VanillaOverrideMod.java（骨架）**

```java
package com.habitrain.vanillaoverride;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.event.VanillaEvents;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.net.VanillaPackets;
import com.habitrain.vanillaoverride.role.VanillaOverrideRoles;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VanillaOverrideMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(VanillaOverrideIds.MOD_ID);

    @Override
    public void onInitialize() {
        VanillaEffects.register();
        VanillaItems.register();
        VanillaOverrideRoles.init();
        VanillaModifyDefinitions.init();
        VanillaEvents.register();
        VanillaPackets.register();
        LOGGER.info("[vanilla_override] initialized");
    }
}
```

- [ ] **Step 8: 创建 VanillaOverrideModClient.java（骨架）**

```java
package com.habitrain.vanillaoverride;

import net.fabricmc.api.ClientModInitializer;

public final class VanillaOverrideModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
    }
}
```

- [ ] **Step 9: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL, jar 输出到 `build/libs/vanilla_override-1.0.0.jar` 并复制到 `../临时/`

---

### Task 2: 自定义物品和药水效果

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\effect\VanillaEffects.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\item\VanillaItems.java`

**Interfaces:**
- Consumes: Task 1 (模组骨架)
- Produces: `VanillaEffects.PICKUP_BLOCK` (MobEffect), `VanillaItems.*` (Item 注册)

- [ ] **Step 1: 创建 VanillaEffects.java**

```java
package com.habitrain.vanillaoverride.effect;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class VanillaEffects {
    public static final Holder<MobEffect> PICKUP_BLOCK = Registry.registerHolder(
            BuiltInRegistries.MOB_EFFECT,
            VanillaOverrideIds.id("pickup_block"),
            new MobEffect(MobEffectCategory.HARMFUL, 0x555555) {
                @Override
                public boolean applyEffectTick(LivingEntity entity, int amplifier) {
                    return true;
                }

                @Override
                public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
                    return true;
                }
            }
    );

    private VanillaEffects() {}

    public static void register() {
        // static initializer runs on class load
    }
}
```

- [ ] **Step 2: 创建 VanillaItems.java**

```java
package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

public final class VanillaItems {
    public static final Item BLANK_CONTRACT = register("blank_contract", new Item(new Item.Properties().stacksTo(1)));
    public static final Item SIGNED_CONTRACT = register("signed_contract", new Item(new Item.Properties().stacksTo(1)));
    public static final Item EXECUTIONER_PISTOL = register("executioner_pistol", new Item(new Item.Properties().stacksTo(1)));
    public static final Item FAKE_REVOLVER = register("fake_revolver", new Item(new Item.Properties().stacksTo(1)));
    public static final Item KILI_SUMMONER = register("kili_summoner", new Item(new Item.Properties().stacksTo(1)));

    private VanillaItems() {}

    private static Item register(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, VanillaOverrideIds.id(path), item);
    }

    public static void register() {
        // static initializer runs on class load
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 3: CCA 组件注册

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\VanillaComponents.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\DelayerComponent.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\MercenaryComponent.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\CreeperComponent.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\UndeadLordComponent.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\StalkerComponent.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\component\BloodFeudistComponent.java`

**Interfaces:**
- Consumes: Task 1 (模组骨架), Task 2 (VanillaEffects)
- Produces: 6 个 CCA 组件 + 注册器

- [ ] **Step 1: 创建 VanillaComponents.java**

```java
package com.habitrain.vanillaoverride.component;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.world.entity.player.Player;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;

public final class VanillaComponents implements EntityComponentInitializer {
    public static final ComponentKey<DelayerComponent> DELAYER =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("delayer"), DelayerComponent.class);
    public static final ComponentKey<MercenaryComponent> MERCENARY =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("mercenary"), MercenaryComponent.class);
    public static final ComponentKey<CreeperComponent> CREEPER =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("creeper"), CreeperComponent.class);
    public static final ComponentKey<UndeadLordComponent> UNDEAD_LORD =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("undead_lord"), UndeadLordComponent.class);
    public static final ComponentKey<StalkerComponent> STALKER =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("stalker"), StalkerComponent.class);
    public static final ComponentKey<BloodFeudistComponent> BLOOD_FEUDIST =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("blood_feudist"), BloodFeudistComponent.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.beginRegistration(Player.class, DELAYER)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(DelayerComponent::new);
        registry.beginRegistration(Player.class, MERCENARY)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(MercenaryComponent::new);
        registry.beginRegistration(Player.class, CREEPER)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(CreeperComponent::new);
        registry.beginRegistration(Player.class, UNDEAD_LORD)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(UndeadLordComponent::new);
        registry.beginRegistration(Player.class, STALKER)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(StalkerComponent::new);
        registry.beginRegistration(Player.class, BLOOD_FEUDIST)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(BloodFeudistComponent::new);
    }
}
```

- [ ] **Step 2: 创建 DelayerComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class DelayerComponent implements RoleComponent {
    private final Player player;
    @Nullable private UUID markedTarget;
    private boolean hasUsedTimeExtend;
    private boolean tempLifeActive;

    public DelayerComponent(Player player) {
        this.player = player;
    }

    @Override
    public Player getPlayer() { return player; }

    @Override
    public void init() {
        markedTarget = null;
        hasUsedTimeExtend = false;
        tempLifeActive = false;
    }

    @Override
    public void clear() { init(); }

    @Nullable public UUID getMarkedTarget() { return markedTarget; }
    public void setMarkedTarget(@Nullable UUID target) { this.markedTarget = target; sync(); }
    public boolean hasUsedTimeExtend() { return hasUsedTimeExtend; }
    public void setHasUsedTimeExtend(boolean v) { this.hasUsedTimeExtend = v; sync(); }
    public boolean isTempLifeActive() { return tempLifeActive; }
    public void setTempLifeActive(boolean v) { this.tempLifeActive = v; sync(); }

    public void sync() {
        VanillaComponents.DELAYER.sync(player);
    }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        if (markedTarget != null) tag.putUUID("markedTarget", markedTarget);
        tag.putBoolean("hasUsedTimeExtend", hasUsedTimeExtend);
        tag.putBoolean("tempLifeActive", tempLifeActive);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        markedTarget = tag.hasUUID("markedTarget") ? tag.getUUID("markedTarget") : null;
        hasUsedTimeExtend = tag.getBoolean("hasUsedTimeExtend");
        tempLifeActive = tag.getBoolean("tempLifeActive");
    }
}
```

- [ ] **Step 3: 创建 MercenaryComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MercenaryComponent implements RoleComponent {
    public enum ContractState { IDLE, CONTRACT_HELD, TASK_ACTIVE }

    private final Player player;
    private ContractState contractState = ContractState.IDLE;
    @Nullable private UUID contractedTarget;
    @Nullable private UUID employer;
    private boolean isEmployed;
    private int failStack;
    private final Set<UUID> canRetaliate = new HashSet<>();

    public MercenaryComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() {
        contractState = ContractState.IDLE;
        contractedTarget = null;
        employer = null;
        isEmployed = false;
        failStack = 0;
        canRetaliate.clear();
    }
    @Override public void clear() { init(); }

    public ContractState getContractState() { return contractState; }
    public void setContractState(ContractState s) { this.contractState = s; sync(); }
    @Nullable public UUID getContractedTarget() { return contractedTarget; }
    public void setContractedTarget(@Nullable UUID u) { this.contractedTarget = u; sync(); }
    @Nullable public UUID getEmployer() { return employer; }
    public void setEmployer(@Nullable UUID u) { this.employer = u; sync(); }
    public boolean isEmployed() { return isEmployed; }
    public void setEmployed(boolean v) { this.isEmployed = v; sync(); }
    public int getFailStack() { return failStack; }
    public void addFailStack() { this.failStack++; sync(); }
    public Set<UUID> getCanRetaliate() { return canRetaliate; }
    public void addRetaliate(UUID u) { canRetaliate.add(u); sync(); }
    public void clearRetaliate() { canRetaliate.clear(); sync(); }

    public void sync() { VanillaComponents.MERCENARY.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putString("contractState", contractState.name());
        if (contractedTarget != null) tag.putUUID("contractedTarget", contractedTarget);
        if (employer != null) tag.putUUID("employer", employer);
        tag.putBoolean("isEmployed", isEmployed);
        tag.putInt("failStack", failStack);
        tag.putInt("retaliateCount", canRetaliate.size());
        int i = 0;
        for (UUID u : canRetaliate) tag.putUUID("retaliate_" + i++, u);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        contractState = ContractState.valueOf(tag.getString("contractState"));
        contractedTarget = tag.hasUUID("contractedTarget") ? tag.getUUID("contractedTarget") : null;
        employer = tag.hasUUID("employer") ? tag.getUUID("employer") : null;
        isEmployed = tag.getBoolean("isEmployed");
        failStack = tag.getInt("failStack");
        canRetaliate.clear();
        int count = tag.getInt("retaliateCount");
        for (int i = 0; i < count; i++) {
            if (tag.hasUUID("retaliate_" + i)) canRetaliate.add(tag.getUUID("retaliate_" + i));
        }
    }
}
```

- [ ] **Step 4: 创建 CreeperComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class CreeperComponent implements RoleComponent {
    private final Player player;
    private boolean primed;
    private int primeTime; // ticks remaining before explosion

    public CreeperComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { primed = false; primeTime = 0; }
    @Override public void clear() { init(); }

    public boolean isPrimed() { return primed; }
    public void setPrimed(boolean v) { this.primed = v; sync(); }
    public int getPrimeTime() { return primeTime; }
    public void setPrimeTime(int t) { this.primeTime = t; sync(); }

    public void sync() { VanillaComponents.CREEPER.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putBoolean("primed", primed);
        tag.putInt("primeTime", primeTime);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        primed = tag.getBoolean("primed");
        primeTime = tag.getInt("primeTime");
    }
}
```

- [ ] **Step 5: 创建 UndeadLordComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class UndeadLordComponent implements RoleComponent {
    private final Player player;

    public UndeadLordComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() {}
    @Override public void clear() {}
    public void sync() { VanillaComponents.UNDEAD_LORD.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {}
    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {}
}
```

- [ ] **Step 6: 创建 StalkerComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class StalkerComponent implements RoleComponent {
    private final Player player;
    private int phase = 1;

    public StalkerComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { phase = 1; }
    @Override public void clear() { init(); }

    public int getPhase() { return phase; }
    public void setPhase(int p) { this.phase = p; sync(); }

    public void sync() { VanillaComponents.STALKER.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putInt("phase", phase);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        phase = tag.getInt("phase");
    }
}
```

- [ ] **Step 7: 创建 BloodFeudistComponent.java**

```java
package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class BloodFeudistComponent implements RoleComponent {
    private final Player player;
    private long lastCheckTime;

    public BloodFeudistComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { lastCheckTime = 0; }
    @Override public void clear() { init(); }

    public long getLastCheckTime() { return lastCheckTime; }
    public void setLastCheckTime(long t) { this.lastCheckTime = t; sync(); }

    public void sync() { VanillaComponents.BLOOD_FEUDIST.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLong("lastCheckTime", lastCheckTime);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        lastCheckTime = tag.getLong("lastCheckTime");
    }
}
```

- [ ] **Step 8: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 4: MODIFY 角色定义

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\modify\VanillaModifyDefinitions.java`

**Interfaces:**
- Consumes: Task 1 (模组骨架), Task 2 (VanillaEffects)
- Produces: 6 个 MODIFY 定义注册到 `RoleOverrideApi`

- [ ] **Step 1: 创建 VanillaModifyDefinitions.java**

```java
package com.habitrain.vanillaoverride.modify;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.core.api.role.ModifyRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.game.KillerKnifeShopEntry;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

public final class VanillaModifyDefinitions {
    private static final ResourceLocation OLDMAN = ResourceLocation.parse("noellesroles:oldman");
    private static final ResourceLocation EXAMPLER = ResourceLocation.parse("noellesroles:exampler");
    private static final ResourceLocation EXECUTIONER = ResourceLocation.parse("noellesroles:executioner");
    private static final ResourceLocation ATTENDANT = ResourceLocation.parse("noellesroles:attendant");
    private static final ResourceLocation GLITCH_ROBOT = ResourceLocation.parse("noellesroles:glitch_robot");
    private static final ResourceLocation SHADOW_GUARD = ResourceLocation.parse("habi_role_port:shadow_guard");

    private VanillaModifyDefinitions() {}

    public static void init() {
        registerOldMan();
        registerExampler();
        registerExecutioner();
        registerAttendant();
        registerGlitchRobot();
        registerShadowGuard();
    }

    // ========== 老人 ==========
    private static void registerOldMan() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("oldman_wheelchair_drop")
                .displayName(Component.literal("老人调整"))
                .description(Component.literal("购买轮椅时5%概率获得千里驹召唤器"))
                .customTypeLabel("属性调整")
                .targetRoleId(OLDMAN)
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("oldman_kili"),
                                "skill.vanilla_override.oldman.kili",
                                ctx -> {
                                    // 占位技能，实际逻辑在事件中
                                    return false;
                                }
                        ).showOnHud(false).build()
                ))
                .build());

        // 事件：购买轮椅时5%概率获得千里驹召唤器
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // 实际逻辑在 VanillaEvents 中处理
        });
    }

    // ========== 小镇做题家 ==========
    private static void registerExampler() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("exampler_price_change")
                .displayName(Component.literal("小镇做题家调整"))
                .description(Component.literal("做题免除死亡价格：杀手50金，其他200金"))
                .customTypeLabel("属性调整")
                .targetRoleId(EXAMPLER)
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("exampler_study"),
                                "skill.vanilla_override.exampler.study",
                                ctx -> {
                                    ServerPlayer p = ctx.player();
                                    SREGameWorldComponent game = SREGameWorldComponent.KEY.get(p.level());
                                    if (game == null) return false;
                                    boolean isKiller = game.isKillerTeam(p);
                                    int price = isKiller ? 50 : 200;
                                    // 检查金币并执行免除死亡逻辑
                                    // 实际逻辑在事件中处理
                                    return false;
                                }
                        ).showOnHud(true).build()
                ))
                .build());
    }

    // ========== 侩子手 ==========
    private static void registerExecutioner() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("executioner_changes")
                .displayName(Component.literal("侩子手调整"))
                .description(Component.literal("5金重选目标，疯魔减枪CD为3.75秒，杀目标得150金"))
                .customTypeLabel("属性调整")
                .targetRoleId(EXECUTIONER)
                .shopPatch((original, server) -> {
                    // 保持原商店但修改价格逻辑在事件中处理
                    return original.getShopEntries();
                })
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("executioner_retarget"),
                                "skill.vanilla_override.executioner.retarget",
                                ctx -> {
                                    // 花费5金币重新随机选择一个新目标
                                    ServerPlayer p = ctx.player();
                                    // 实际逻辑在事件中处理
                                    return false;
                                }
                        ).cooldownSeconds(0).showOnHud(true).build()
                ))
                .build());
    }

    // ========== 乘务员 ==========
    private static void registerAttendant() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("attendant_light_cleanse")
                .displayName(Component.literal("乘务员调整"))
                .description(Component.literal("技能解除周围5格玩家黑暗/失明并获得夜视"))
                .customTypeLabel("属性调整")
                .targetRoleId(ATTENDANT)
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("attendant_cleanse"),
                                "skill.vanilla_override.attendant.cleanse",
                                ctx -> {
                                    ServerPlayer p = ctx.player();
                                    Level level = p.level();
                                    AABB box = p.getBoundingBox().inflate(5);
                                    for (Player nearby : level.players()) {
                                        if (nearby instanceof ServerPlayer sp && sp.isAlive() && box.intersects(sp.getBoundingBox())) {
                                            sp.removeEffect(MobEffects.DARKNESS);
                                            sp.removeEffect(MobEffects.BLINDNESS);
                                            sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false, true));
                                        }
                                    }
                                    return true;
                                }
                        ).cooldownSeconds(30).showOnHud(true).build()
                ))
                .build());
    }

    // ========== 故障机器人 ==========
    private static void registerGlitchRobot() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("glitch_robot_hat_nightvision")
                .displayName(Component.literal("故障机器人调整"))
                .description(Component.literal("帽子戴上后获得夜视，解除黑暗/失明"))
                .customTypeLabel("属性调整")
                .targetRoleId(GLITCH_ROBOT)
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("glitch_robot_hat"),
                                "skill.vanilla_override.glitch_robot.hat",
                                ctx -> {
                                    ServerPlayer p = ctx.player();
                                    p.removeEffect(MobEffects.DARKNESS);
                                    p.removeEffect(MobEffects.BLINDNESS);
                                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false, true));
                                    return true;
                                }
                        ).showOnHud(true).build()
                ))
                .build());
    }

    // ========== 暗卫 ==========
    private static void registerShadowGuard() {
        RoleOverrideApi.registerModify(ModifyRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("shadow_guard_blackout_trigger")
                .displayName(Component.literal("暗卫调整"))
                .description(Component.literal("暗卫技能在黑暗/失明效果下触发"))
                .customTypeLabel("属性调整")
                .targetRoleId(SHADOW_GUARD)
                .managedSkillPatch(original -> List.of(
                        RoleSkill.skill(
                                VanillaOverrideIds.id("shadow_guard_trigger"),
                                "skill.vanilla_override.shadow_guard.trigger",
                                ctx -> {
                                    ServerPlayer p = ctx.player();
                                    if (p.hasEffect(MobEffects.DARKNESS) || p.hasEffect(MobEffects.BLINDNESS)) {
                                        p.removeEffect(MobEffects.DARKNESS);
                                        p.removeEffect(MobEffects.BLINDNESS);
                                        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false, true));
                                        return true;
                                    }
                                    return false;
                                }
                        ).showOnHud(true).build()
                ))
                .build());
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 5: REPLACE 角色 — 彩虹苦力怕 + 潜行者（简单角色）

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\VanillaOverrideRoles.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\CreeperRole.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\StalkerRole.java`

**Interfaces:**
- Consumes: Task 3 (CCA 组件)
- Produces: 2 个 REPLACE 角色注册

- [ ] **Step 1: 创建 VanillaOverrideRoles.java**

```java
package com.habitrain.vanillaoverride.role;

import com.habitrain.vanillaoverride.role.catalog.CreeperRole;
import com.habitrain.vanillaoverride.role.catalog.StalkerRole;
import com.habitrain.vanillaoverride.role.catalog.DelayerRole;
import com.habitrain.vanillaoverride.role.catalog.MercenaryRole;
import com.habitrain.vanillaoverride.role.catalog.UndeadLordRole;
import com.habitrain.vanillaoverride.role.catalog.BloodFeudistRole;

public final class VanillaOverrideRoles {
    private VanillaOverrideRoles() {}

    public static void init() {
        CreeperRole.register();
        StalkerRole.register();
        DelayerRole.register();
        MercenaryRole.register();
        UndeadLordRole.register();
        BloodFeudistRole.register();
    }
}
```

- [ ] **Step 2: 创建 CreeperRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;
import java.util.List;

public final class CreeperRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("creeper");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:creeper");
    public static SRERole INSTANCE;

    private CreeperRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(85, 255, 85).getRGB(),
                false,
                false,
                SRERole.MoodType.REAL,
                TMMRoles.CIVILIAN.getMaxSprintTime(),
                false
        ) {
            @Override
            public List<ShopEntry> getShopEntries() {
                return List.of();
            }
        }.setComponentKey(VanillaComponents.CREEPER)
                .setCanSeeCoin(true)
                .setDefaultMax(1);

        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("creeper_primed"),
                        "skill.vanilla_override.creeper.primed",
                        ctx -> {
                            // 被动技能：被枪击中触发，在事件中处理
                            return false;
                        }
                ).showOnHud(false).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("creeper_replace")
                .displayName(Component.literal("彩虹苦力怕替换"))
                .description(Component.literal("被枪击中后获得3秒临时生命，缓慢2，3秒后自爆"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }
}
```

- [ ] **Step 3: 创建 StalkerRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.awt.Color;
import java.util.List;

public final class StalkerRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("stalker");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:stalker");
    public static SRERole INSTANCE;

    private StalkerRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(0, 0, 128).getRGB(),
                false,
                true,
                SRERole.MoodType.FAKE,
                Integer.MAX_VALUE,
                true
        ) {
            @Override
            public List<ShopEntry> getShopEntries() {
                return List.of();
            }
        }.setComponentKey(VanillaComponents.STALKER)
                .setCanSeeCoin(true)
                .setDefaultMax(1);

        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("stalker_phase"),
                        "skill.vanilla_override.stalker.phase",
                        ctx -> {
                            // 转阶段逻辑在事件中处理
                            return false;
                        }
                ).showOnHud(false).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("stalker_replace")
                .displayName(Component.literal("潜行者替换"))
                .description(Component.literal("转阶段不发出声音，二/三阶段可左键刀人"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }
}
```

- [ ] **Step 4: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 6: REPLACE 角色 — 亡灵之主 + 仇杀客

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\UndeadLordRole.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\BloodFeudistRole.java`

**Interfaces:**
- Consumes: Task 3 (CCA 组件), Task 2 (VanillaEffects, VanillaItems)
- Produces: 2 个 REPLACE 角色注册

- [ ] **Step 1: 创建 UndeadLordRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.List;

public final class UndeadLordRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("undead_lord");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:undead_lord");
    public static SRERole INSTANCE;

    private UndeadLordRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(0, 64, 0).getRGB(),
                false,
                true,
                SRERole.MoodType.FAKE,
                Integer.MAX_VALUE,
                true
        ) {
            @Override
            public List<ShopEntry> getShopEntries() {
                // 商店所有物品价格减半 — 通过事件处理
                return List.of();
            }
        }.setComponentKey(VanillaComponents.UNDEAD_LORD)
                .setCanSeeCoin(true)
                .setDefaultMax(1);

        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("undead_lord_gather"),
                        "skill.vanilla_override.undead_lord.gather",
                        ctx -> {
                            ServerPlayer p = ctx.player();
                            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(p.level());
                            if (game == null) return false;
                            Vec3 pos = p.position();
                            for (ServerPlayer other : p.serverLevel().players()) {
                                if (other == p || !GameUtils.isPlayerAliveAndSurvival(other)) continue;
                                SRERole role = game.getRole(other);
                                if (role != null && isUndeadRole(role)) {
                                    other.teleportTo(p.serverLevel(), pos.x, pos.y, pos.z, other.getYRot(), other.getXRot());
                                }
                            }
                            return true;
                        }
                ).cooldownSeconds(60).showOnHud(true).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("undead_lord_replace")
                .displayName(Component.literal("亡灵之主替换"))
                .description(Component.literal("商店半价，骨杖感染值35，新增召集技能"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }

    private static boolean isUndeadRole(SRERole role) {
        ResourceLocation id = role.identifier();
        return id.equals(ID) || id.equals(ResourceLocation.parse("noellesroles:undead_lord"));
    }
}
```

- [ ] **Step 2: 创建 BloodFeudistRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;
import java.util.List;

public final class BloodFeudistRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("blood_feudist");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:blood_feudist");
    public static SRERole INSTANCE;

    private BloodFeudistRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(139, 0, 0).getRGB(),
                false,
                true,
                SRERole.MoodType.FAKE,
                Integer.MAX_VALUE,
                true
        ) {
            @Override
            public List<ShopEntry> getShopEntries() {
                return List.of(
                        new ShopEntry(new ItemStack(VanillaItems.FAKE_REVOLVER), 50, ShopEntry.Type.WEAPON)
                );
            }
        }.setComponentKey(VanillaComponents.BLOOD_FEUDIST)
                .setCanSeeCoin(true)
                .setDefaultMax(1);

        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("blood_feudist_detect"),
                        "skill.vanilla_override.blood_feudist.detect",
                        ctx -> {
                            // 被动检测逻辑在事件中处理
                            return false;
                        }
                ).showOnHud(false).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("blood_feudist_replace")
                .displayName(Component.literal("仇杀客替换"))
                .description(Component.literal("新增假左轮手枪，拾取障碍药水，定时检测平民/警察"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 7: REPLACE 角色 — 滞时鬼（复杂）

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\DelayerRole.java`

**Interfaces:**
- Consumes: Task 3 (DelayerComponent)
- Produces: 滞时鬼 REPLACE 角色注册

- [ ] **Step 1: 创建 DelayerRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.awt.Color;
import java.util.List;
import java.util.UUID;

public final class DelayerRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("delayer");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:delayer");
    public static SRERole INSTANCE;

    private DelayerRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(74, 0, 128).getRGB(),
                false,
                true,
                SRERole.MoodType.FAKE,
                Integer.MAX_VALUE,
                true
        ) {
            @Override
            public List<ShopEntry> getShopEntries() {
                // 同官服滞时鬼商店 — 保持原商店配置
                return List.of();
            }
        }.setComponentKey(VanillaComponents.DELAYER)
                .setCanSeeCoin(true)
                .setDefaultMax(1);

        // 技能：标记/转移标记
        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("delayer_mark"),
                        "skill.vanilla_override.delayer.mark",
                        ctx -> {
                            ServerPlayer p = ctx.player();
                            UUID targetId = ctx.target();
                            if (targetId == null) return false;
                            ServerPlayer target = (ServerPlayer) p.serverLevel().getPlayer(targetId);
                            if (target == null) return false;

                            var comp = VanillaComponents.DELAYER.get(p);
                            UUID current = comp.getMarkedTarget();

                            if (current != null && current.equals(targetId)) {
                                // 移除标记
                                comp.setMarkedTarget(null);
                                target.removeEffect(MobEffects.GLOWING);
                                return true;
                            }

                            // 清除旧标记
                            if (current != null) {
                                ServerPlayer old = (ServerPlayer) p.serverLevel().getPlayer(current);
                                if (old != null) old.removeEffect(MobEffects.GLOWING);
                            }

                            // 设置新标记
                            comp.setMarkedTarget(targetId);
                            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, -1, 0, false, false, true));
                            return true;
                        }
                ).cooldownSeconds(0).showOnHud(true).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("delayer_replace")
                .displayName(Component.literal("滞时鬼替换"))
                .description(Component.literal("不死不休技能，标记系统，时间延长"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 8: REPLACE 角色 — 雇佣兵（最复杂）

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\role\catalog\MercenaryRole.java`

**Interfaces:**
- Consumes: Task 3 (MercenaryComponent), Task 2 (VanillaItems)
- Produces: 雇佣兵 REPLACE 角色注册

- [ ] **Step 1: 创建 MercenaryRole.java**

```java
package com.habitrain.vanillaoverride.role.catalog;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.core.api.role.ReplaceRoleDefinition;
import com.habitrain.core.api.role.RoleOverrideApi;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.game.KillerKnifeShopEntry;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;
import java.util.List;

public final class MercenaryRole {
    public static final ResourceLocation ID = VanillaOverrideIds.id("mercenary");
    public static final ResourceLocation TARGET = ResourceLocation.parse("noellesroles:mercenary");
    public static SRERole INSTANCE;

    private MercenaryRole() {}

    public static void register() {
        INSTANCE = new NormalRole(
                ID,
                new Color(74, 74, 74).getRGB(),
                false,
                false,
                SRERole.MoodType.REAL,
                TMMRoles.CIVILIAN.getMaxSprintTime(),
                false
        ) {
            @Override
            public List<ItemStack> getDefaultItems() {
                // 开局获得一把无法攻击任何人的左轮手枪
                return List.of();
            }

            @Override
            public List<ShopEntry> getShopEntries() {
                return List.of(
                        new ShopEntry(new ItemStack(com.habitrain.vanillaoverride.item.VanillaItems.BLANK_CONTRACT), 75, ShopEntry.Type.TOOL),
                        new ShopEntry(io.wifi.starrailexpress.index.TMMItems.SHIELD.getDefaultInstance(), 120, ShopEntry.Type.TOOL),
                        new ShopEntry(io.wifi.starrailexpress.index.TMMItems.LOCKPICK.getDefaultInstance(), 50, ShopEntry.Type.TOOL),
                        new ShopEntry(io.wifi.starrailexpress.index.TMMItems.DERRINGER.getDefaultInstance(), 150, ShopEntry.Type.WEAPON),
                        new ShopEntry(io.wifi.starrailexpress.index.TMMItems.KNIFE.getDefaultInstance(), 80, ShopEntry.Type.WEAPON)
                );
            }
        }.setComponentKey(VanillaComponents.MERCENARY)
                .setCanSeeCoin(true)
                .setNeutralForKiller(true)
                .setNeutrals(true)
                .setDefaultMax(1);

        RoleSkill.register(INSTANCE,
                RoleSkill.skill(
                        VanillaOverrideIds.id("mercenary_contract"),
                        "skill.vanilla_override.mercenary.contract",
                        ctx -> {
                            // 契约系统逻辑在事件中处理
                            return false;
                        }
                ).showOnHud(true).build()
        );

        RoleOverrideApi.registerReplace(ReplaceRoleDefinition.builder()
                .sourceModId(VanillaOverrideIds.MOD_ID)
                .entryKey("mercenary_replace")
                .displayName(Component.literal("雇佣兵替换"))
                .description(Component.literal("杀手中立阵营，契约系统，处刑者手枪"))
                .customTypeLabel("完全替换")
                .targetRoleId(TARGET)
                .replacementRole(INSTANCE)
                .build());
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 9: 事件监听器

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\event\VanillaEvents.java`

**Interfaces:**
- Consumes: Task 2-8 (所有角色/组件/物品/效果)
- Produces: 全局事件监听

- [ ] **Step 1: 创建 VanillaEvents.java**

```java
package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.DelayerComponent;
import com.habitrain.vanillaoverride.component.MercenaryComponent;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.vanillaoverride.role.catalog.*;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.AllowPlayerDeath;
import io.wifi.starrailexpress.event.AllowPlayerDeathWithKiller;
import io.wifi.starrailexpress.event.OnPlayerDeathWithKiller;
import io.wifi.starrailexpress.event.OnPlayerKilledPlayerIdentifier;
import io.wifi.starrailexpress.event.OnGameTrueStarted;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.UUID;

public final class VanillaEvents {
    private VanillaEvents() {}

    public static void register() {
        registerDelayerEvents();
        registerMercenaryEvents();
        registerCreeperEvents();
        registerBloodFeudistEvents();
        registerOldManEvents();
        registerExecutionerEvents();
        registerStalkerEvents();
        registerUndeadLordEvents();
    }

    // ========== 滞时鬼事件 ==========
    private static void registerDelayerEvents() {
        // 被枪击触发不死不休
        AllowPlayerDeathWithKiller.EVENT.register((victim, killer, deathReason) -> {
            if (victim == null || victim.level().isClientSide || DelayerRole.INSTANCE == null) return true;
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(victim.level());
            if (game == null || !game.isRole(victim, DelayerRole.INSTANCE)) return true;
            // 被枪击不死亡，获得临时生命
            DelayerComponent comp = VanillaComponents.DELAYER.get(victim);
            if (!comp.isTempLifeActive()) {
                comp.setTempLifeActive(true);
                // 15秒临时生命 + 速度1
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0, false, false, true));
                // 临时生命结束后死于巫毒 — 在serverTick中处理
            }
            return false;
        });

        // 时间延长：游戏时间剩1分25秒时增加30秒
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
                if (game == null || !game.isRunning()) continue;
                // 检查游戏剩余时间 — 通过SRE API获取
                // 实际实现需要根据SRE的时间系统调整
            }
        });
    }

    // ========== 雇佣兵事件 ==========
    private static void registerMercenaryEvents() {
        // 反击机制
        AllowPlayerDeathWithKiller.EVENT.register((victim, killer, deathReason) -> {
            if (victim == null || killer == null || victim.level().isClientSide || MercenaryRole.INSTANCE == null) return true;
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(victim.level());
            if (game == null) return true;
            if (game.isRole(killer, MercenaryRole.INSTANCE)) {
                MercenaryComponent comp = VanillaComponents.MERCENARY.get(killer);
                if (comp.getCanRetaliate().contains(victim.getUUID())) {
                    return true; // 允许反击击杀
                }
                // 非反击目标不能击杀
                if (comp.getContractedTarget() == null || !comp.getContractedTarget().equals(victim.getUUID())) {
                    return false;
                }
            }
            return true;
        });
    }

    // ========== 彩虹苦力怕事件 ==========
    private static void registerCreeperEvents() {
        // 被枪击中触发自爆
        AllowPlayerDeathWithKiller.EVENT.register((victim, killer, deathReason) -> {
            if (victim == null || victim.level().isClientSide || CreeperRole.INSTANCE == null) return true;
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(victim.level());
            if (game == null || !game.isRole(victim, CreeperRole.INSTANCE)) return true;
            // 被枪击不死亡，启动自爆
            var comp = VanillaComponents.CREEPER.get(victim);
            if (!comp.isPrimed()) {
                comp.setPrimed(true);
                comp.setPrimeTime(60); // 3秒 = 60 ticks
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false, true));
            }
            return false;
        });

        // 自爆倒计时
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                for (ServerPlayer p : level.players()) {
                    var comp = VanillaComponents.CREEPER.get(p);
                    if (comp.isPrimed()) {
                        int time = comp.getPrimeTime() - 1;
                        if (time <= 0) {
                            comp.setPrimed(false);
                            comp.setPrimeTime(0);
                            // 自爆
                            Level world = p.level();
                            world.explode(p, p.getX(), p.getY(), p.getZ(), 3.0F, Level.ExplosionInteraction.MOB);
                            GameUtils.killPlayer(p, true, null, GameConstants.DeathReasons.VOODOO);
                        } else {
                            comp.setPrimeTime(time);
                        }
                    }
                }
            }
        });
    }

    // ========== 仇杀客事件 ==========
    private static void registerBloodFeudistEvents() {
        // 每60秒检测平民/警察
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.currentTimeMillis();
            for (ServerLevel level : server.getAllLevels()) {
                SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
                if (game == null || !game.isRunning()) continue;
                for (ServerPlayer p : level.players()) {
                    if (!game.isRole(p, BloodFeudistRole.INSTANCE)) continue;
                    var comp = VanillaComponents.BLOOD_FEUDIST.get(p);
                    if (now - comp.getLastCheckTime() >= 60000) {
                        comp.setLastCheckTime(now);
                        for (ServerPlayer target : level.players()) {
                            if (target == p || !GameUtils.isPlayerAliveAndSurvival(target)) continue;
                            SRERole role = game.getRole(target);
                            if (role != null && (role.isInnocent() || game.isKillerTeam(target))) {
                                // 50%概率获得拾取障碍
                                if (level.random.nextFloat() < 0.5f) {
                                    target.addEffect(new MobEffectInstance(VanillaEffects.PICKUP_BLOCK, 300, 0, false, true, true));
                                }
                            }
                        }
                    }
                }
            }
        });
    }

    // ========== 老人事件 ==========
    private static void registerOldManEvents() {
        // 购买轮椅时5%概率获得千里驹召唤器
        // 通过监听物品购买事件实现
    }

    // ========== 侩子手事件 ==========
    private static void registerExecutionerEvents() {
        // 杀死目标获得150金币
        OnPlayerDeathWithKiller.EVENT.register((victim, killer, deathReason) -> {
            if (killer == null || killer.level().isClientSide) return;
            // 检查是否是侩子手击杀目标
        });
    }

    // ========== 潜行者事件 ==========
    private static void registerStalkerEvents() {
        // 转阶段不发出声音
        // 二/三阶段可左键刀人
    }

    // ========== 亡灵之主事件 ==========
    private static void registerUndeadLordEvents() {
        // 商店半价
        // 骨杖感染值35
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL

---

### Task 10: 网络包 + 语言文件

**Files:**
- Create: `<workspace>\哈比列车原版职业修改\src\main\java\com\habitrain\vanillaoverride\net\VanillaPackets.java`
- Create: `<workspace>\哈比列车原版职业修改\src\main\resources\assets\vanilla_override\lang\zh_cn.json`

**Interfaces:**
- Consumes: Task 1-9
- Produces: 网络包注册 + 翻译

- [ ] **Step 1: 创建 VanillaPackets.java**

```java
package com.habitrain.vanillaoverride.net;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class VanillaPackets {
    private VanillaPackets() {}

    public static void register() {
        // 网络包注册（按需添加）
    }
}
```

- [ ] **Step 2: 创建 zh_cn.json**

```json
{
  "skill.vanilla_override.delayer.mark": "不死不休",
  "skill.vanilla_override.mercenary.contract": "契约",
  "skill.vanilla_override.creeper.primed": "自爆",
  "skill.vanilla_override.undead_lord.gather": "召集",
  "skill.vanilla_override.stalker.phase": "潜行",
  "skill.vanilla_override.blood_feudist.detect": "仇杀检测",
  "skill.vanilla_override.oldman.kili": "千里驹",
  "skill.vanilla_override.exampler.study": "做题",
  "skill.vanilla_override.executioner.retarget": "重选目标",
  "skill.vanilla_override.attendant.cleanse": "光明净化",
  "skill.vanilla_override.glitch_robot.hat": "夜视帽",
  "skill.vanilla_override.shadow_guard.trigger": "暗影守护",
  "item.vanilla_override.blank_contract": "空白契约",
  "item.vanilla_override.signed_contract": "已签订契约",
  "item.vanilla_override.executioner_pistol": "雇佣兵.处刑者手枪",
  "item.vanilla_override.fake_revolver": "假左轮手枪",
  "item.vanilla_override.kili_summoner": "千里驹召唤器",
  "effect.vanilla_override.pickup_block": "拾取障碍"
}
```

- [ ] **Step 3: 最终编译验证**

```bash
cd "<workspace>\哈比列车原版职业修改"
.\gradlew.bat build --no-daemon
```

Expected: BUILD SUCCESSFUL, jar 输出到 `build/libs/vanilla_override-1.0.0.jar` 并复制到 `../临时/vanilla_override-1.0.0.jar`
