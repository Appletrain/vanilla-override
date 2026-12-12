package com.habitrain.vanillaoverride.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

class ProductionBoundaryTest {
    @Test void commonPistolBytecodeContainsNoPhysicalClientReferences() throws Exception {
        var node = PortModifierDelayMixinTest.read("com/habitrain/vanillaoverride/item/ExecutionerPistolItem");
        for (var method : node.methods) for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                assertFalse(call.owner.contains("/client/"), call.owner + "." + call.name);
                assertNotEquals("spawnHandParticle", call.name);
            }
        }
    }

    @Test void nativeBoneStaffFieldAndOwnershipAccessorMatchActualDependency() throws Exception {
        var handler = PortModifierDelayMixinTest.read("org/agmas/noellesroles/content/item/BoneStaffHandler");
        int fields = 0;
        for (var method : handler.methods) for (var instruction : method.instructions)
            if (instruction instanceof FieldInsnNode field && field.name.equals("undeadLordBoneStaffInfection")) {
                assertEquals("D", field.desc);
                fields++;
            }
        assertEquals(2, fields, "infection and native displayed amount must both be adapted");
        var frenzy = PortModifierDelayMixinTest.read("org/agmas/noellesroles/game/roles/killer/executioner/ShootingFrenzyPlayerComponent");
        assertTrue(frenzy.fields.stream().anyMatch(f -> f.name.equals("savedMainhandItem")
                && f.desc.equals("Lnet/minecraft/world/item/ItemStack;")));
        assertTrue(frenzy.fields.stream().anyMatch(f -> f.name.equals("savedMainhandSlot")
                && f.desc.equals("I")));
    }

    @Test void frenzyAndPistolUseNormalDeathPathNeverForceKill() throws Exception {
        for (String name : new String[]{"event/ExecutionerTargetRuntime", "net/VanillaPackets", "mixin/ExecutionerGunDropMixin"}) {
            var node = PortModifierDelayMixinTest.read("com/habitrain/vanillaoverride/" + name);
            for (var method : node.methods) for (var instruction : method.instructions)
                if (instruction instanceof MethodInsnNode call) assertNotEquals("forceKillPlayer", call.name, name);
        }
    }

    @Test void gameplayAdaptersTargetExistingNativeMethods() throws Exception {
        for (String name : new String[]{"MercenaryComponentMixin", "StalkerPlayerComponentMixin", "StalkerAttackMixin",
                "ExamplerEnergyMixin", "BloodFeudistComponentMixin", "PsychoLifecycleMixin",
                "FrenzyLifecycleMixin", "FrenzyStopRestoreMixin", "TemporaryWeaponUseMixin"}) {
            var node = PortModifierDelayMixinTest.read("com/habitrain/vanillaoverride/mixin/" + name);
            String targetName = switch (name) {
                case "MercenaryComponentMixin" -> "org/agmas/noellesroles/game/roles/neutral/mercenary/MercenaryPlayerComponent";
                case "StalkerPlayerComponentMixin" -> "org/agmas/noellesroles/game/roles/killer/stalker/StalkerPlayerComponent";
                case "StalkerAttackMixin" -> "net/minecraft/server/level/ServerPlayer";
                case "BloodFeudistComponentMixin" -> "org/agmas/noellesroles/game/roles/killer/blood_feudist/BloodFeudistPlayerComponent";
                case "PsychoLifecycleMixin" -> "io/wifi/starrailexpress/cca/SREPlayerPsychoComponent";
                case "FrenzyLifecycleMixin", "FrenzyStopRestoreMixin" ->
                        "org/agmas/noellesroles/game/roles/killer/executioner/ShootingFrenzyPlayerComponent";
                case "TemporaryWeaponUseMixin" -> "io/wifi/starrailexpress/network/original/GunShootPayload$Receiver";
                default -> "io/wifi/starrailexpress/cca/SREAbilityPlayerComponent";
            };
            var target = PortModifierDelayMixinTest.read(targetName);
            for (var method : node.methods) {
                if (method.visibleAnnotations == null) continue;
                for (var annotation : method.visibleAnnotations) {
                    if (!annotation.desc.endsWith("/Inject;") && !annotation.desc.endsWith("/WrapMethod;")) continue;
                    int index = annotation.values.indexOf("method");
                    Object raw = annotation.values.get(index + 1);
                    @SuppressWarnings("unchecked")
                    var selectors = raw instanceof java.util.List<?> list
                            ? (java.util.List<String>) list
                            : java.util.List.of((String) raw);
                    for (String selector : selectors) assertTrue(target.methods.stream()
                            .anyMatch(m -> selector.equals(m.name) || selector.equals(m.name + m.desc)),
                            name + " -> " + selector);
                }
            }
        }
    }
}
