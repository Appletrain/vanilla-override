package com.habitrain.vanillaoverride.mixin;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationContractTest {
    @Test void allSixteenGameplayPatchesAndTwoReplacementsRemainRegistered() throws Exception {
        var modify = ClassFiles.read("com/habitrain/vanillaoverride/modify/VanillaModifyDefinitions");
        Set<String> called = new HashSet<>();
        int submissions = 0;
        for (var method : modify.methods) for (var instruction : method.instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (method.name.equals("register") && call.owner.equals(modify.name)) called.add(call.name);
            if (call.owner.endsWith("/RoleExtensionRegistrar") && call.name.equals("modify")) submissions++;
            assertNotEquals("registerRole", call.name, "provider must not directly register SRE roles");
        }
        assertEquals(Set.of("registerOldMan", "registerExampler", "registerExecutioner", "registerAttendant",
                "registerGlitchRobot", "registerShadowGuard", "registerBetterVigilante", "registerNinja",
                "registerWindYaose", "registerGambler", "registerPatroller", "registerStalkerModify",
                "registerDelayerModify", "registerMercenaryModify", "registerUndeadLordModify",
                "registerBloodFeudistModify"), called);
        assertEquals(16, submissions);
        var replacement = ClassFiles.read("com/habitrain/vanillaoverride/role/ReplacementDefinitions");
        int replace = 0, overlay = 0;
        Set<String> keys = new HashSet<>();
        for (var method : replacement.methods) for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.endsWith("/RoleExtensionRegistrar")) {
                if (call.name.equals("replace")) replace++;
                if (call.name.equals("modify")) overlay++;
            }
            if (instruction instanceof LdcInsnNode value && value.cst instanceof String text) keys.add(text);
        }
        assertEquals(2, replace);
        assertEquals(1, overlay);
        assertTrue(keys.containsAll(Set.of("creeper_replace", "delayer_replace", "creeper_color")));
    }

    @Test void commonAndClientEntrypointsAndHudKeyMatch() throws Exception {
        Path resources = Path.of(System.getProperty("va.projectDir"), "src/main/resources");
        var metadata = JsonParser.parseString(Files.readString(resources.resolve("fabric.mod.json"))).getAsJsonObject();
        var entries = metadata.getAsJsonObject("entrypoints");
        assertFalse(entries.has("cardinal-components"));
        assertFalse(metadata.has("mixins"));
        assertFalse(metadata.has("accessWidener"));
        var slots = ClassFiles.read("com/habitrain/vanillaoverride/component/VanillaComponents");
        assertEquals(6, slots.fields.stream().filter(f -> f.desc.endsWith("/SparseRoleSlotKey;")).count());
        assertEquals("com.habitrain.vanillaoverride.VanillaRoleExtensions",
                entries.getAsJsonArray("habitrain:role_extensions").get(0).getAsString());
        assertEquals("com.habitrain.vanillaoverride.client.VanillaOverrideHud",
                entries.getAsJsonArray("habitrain:role_client_extensions").get(0).getAsString());
        assertEquals(">=2.2.0", metadata.getAsJsonObject("depends").get("habitrain_core").getAsString());
        var hud = ClassFiles.read("com/habitrain/vanillaoverride/client/VanillaOverrideHud");
        boolean key = false;
        for (var method : hud.methods) for (var instruction : method.instructions)
            if (instruction instanceof LdcInsnNode value && "delayer_replace".equals(value.cst)) key = true;
        assertTrue(key, "HUD must bind an actual common declaration, not the widget ID");
    }
}
