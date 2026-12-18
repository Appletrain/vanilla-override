package com.habitrain.vanillaoverride.resources;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ResourceIntegrityTest {
    private static final Path ROOT = Path.of(System.getProperty("va.projectDir"));
    private static final Path RESOURCES = ROOT.resolve("src/main/resources");

    private static JsonObject json(Path path) throws Exception {
        try (var reader = Files.newBufferedReader(path)) { return JsonParser.parseReader(reader).getAsJsonObject(); }
    }

    @Test void fakeRevolverInheritsTheUpstreamModelWithoutTextureOverrides() throws Exception {
        var model = json(RESOURCES.resolve("assets/vanilla_override/models/item/fake_revolver.json"));
        assertEquals("noellesroles:item/fake_revolver", model.get("parent").getAsString());
        assertFalse(model.has("textures"));
    }

    @Test void everyJsonParsesAndModelsAndSoundsResolve() throws Exception {
        try (var files = Files.walk(RESOURCES)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var object = json(path);
                if (path.toString().contains("/models/")) {
                    if (!object.has("textures")) continue;
                    for (var texture : object.getAsJsonObject("textures").entrySet()) {
                        String id = texture.getValue().getAsString();
                        if (id.startsWith("vanilla_override:")) assertTrue(Files.exists(RESOURCES.resolve(
                                "assets/vanilla_override/textures/" + id.split(":", 2)[1] + ".png")), id);
                    }
                }
                if (path.getFileName().toString().equals("sounds.json")) for (var sound : object.entrySet()) {
                    for (var value : sound.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                        String id = value.isJsonPrimitive() ? value.getAsString() : value.getAsJsonObject().get("name").getAsString();
                        assertTrue(Files.exists(RESOURCES.resolve("assets/vanilla_override/sounds/" + id.split(":",2)[1] + ".ogg")), id);
                    }
                }
            }
        }
    }

    @Test void bilingualKeysCoverCodeItemsEffectsAndEveryBook() throws Exception {
        var zh = json(RESOURCES.resolve("assets/vanilla_override/lang/zh_cn.json"));
        var en = json(RESOURCES.resolve("assets/vanilla_override/lang/en_us.json"));
        assertEquals(zh.keySet(), en.keySet());
        var keys = Pattern.compile("\"((?:message|tooltip|item|entity|effect|skill|hud|key|category)\\.vanilla_override\\.[a-z0-9_.]+)\"");
        try (var files = Files.walk(ROOT.resolve("src/main/java"))) {
            for (Path path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (path.toString().contains("/test/")) continue;
                var matcher = keys.matcher(Files.readString(path));
                while (matcher.find()) assertTrue(zh.has(matcher.group(1)), path + ": " + matcher.group(1));
            }
        }
        for (String role : new String[]{"oldman","exampler","executioner","attendant","glitch_robot","shadow_guard",
                "better_vigilante","ninja","wind_yaose","gambler","patroller","stalker","delayer","mercenary","undead_lord","blood_feudist","creeper"}) {
            for (String suffix : new String[]{"full","simple","appendix","title"}) {
                String key = "rolebook.vanilla_override." + role + "." + suffix;
                assertTrue(zh.has(key), key);
                assertTrue(en.has(key), key);
                assertFalse(zh.get(key).getAsString().contains("完整机制说明"));
                assertFalse(en.get(key).getAsString().contains("Full mechanics for"));
            }
        }
        for (String item : new String[]{"harmless_revolver", "executioner_pistol", "fake_revolver", "mercenary_contract",
                "mercenary_shield", "camera_shears", "stalker_dagger", "stalker_dagger_offhand", "bone_wand",
                "plague_fog", "undead_sigil", "infection_amplifier", "kili_summoner", "pickup_block"}) {
            assertTrue(zh.has("item.vanilla_override." + item), item);
            assertTrue(Files.exists(RESOURCES.resolve("assets/vanilla_override/models/item/" + item + ".json")), item);
        }
        for (String key : zh.keySet()) {
            long z = zh.get(key).getAsString().chars().filter(c -> c == '%').count();
            long e = en.get(key).getAsString().chars().filter(c -> c == '%').count();
            assertEquals(z, e, key + " format arguments");
        }
    }
}
