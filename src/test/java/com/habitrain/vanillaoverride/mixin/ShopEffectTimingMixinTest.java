package com.habitrain.vanillaoverride.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShopEffectTimingMixinTest {
    @Test
    void wrappersMatchTheExactOverloadsInTheActualSreDependency() throws Exception {
        ClassNode mixin = read("com/habitrain/vanillaoverride/mixin/ShopEffectTimingMixin");
        ClassNode upstream = read("io/wifi/starrailexpress/cca/SREPlayerShopComponent");
        int checked = 0;
        for (var handler : mixin.methods) {
            if (handler.visibleAnnotations == null) continue;
            for (var annotation : handler.visibleAnnotations) {
                if (!annotation.desc.equals("Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;")) continue;
                @SuppressWarnings("unchecked")
                List<String> selectors = (List<String>) annotation.values.get(annotation.values.indexOf("method") + 1);
                for (String selector : selectors) {
                    var matches = upstream.methods.stream().filter(method -> selector.equals(method.name)
                            || selector.equals(method.name + method.desc)).toList();
                    assertEquals(1, matches.size(), selector);
                    var target = matches.getFirst();
                    Type[] parameters = Type.getArgumentTypes(handler.desc);
                    assertArrayEquals(Type.getArgumentTypes(target.desc), Arrays.copyOf(parameters, parameters.length - 1));
                    assertEquals("com.llamalad7.mixinextras.injector.wrapoperation.Operation",
                            parameters[parameters.length - 1].getClassName());
                    assertEquals(Type.getReturnType(target.desc), Type.getReturnType(handler.desc));
                    checked++;
                }
            }
        }
        assertEquals(3, checked);
    }

    private static ClassNode read(String name) throws Exception {
        try (var stream = ShopEffectTimingMixinTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(stream, name);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }
}
