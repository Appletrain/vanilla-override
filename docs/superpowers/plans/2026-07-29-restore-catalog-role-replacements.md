# Restore Six Role Replacements Implementation Plan (historical, superseded)

> This July plan is not executable guidance. The approved December repair uses Core 2.0.40 v2 entrypoints, 17 MODIFY declarations and 2 REPLACE declarations. Follow the current task and `.claude/skills/using-habitrain-role-override/SKILL.md`; do not dispatch agents, restore six REPLACE roles, or use v1 signatures from this historical body.


> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restore the six catalog roles as active `REPLACE` overrides while retaining the remaining six roles as `MODIFY` overrides, with no same-target override conflicts or disabled-replacement gameplay behavior.

**Architecture:** The common Fabric initializer must submit catalog `REPLACE` definitions before Core freezes its registry. `VanillaModifyDefinitions` must register only the six roles intended to retain upstream identity. Event listeners remain process-lifetime registrations, but replacement-owned paths explicitly check `RoleOverrideApi.isReplaced(targetId)` and the assigned replacement role before applying behavior.

**Tech Stack:** Minecraft 1.21.1, Fabric Loom, Java 21, Cardinal Components API 6.1.1, `habitrain_core >= 2.0.0`, Star Rail Express 4.3.0.

## Global Constraints

- Keep the catalog roles as `REPLACE`: `noellesroles:delayer`, `noellesroles:mercenary`, `bouns:creeper`, `noellesroles:undead_lord`, `noellesroles:stalker`, and `noellesroles:blood_feudist`.
- Keep the live upstream roles as `MODIFY`: `noellesroles:oldman`, `noellesroles:exampler`, `noellesroles:executioner`, `noellesroles:attendant`, `noellesroles:glitch_robot`, and `habi_role_port:shadow_guard`.
- A target role must never receive both a `REPLACE` and a `MODIFY` definition: Core treats this combination as a conflict.
- Replacement role instances must not be registered directly with `TMMRoles`; Core owns their first registration when an entry becomes active.
- Gate all provider-owned replacement event paths with `RoleOverrideApi.isReplaced(targetId)`, then verify that the player holds that role's replacement instance.
- Preserve the existing `fabric.mod.json` dependency and CCA registrations.
- After every modification, run `./gradlew build --no-daemon` from this project and copy the remapped production JAR from `build/libs/` to `<workspace>\临时\`.

---

## File Structure

- Modify: `src/main/java/com/habitrain/vanillaoverride/VanillaOverrideMod.java` — restores early registration of all catalog `REPLACE` definitions.
- Modify: `src/main/java/com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions.java` — removes the six conflicting `MODIFY` definitions and retains only the six intended MODIFY targets.
- Modify: `src/main/java/com/habitrain/vanillaoverride/event/VanillaEvents.java` — gates replacement-owned events and replacement skill helpers by active Core replacement state.
- Modify: `src/main/java/com/habitrain/vanillaoverride/role/catalog/UndeadLordRole.java` — corrects the gather skill to charge the designed 10 coins and works with the restored replacement event boundary if needed.
- Verify: `src/main/java/com/habitrain/vanillaoverride/role/VanillaOverrideRoles.java` — must continue to be the one registration point for all six replacements.
- Verify: `src/main/resources/fabric.mod.json` — must continue to declare common initialization and CCA entries.

## Task 1: Restore catalog replacement registration and remove conflicting MODIFY definitions

**Files:**
- Modify: `src/main/java/com/habitrain/vanillaoverride/VanillaOverrideMod.java:2-23`
- Modify: `src/main/java/com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions.java:1-280`
- Verify: `src/main/java/com/habitrain/vanillaoverride/role/VanillaOverrideRoles.java:1-21`

**Interfaces:**
- Consumes: `VanillaOverrideRoles.init(): void`, which calls six catalog `register(): void` methods that each submit one `ReplaceRoleDefinition`.
- Produces: One `REPLACE` registration per catalog target and one `MODIFY` registration per retained upstream target, with no shared target IDs.

- [ ] **Step 1: Add the structural registration regression check before editing production code**

Create the following one-off PowerShell assertion in the project terminal. It must inspect source, not launch Minecraft:

```powershell
$main = Get-Content -Raw "src/main/java/com/habitrain/vanillaoverride/VanillaOverrideMod.java"
$modify = Get-Content -Raw "src/main/java/com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions.java"
if ($main -match 'VanillaOverrideRoles\.init\(\)' -and
    $modify -notmatch 'registerDelayer\(\)' -and
    $modify -notmatch 'registerMercenary\(\)' -and
    $modify -notmatch 'registerCreeper\(\)' -and
    $modify -notmatch 'registerStalker\(\)' -and
    $modify -notmatch 'registerUndeadLord\(\)' -and
    $modify -notmatch 'registerBloodFeudist\(\)') {
    exit 0
}
Write-Error 'Catalog replacement startup registration or conflicting MODIFY definitions are still present.'
exit 1
```

- [ ] **Step 2: Run the regression check and confirm it fails before the fix**

Run the Step 1 script.

Expected: non-zero exit with `Catalog replacement startup registration or conflicting MODIFY definitions are still present.` because `VanillaOverrideRoles.init()` is absent and the six MODIFY registration methods exist.

- [ ] **Step 3: Restore catalog registration in the common initializer**

In `VanillaOverrideMod.java`, restore the import and call directly after item registration, so all definitions are submitted in `ModInitializer.onInitialize()`:

```java
import com.habitrain.vanillaoverride.role.VanillaOverrideRoles;
```

```java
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
```

- [ ] **Step 4: Remove the six conflicting MODIFY registrations and their now-unused imports**

In `VanillaModifyDefinitions.java`:

1. Delete `DELAYER`, `MERCENARY`, `CREEPER`, `BLOOD_FEUDIST`, `STALKER`, and `UNDEAD_LORD` constants.
2. Remove the corresponding calls from `init()`:

```java
public static void init() {
    registerOldMan();
    registerExampler();
    registerExecutioner();
    registerAttendant();
    registerGlitchRobot();
    registerShadowGuard();
}
```

3. Delete these whole methods:
   - `registerDelayer()`
   - `registerMercenary()`
   - `registerCreeper()`
   - `registerBloodFeudist()`
   - `registerStalker()`
   - `registerUndeadLord()`
4. Remove imports that become unused solely due to those deleted methods, including `KillerKnifeShopEntry`, `TMMItems`, `DataComponents`, `ItemStack`, `Items`, `MercenaryPlayerComponent`, and `ArrayList` if no surviving method uses each import.

Do not remove the retained six `registerModify(...)` methods.

- [ ] **Step 5: Run the structural regression check and confirm it passes**

Run the Step 1 script again.

Expected: exit code `0` with no output.

- [ ] **Step 6: Compile the production code**

Run:

```powershell
./gradlew classes --no-daemon
```

Expected: `BUILD SUCCESSFUL`. Resolve only compilation failures caused by the removed MODIFY-only imports or declarations.

- [ ] **Step 7: Commit the isolated registration-boundary change**

```powershell
git add src/main/java/com/habitrain/vanillaoverride/VanillaOverrideMod.java src/main/java/com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions.java
git commit -m "fix: restore catalog role replacements"
```

## Task 2: Gate catalog replacement behavior by effective Core state

**Files:**
- Modify: `src/main/java/com/habitrain/vanillaoverride/event/VanillaEvents.java:50-140,210-265`
- Modify: `src/main/java/com/habitrain/vanillaoverride/role/catalog/UndeadLordRole.java:47-66`

**Interfaces:**
- Consumes: `RoleOverrideApi.isReplaced(ResourceLocation targetRoleId): boolean`, each catalog role's `TARGET` and `INSTANCE`, and `SREGameWorldComponent.isRole(Player, SRERole): boolean`.
- Produces: Replacement mechanics only run while their own `REPLACE` entry is active; disabling it restores the upstream target without provider behavior leaking onto it.

- [ ] **Step 1: Add a failing source-level assertion for all replacement event guards**

Run this PowerShell check:

```powershell
$events = Get-Content -Raw "src/main/java/com/habitrain/vanillaoverride/event/VanillaEvents.java"
$targets = @(
    'DelayerRole.TARGET',
    'MercenaryRole.TARGET',
    'CreeperRole.TARGET',
    'BloodFeudistRole.TARGET'
)
$missing = $targets | Where-Object { $events -notmatch [regex]::Escape("RoleOverrideApi.isReplaced($_)") }
if ($missing.Count -eq 0) { exit 0 }
Write-Error ("Missing replacement-state guards: " + ($missing -join ', '))
exit 1
```

- [ ] **Step 2: Run the assertion and confirm it fails before adding guards**

Run the Step 1 script.

Expected: failure listing all four target constants because the existing catalog listeners only test role object identity.

- [ ] **Step 3: Gate each replacement event handler before reading or changing provider state**

In `VanillaEvents.java`, add `RoleOverrideApi.isReplaced(...)` checks to every catalog replacement pathway. The first condition in each handler must reject disabled replacements before component state is read:

```java
if (victim == null
        || victim.level().isClientSide
        || !RoleOverrideApi.isReplaced(DelayerRole.TARGET)
        || DelayerRole.INSTANCE == null) {
    return true;
}
```

```java
if (victim == null
        || killer == null
        || victim.level().isClientSide
        || !RoleOverrideApi.isReplaced(MercenaryRole.TARGET)
        || MercenaryRole.INSTANCE == null) {
    return true;
}
```

```java
if (victim == null
        || victim.level().isClientSide
        || !RoleOverrideApi.isReplaced(CreeperRole.TARGET)
        || CreeperRole.INSTANCE == null) {
    return true;
}
```

For the blood-feudist server tick, skip the entire catalog behavior before iterating levels:

```java
ServerTickEvents.END_SERVER_TICK.register(server -> {
    if (!RoleOverrideApi.isReplaced(BloodFeudistRole.TARGET)) {
        return;
    }
    // existing level/player loop
});
```

For `toggleDelayerMark`, replace the MODIFY check with a REPLACE check and retain the replacement-role identity check:

```java
if (!RoleOverrideApi.isReplaced(DelayerRole.TARGET)
        || !isReplacementRole(player, DelayerRole.INSTANCE)) {
    return false;
}
```

Add one local helper at the end of `VanillaEvents.java` to centralize identity validation:

```java
private static boolean isReplacementRole(Player player, SRERole replacement) {
    if (replacement == null) {
        return false;
    }
    SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
    return game != null && game.isRole(player, replacement);
}
```

Use this helper for the catalog handlers where it makes the identity test clearer. Do not apply it to retained MODIFY methods; those must continue to compare against their upstream `ResourceLocation` through `isRole(player, targetId)`.

- [ ] **Step 4: Charge the documented cost in the replacement-owned undead gather skill**

`UndeadLordRole` owns a replacement role rather than the removed MODIFY definition. Update its skill callback so it delegates to a replacement-aware helper that verifies active replacement state, charges exactly 10 coins, and then gathers valid undead-role players. Add this public method in `VanillaEvents.java`:

```java
public static boolean gatherUndeadReplacement(ServerPlayer player) {
    if (!RoleOverrideApi.isReplaced(UndeadLordRole.TARGET)
            || !isReplacementRole(player, UndeadLordRole.INSTANCE)) {
        return false;
    }

    var shop = io.wifi.starrailexpress.cca.SREPlayerShopComponent.KEY.get(player);
    if (shop.balance < 10) {
        return false;
    }

    List<UndeadEntity> ownedUndead = new ArrayList<>();
    for (var entity : player.serverLevel().getAllEntities()) {
        if (entity instanceof UndeadEntity undead
                && undead.isAlive()
                && player.getUUID().equals(undead.getOwnerUuid())) {
            ownedUndead.add(undead);
        }
    }
    if (ownedUndead.isEmpty()) {
        return false;
    }

    shop.addToBalance(-10);
    for (int i = 0; i < ownedUndead.size(); i++) {
        double angle = (Math.PI * 2.0D * i) / ownedUndead.size();
        double x = player.getX() + Math.cos(angle) * 1.5D;
        double z = player.getZ() + Math.sin(angle) * 1.5D;
        ownedUndead.get(i).teleportTo(x, player.getY(), z);
    }
    return true;
}
```

Then replace the callback in `UndeadLordRole.java` with:

```java
ctx -> VanillaEvents.gatherUndeadReplacement(ctx.player())
```

Remove the now-unused `SREGameWorldComponent`, `GameUtils`, `ServerPlayer`, and `Vec3` imports from `UndeadLordRole.java`.

- [ ] **Step 5: Re-run the source-level assertion and confirm it passes**

Run the Step 1 script again.

Expected: exit code `0` with no output.

- [ ] **Step 6: Compile and run the full clean build**

Run:

```powershell
./gradlew build --no-daemon
```

Expected: `BUILD SUCCESSFUL`, including `remapJar`.

- [ ] **Step 7: Commit the behavior gates**

```powershell
git add src/main/java/com/habitrain/vanillaoverride/event/VanillaEvents.java src/main/java/com/habitrain/vanillaoverride/role/catalog/UndeadLordRole.java
git commit -m "fix: gate replacement role behavior"
```

## Task 3: Deliver the built mod and conduct dedicated-server acceptance verification

**Files:**
- Verify: `build/libs/*.jar`
- Deliver: `<workspace>\临时\<remapped production jar>`
- Verify: `src/main/resources/fabric.mod.json:9-31`

**Interfaces:**
- Consumes: Built remapped Fabric JAR, identical server/client mod sets, Core role-override configuration UI.
- Produces: A delivered JAR and runtime evidence that all six REPLACE entries are active without conflict and all six retained entries remain MODIFY.

- [ ] **Step 1: Copy the remapped JAR to the required delivery directory**

First inspect the generated production JAR names:

```powershell
Get-ChildItem build/libs -Filter '*.jar' | Select-Object Name, Length
```

Then copy the non-sources remapped JAR:

```powershell
Copy-Item "build/libs/<archives_base_name>-<version>.jar" "<workspace>\临时\" -Force
```

Expected: exactly the remapped production JAR is present in `<workspace>\临时\`; do not distribute the `-sources.jar`.

- [ ] **Step 2: Verify the packaged metadata still exposes common initialization and required dependencies**

Run:

```powershell
Get-Content -Raw "build/resources/main/fabric.mod.json"
```

Expected: `main` contains `com.habitrain.vanillaoverride.VanillaOverrideMod`; `depends` includes `habitrain_core`, `starrailexpress`, and `habi_role_port`; `cardinal-components` includes all six catalog component IDs.

- [ ] **Step 3: Start a dedicated server and client with identical mod sets**

Place the delivered JAR and the exact compatible Core/SRE/provider jars on both sides. Start the dedicated server, connect as a permission-level-4 operator, and open the Core role-override page.

Expected catalog entries, each `ACTIVE` and `REPLACE`:

```text
noellesroles:delayer       -> vanilla_override:delayer
noellesroles:mercenary     -> vanilla_override:mercenary
bouns:creeper              -> vanilla_override:creeper
noellesroles:undead_lord   -> vanilla_override:undead_lord
noellesroles:stalker       -> vanilla_override:stalker
noellesroles:blood_feudist -> vanilla_override:blood_feudist
```

Expected retained entries, each `ACTIVE` and `MODIFY`:

```text
noellesroles:oldman
noellesroles:exampler
noellesroles:executioner
noellesroles:attendant
noellesroles:glitch_robot
habi_role_port:shadow_guard
```

There must be no `CONFLICT` status.

- [ ] **Step 4: Verify assignment, presentation, and enable/disable boundaries for each replacement**

For each of the six replacement targets:

1. With its entry enabled, confirm the old target ID is absent from assignment choices, role-book selection, and command suggestions.
2. Confirm the `vanilla_override:*` replacement ID appears in all three locations and its replacement role-book pages render.
3. Assign the replacement and exercise its relevant provider mechanic once.
4. Disable only that entry through the Core UI; confirm the upstream role returns and provider-owned event behavior no longer runs.
5. Re-enable it and confirm the replacement returns immediately without restarting the server.

- [ ] **Step 5: Record the exact acceptance result before final completion**

Record each entry's status and the server build output in the implementation notes or commit message. If any entry is `INVALID` or `CONFLICT`, do not claim success; capture its Core status message and return to root-cause investigation.

- [ ] **Step 6: Confirm the worktree state**

Run:

```powershell
git status --short
```

Expected: only intentional source/doc changes, with no accidental `.gradle/`, `build/`, or IDE cache files staged.

## Plan Self-Review

- **Spec coverage:** Task 1 restores all six catalog REPLACE registrations and removes all same-target MODIFY definitions. Task 2 ensures disabled replacements do not retain provider event behavior. Task 3 validates Core statuses, presentation, assignment filtering, disable/restore behavior, build, and JAR delivery.
- **Placeholder scan:** The only `<archives_base_name>-<version>` notation occurs in a command that explicitly instructs the implementer to substitute the generated non-sources JAR name obtained in the immediately preceding command.
- **Type consistency:** All event gates use `RoleOverrideApi.isReplaced(ResourceLocation)`. `isReplacementRole(Player, SRERole)` consistently confirms the exact assigned replacement object. Retained modifications remain guarded by `RoleOverrideApi.isModified(ResourceLocation)` and upstream ID comparisons.
