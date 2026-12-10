package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.compat.PortCompatibility;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

class PortModifierDelayMixinTest {
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String SERVER_PLAYER = "net/minecraft/server/level/ServerPlayer";
    private static final String TICK_TASK = "net/minecraft/server/TickTask";

    @Test void actualJarMatchesInvocationShapeWithoutSyntheticOrdinals() throws Exception {
        ClassNode upstream = read("com/habi/roleport/modifier/PortModifiers");
        assertNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
        for (var method : upstream.methods)
            if ((method.access & Opcodes.ACC_SYNTHETIC) != 0) method.name = "differentLambdaNumber" + method.name.hashCode();
        assertNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
    }

    @Test void dependencyDriftDisablesAdapterRatherThanCrashing() throws Exception {
        ClassNode upstream = read("com/habi/roleport/modifier/PortModifiers");
        upstream.methods.removeIf(method -> method.name.equals("activateConcussionBody"));
        assertNotNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
        upstream = read("com/habi/roleport/modifier/PortModifiers");
        for (var method : upstream.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.name.equals("tell")) {
                    method.instructions.remove(call);
                    assertNotNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
                    return;
                }
            }
        }
        upstream = read("com/habi/roleport/modifier/PortModifiers");
        upstream.methods.removeIf(method -> method.name.equals("deactivateConcussionBody"));
        assertNotNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
        upstream = read("com/habi/roleport/modifier/PortModifiers");
        var probe = new org.objectweb.asm.tree.MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC,
                "brokenTell", "(Ljava/lang/Object;)V", null, null);
        probe.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TICK_TASK, "<init>", "()V", false));
        probe.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/server/MinecraftServer",
                "tell", "(Ljava/lang/Runnable;)V", false));
        upstream.methods.add(probe);
        assertNotNull(PortCompatibility.incompatibility(upstream, PLAYER, SERVER_PLAYER, TICK_TASK));
    }

    static ClassNode read(String name) throws Exception {
        try (var stream = PortModifierDelayMixinTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(stream, name);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }
}
