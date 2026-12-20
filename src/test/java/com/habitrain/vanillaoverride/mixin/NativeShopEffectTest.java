package com.habitrain.vanillaoverride.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeShopEffectTest {
    @Test void nativeAndModifiedExecutionersUseTheRegularPsychoPurchaseCooldown() throws Exception {
        for (String owner : java.util.List.of("org/agmas/noellesroles/init/RoleShopHandler",
                "com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions")) {
            int entries = 0;
            for (var inner : ClassFiles.read(owner).innerClasses) {
                if (!inner.name.startsWith(owner + "$")) continue;
                for (var method : ClassFiles.read(inner.name).methods) {
                    if (!method.name.equals("onBuy")) continue;
                    var steps = new java.util.ArrayList<String>();
                    for (var instruction : method.instructions) {
                        if (instruction instanceof MethodInsnNode call) steps.add(call.name);
                        if (instruction instanceof FieldInsnNode field) steps.add(field.name);
                    }
                    if (!steps.contains("startFrenzy")) continue;
                    entries++;
                    int source = steps.indexOf("ITEM_COOLDOWNS");
                    assertTrue(source > steps.indexOf("startFrenzy"), inner.name);
                    assertTrue(source < steps.lastIndexOf("PSYCHO_MODE"), inner.name);
                    assertTrue(steps.lastIndexOf("PSYCHO_MODE") < steps.indexOf("getOrDefault"), inner.name);
                    assertTrue(steps.indexOf("getOrDefault") < steps.indexOf("addCooldown"), inner.name);
                }
            }
            assertEquals(1, entries, owner);
        }
    }

    @Test void activationAndPurchaseScopeUseTheSameUpstreamCooldownRules() throws Exception {
        var shop = ClassFiles.read("io/wifi/starrailexpress/cca/SREPlayerShopComponent");
        var calls = new java.util.HashSet<String>();
        for (var method : shop.methods) for (var instruction : method.instructions)
            if (instruction instanceof MethodInsnNode call) calls.add(method.name + "." + call.name);
        assertTrue(calls.containsAll(java.util.List.of("tryBuy.begin", "tryBuy.close",
                "useBlackout.completeCooldown", "usePsychoMode.completeCooldown",
                "completeCooldown.completeSuccessfulEffect")));
    }
}
