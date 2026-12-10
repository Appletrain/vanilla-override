package com.habitrain.vanillaoverride.event;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameTrueStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import org.agmas.harpymodloader.events.GameInitializeEvent;
import org.agmas.noellesroles.init.ModEffects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Compatibility fixes for the modifiers shipped by habi_role_port. */
public final class PortModifierFixes {
    private static final RoundTaskQueue<ServerLevel> TASKS = new RoundTaskQueue<>();
    private static final Logger LOGGER = LoggerFactory.getLogger("vanilla_override/port");
    private record OwnedBan(UUID playerId, ServerLevel level, MobEffectInstance effect, long expires) {}
    private static final Map<UUID, OwnedBan> OWNED_MOVE_BANED = new HashMap<>();

    private PortModifierFixes() {}

    public static void register() {
        GameInitializeEvent.EVENT.register((level, game, players) -> clear(level));
        OnGameTrueStarted.EVENT.register(PortModifierFixes::clear);
        OnGameEnd.EVENT.register((level, game) -> clear(level));
        ServerWorldEvents.UNLOAD.register((server, level) -> clear(level));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> releaseMoveBan(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> releaseMoveBan(player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (var level : server.getAllLevels()) clear(level);
            TASKS.clear();
            OWNED_MOVE_BANED.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                var game = SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
                if (game != null && game.isRunning()) TASKS.tick(level, server.getTickCount());
                else clear(level);
            }
        });
    }

    private static void clear(ServerLevel level) {
        TASKS.clear(level);
        var server = level.getServer();
        for (var ban : java.util.List.copyOf(OWNED_MOVE_BANED.values())) {
            if (ban.level == level) {
                ServerPlayer player = server != null ? server.getPlayerList().getPlayer(ban.playerId) : null;
                if (player != null) releaseMoveBan(player);
                else OWNED_MOVE_BANED.remove(ban.playerId);
            }
        }
    }

    public static void schedule(ServerLevel level, Runnable action) {
        if (!(action instanceof TickTask task)) {
            LOGGER.warn("Port modifier supplied a non-TickTask delay; running it once on the server thread");
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), action));
            return;
        }
        TASKS.schedule(level, task.getTick(), task);
    }

    public static void claimMoveBan(ServerPlayer player, int ticks) {
        if (player == null || player.hasEffect(ModEffects.MOVE_BANED)) return;
        var effect = new MobEffectInstance(ModEffects.MOVE_BANED, ticks, 0, false, false, false);
        if (player.addEffect(effect)) {
            OWNED_MOVE_BANED.put(player.getUUID(), new OwnedBan(player.getUUID(), player.serverLevel(),
                    player.getEffect(ModEffects.MOVE_BANED), player.level().getGameTime() + ticks));
        }
    }

    public static void releaseMoveBan(ServerPlayer player) {
        if (player == null) return;
        OwnedBan owned = OWNED_MOVE_BANED.remove(player.getUUID());
        var current = player.getEffect(ModEffects.MOVE_BANED);
        // A refreshed/stronger effect now belongs to its new source. Never delete that source's ban.
        if (owned != null && current != null && current == owned.effect && current.getAmplifier() == 0
                && current.getDuration() <= Math.max(0, owned.expires - player.level().getGameTime()) + 1)
            player.removeEffect(ModEffects.MOVE_BANED);
    }
}
