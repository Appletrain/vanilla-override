package com.habitrain.vanillaoverride.client;

import com.habitrain.vanillaoverride.event.VanillaOverrideSounds;
import com.habitrain.vanillaoverride.net.RedNavyMusicPayload;
import io.wifi.starrailexpress.client.SREClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.atomic.AtomicLong;

/** Client-side 2D unattenuated Red Navy Last Stand music controller driven by server state. */
public final class RedNavyClientMusic {
    private static final AtomicLong CONNECTION_GENERATION = new AtomicLong();
    private static boolean serverActive;
    private static SoundInstance playing;

    private RedNavyClientMusic() {}

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> CONNECTION_GENERATION.incrementAndGet());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CONNECTION_GENERATION.incrementAndGet();
            client.execute(() -> reset(client));
        });
        ClientPlayNetworking.registerGlobalReceiver(RedNavyMusicPayload.ID, (payload, context) -> {
            final long expectedGen = CONNECTION_GENERATION.get();
            final boolean active = payload.active();
            context.client().execute(() -> {
                if (expectedGen != CONNECTION_GENERATION.get() || context.client().getConnection() == null) {
                    return;
                }
                serverActive = active;
                if (!active) {
                    stop(context.client());
                } else {
                    tick(context.client());
                }
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(RedNavyClientMusic::tick);
    }

    public static void tick(Minecraft client) {
        if (client == null) return;
        boolean shouldPlay = serverActive
                && client.player != null
                && client.level != null
                && SREClient.gameComponent != null
                && SREClient.gameComponent.isRunning();
        if (!shouldPlay) {
            stop(client);
            return;
        }
        if (playing == null || !client.getSoundManager().isActive(playing)) {
            start(client);
        }
    }

    private static void start(Minecraft client) {
        stop(client);
        playing = new SimpleSoundInstance(
                VanillaOverrideSounds.RED_NAVY.getLocation(),
                SoundSource.MASTER,
                0.85F,
                1.0F,
                SoundInstance.createUnseededRandom(),
                true,
                0,
                SoundInstance.Attenuation.NONE,
                0.0D,
                0.0D,
                0.0D,
                true);
        client.getSoundManager().play(playing);
    }

    private static void stop(Minecraft client) {
        if (playing == null) return;
        try {
            client.getSoundManager().stop(playing);
        } catch (Throwable ignored) {
        }
        playing = null;
    }

    public static void reset(Minecraft client) {
        serverActive = false;
        if (client != null) {
            stop(client);
        } else {
            playing = null;
        }
    }
}
