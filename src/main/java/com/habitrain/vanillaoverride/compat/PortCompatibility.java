package com.habitrain.vanillaoverride.compat;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Bytecode-shape guard shared by startup and the regression test, independent of lambda numbering. */
public final class PortCompatibility {
    private PortCompatibility() {}
    public static String incompatibility(ClassNode target, String playerType, String serverPlayerType,
                                          String tickTaskType) {
        int submissions = 0;
        for (var method : target.methods) {
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)
                        || !call.desc.equals("(Ljava/lang/Runnable;)V")) continue;
                // The erased tell invocation keeps its unmapped name; owner varies by namespace.
                boolean tickTask = false;
                for (var previous = call.getPrevious(); previous != null; previous = previous.getPrevious()) {
                    if (previous instanceof MethodInsnNode constructor && constructor.name.equals("<init>")
                            && constructor.owner.equals(tickTaskType)) { tickTask = true; break; }
                    if (previous instanceof MethodInsnNode) break;
                }
                if (!tickTask) continue;
                submissions++;
                long players = java.util.Arrays.stream(Type.getArgumentTypes(method.desc))
                        .filter(type -> playerType.equals(type.getInternalName())).count();
                if (players == 0) return "delayed callback has no Player argument: " + method.name;
            }
        }
        if (submissions != 0 && submissions != 2) return "expected zero or two delayed submissions, found " + submissions;
        boolean activate = target.methods.stream().anyMatch(m -> m.name.equals("activateConcussionBody")
                && m.desc.equals("(L" + serverPlayerType + ";I)V"));
        boolean deactivate = target.methods.stream().anyMatch(m -> m.name.equals("deactivateConcussionBody")
                && m.desc.equals("(L" + serverPlayerType + ";)V"));
        return activate && deactivate ? null : "concussion lifecycle signatures changed";
    }
}
