package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.net.RedNavyMusicPayload;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.agmas.noellesroles.game.roles.special.better_vigilante.BetterVigilantePlayerComponent;

import java.util.HashMap;
import java.util.Map;

/**
 * Server-authoritative anonymous state tracker for Red Navy Last Stand BGM.
 * Broadcasts only a boolean state transition so all players (alive and spectating) hear
 * unattenuated 2D music without leaking role identity to non-killers.
 */
public final class RedNavyMusicService {
    private static final Map<ResourceKey<Level>, Boolean> ACTIVE_BY_LEVEL = new HashMap<>();

    private RedNavyMusicService() {}

    public static void refresh(ServerLevel level) {
        if (level == null) return;
        boolean now = computeActive(level);
        ResourceKey<Level> key = level.dimension();
        boolean prev = Boolean.TRUE.equals(ACTIVE_BY_LEVEL.get(key));
        if (now == prev) return;
        if (now) {
            ACTIVE_BY_LEVEL.put(key, Boolean.TRUE);
        } else {
            ACTIVE_BY_LEVEL.remove(key);
        }
        broadcast(level, now);
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        boolean active = Boolean.TRUE.equals(ACTIVE_BY_LEVEL.get(player.serverLevel().dimension()));
        ServerPlayNetworking.send(player, new RedNavyMusicPayload(active));
    }

    public static void clearLevel(ServerLevel level) {
        if (level == null) return;
        if (Boolean.TRUE.equals(ACTIVE_BY_LEVEL.remove(level.dimension()))) {
            broadcast(level, false);
        }
    }

    public static void clearAll() {
        ACTIVE_BY_LEVEL.clear();
    }

    private static boolean computeActive(ServerLevel level) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
        if (game == null || !game.isRunning()) {
            return false;
        }
        for (ServerPlayer sp : level.players()) {
            if (!PlayerParticipation.isActive(sp)) continue;
            if (!VanillaRoleAccess.hasModifiedRole(sp, VanillaModifyDefinitions.BETTER_VIGILANTE)) continue;
            BetterVigilantePlayerComponent comp = BetterVigilantePlayerComponent.KEY.maybeGet(sp).orElse(null);
            if (comp != null && comp.lastStandActivated) {
                return true;
            }
        }
        return false;
    }

    private static void broadcast(ServerLevel level, boolean active) {
        RedNavyMusicPayload payload = new RedNavyMusicPayload(active);
        for (ServerPlayer player : level.players()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
