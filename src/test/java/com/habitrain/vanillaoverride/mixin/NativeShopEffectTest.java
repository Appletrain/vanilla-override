package com.habitrain.vanillaoverride.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeShopEffectTest {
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
