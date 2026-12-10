package com.habitrain.vanillaoverride.client;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.event.StalkerDashService;
import com.habitrain.vanillaoverride.net.StalkerDashPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class VanillaOverrideKeybinds {
    public static final KeyMapping STALKER_DASH = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.vanilla_override.stalker_dash",
                    GLFW.GLFW_KEY_KP_0,
                    "category.vanilla_override.abilities"
            )
    );

    private VanillaOverrideKeybinds() {}

    private static boolean knife(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof org.agmas.noellesroles.content.item.StalkerKnifeItem
                || stack.is(com.habitrain.vanillaoverride.item.VanillaItems.STALKER_DAGGER)
                || stack.is(com.habitrain.vanillaoverride.item.VanillaItems.STALKER_DAGGER_OFFHAND);
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (STALKER_DASH.consumeClick()) {
                // Intent only; the server checks effective role, phase, running and cooldown.
                boolean hasStalkerDagger = knife(client.player.getMainHandItem()) || knife(client.player.getOffhandItem());
                if (hasStalkerDagger) {
                    ClientPlayNetworking.send(StalkerDashPayload.INSTANCE);
                }
            }
        });
    }
}