package com.habitrain.vanillaoverride.mixin;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

class ProductionBoundaryTest {
    @Test void commonPistolBytecodeContainsNoPhysicalClientReferences() throws Exception {
        var node = ClassFiles.read("com/habitrain/vanillaoverride/item/ExecutionerPistolItem");
        for (var method : node.methods) for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                assertFalse(call.owner.contains("/client/"), call.owner + "." + call.name);
                assertNotEquals("spawnHandParticle", call.name);
            }
        }
    }

    @Test void nativeBoneStaffUsesOneInfectionAmountForDamageAndMessage() throws Exception {
        var handler = ClassFiles.read("org/agmas/noellesroles/content/item/BoneStaffHandler");
        int fields = 0;
        for (var method : handler.methods) for (var instruction : method.instructions)
            if (instruction instanceof FieldInsnNode field && field.name.equals("undeadLordBoneStaffInfection")) {
                assertEquals("D", field.desc);
                fields++;
            }
        assertEquals(1, fields);
        var frenzy = ClassFiles.read("org/agmas/noellesroles/game/roles/killer/executioner/ShootingFrenzyPlayerComponent");
        assertTrue(frenzy.methods.stream().anyMatch(m -> m.name.equals("takeSavedMainhand")
                && m.desc.equals("()Lnet/minecraft/world/item/ItemStack;")));
    }

    @Test void undeadLordChecksBothFakeRevolversBeforeRepricing() throws Exception {
        var definitions = ClassFiles.read("com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions");
        for (var method : definitions.methods) {
            var checked = new java.util.HashSet<String>();
            for (var instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field && field.name.equals("FAKE_REVOLVER")) {
                    checked.add(field.owner);
                }
                if (instruction instanceof MethodInsnNode call && call.name.equals("halfPrice")) {
                    assertEquals(java.util.Set.of("com/habitrain/vanillaoverride/item/VanillaItems",
                            "org/agmas/noellesroles/init/ModItems"), checked);
                    return;
                }
            }
        }
        fail("Missing Undead Lord half-price transform");
    }

    @Test void frenzyAndPistolUseNormalDeathPathNeverForceKill() throws Exception {
        for (String name : new String[]{"event/VanillaBalance", "net/VanillaPackets", "item/FrenzyRevolver"}) {
            var node = ClassFiles.read("com/habitrain/vanillaoverride/" + name);
            for (var method : node.methods) for (var instruction : method.instructions)
                if (instruction instanceof MethodInsnNode call) assertNotEquals("forceKillPlayer", call.name, name);
        }
    }

    @Test void bothTemporaryWeaponsAreBoundAtIssueAndGuardedAgainstNativeFire() throws Exception {
        for (String path : java.util.List.of("item/FrenzyRevolver", "event/VanillaRoleService")) {
            var node = ClassFiles.read("com/habitrain/vanillaoverride/" + path);
            boolean bound = false;
            for (var method : node.methods) for (var instruction : method.instructions)
                if (instruction instanceof MethodInsnNode call && call.owner.endsWith("/BoundItemApi")
                        && call.name.equals("markTemporaryBound")) bound = true;
            assertTrue(bound, path);
        }
        var guards = ClassFiles.read("com/habitrain/vanillaoverride/event/VanillaBalance");
        var events = new java.util.HashSet<String>();
        for (var method : guards.methods) for (var instruction : method.instructions)
            if (instruction instanceof FieldInsnNode field) events.add(field.name);
        assertTrue(events.containsAll(java.util.List.of("BEFORE_GUN_FIRE", "PHASE_SECURITY_GUARD",
                "ALLOW_PICKUP", "ENTITY_LOAD", "BEFORE_SHOP_PURCHASE")));
    }

    @Test void oldManMountsAreProtectedBeforeSpawning() throws Exception {
        assertEquals("sre.protected_role_entity",
                com.habitrain.vanillaoverride.event.OldManMounts.PROTECTED_ROLE_ENTITY_TAG);

        var mounts = ClassFiles.read("com/habitrain/vanillaoverride/event/OldManMounts");
        var prepare = mounts.methods.stream()
                .filter(m -> m.name.equals("prepare") && m.desc.equals("(Lnet/minecraft/world/entity/Entity;)V"))
                .findFirst()
                .orElseThrow();
        boolean loadsProtectedTag = false;
        boolean callsAddTag = false;
        for (var instruction : prepare.instructions) {
            if (instruction instanceof org.objectweb.asm.tree.LdcInsnNode ldc
                    && "sre.protected_role_entity".equals(ldc.cst)) {
                loadsProtectedTag = true;
            }
            if (instruction instanceof MethodInsnNode call && call.name.equals("addTag")) {
                callsAddTag = true;
            }
        }
        assertTrue(loadsProtectedTag && callsAddTag,
                "OldManMounts.prepare must tag mounts with sre.protected_role_entity");

        for (String path : java.util.List.of("item/KiliSummonerItem", "event/VanillaRoleService")) {
            var node = ClassFiles.read("com/habitrain/vanillaoverride/" + path);
            boolean preparedBeforeSpawn = false;
            for (var method : node.methods) {
                boolean sawPrepare = false;
                for (var instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call
                            && call.owner.endsWith("/OldManMounts")
                            && call.name.equals("prepare")) {
                        sawPrepare = true;
                    }
                    if (sawPrepare && instruction instanceof MethodInsnNode call
                            && call.name.equals("addFreshEntity")) {
                        preparedBeforeSpawn = true;
                        break;
                    }
                }
            }
            assertTrue(preparedBeforeSpawn, path + " must call OldManMounts.prepare before addFreshEntity");
        }
    }
}
