package com.habitrain.vanillaoverride.mixin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import static org.junit.jupiter.api.Assertions.assertNotNull;

final class ClassFiles {
    private ClassFiles() {}

    static ClassNode read(String name) throws Exception {
        try (var stream = ClassFiles.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(stream, name);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }
}
