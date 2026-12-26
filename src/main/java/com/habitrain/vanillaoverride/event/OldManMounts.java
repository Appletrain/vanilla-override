package com.habitrain.vanillaoverride.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.Horse;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Only provider-created entities are visited; ordinary world entities are never scanned. */
public final class OldManMounts {
    public static final String PROTECTED_ROLE_ENTITY_TAG = "sre.protected_role_entity";
    private static final Map<ServerLevel, Set<UUID>> MOUNTS = new HashMap<>();
    private static final EntityRoundScope<ServerLevel> ROUNDS = new EntityRoundScope<>("vanilla_override.mount_round.");
    private OldManMounts() {}

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!entity.getTags().contains(com.habitrain.vanillaoverride.item.KiliSummonerItem.KILI_TAG)
                    && !entity.getTags().contains("vanilla_override.kili_pig")) return;
            var game = io.wifi.starrailexpress.cca.SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
            if (game == null || !game.isRunning() || !ROUNDS.current(level, entity.getTags())) entity.discard();
            else track(entity);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            MOUNTS.clear();
            ROUNDS.clear();
        });
    }

    public static void prepare(Entity entity) {
        entity.addTag(PROTECTED_ROLE_ENTITY_TAG);
        if (entity.level() instanceof ServerLevel level) entity.addTag(ROUNDS.token(level));
    }

    public static void track(Entity entity) {
        if (entity.level() instanceof ServerLevel level)
            MOUNTS.computeIfAbsent(level, ignored -> new HashSet<>()).add(entity.getUUID());
    }

    public static void tick(ServerLevel level) {
        Set<UUID> ids = MOUNTS.get(level);
        if (ids == null) return;
        ids.removeIf(id -> {
            Entity entity = level.getEntity(id);
            if (entity == null || !entity.isAlive()) return true;
            if (entity instanceof Horse horse && horse.getControllingPassenger() instanceof ServerPlayer rider
                    && !VanillaRoleService.canSummonOldMan(rider)) {
                horse.kill(); // never kill the rider
                return true;
            }
            return false;
        });
        if (ids.isEmpty()) MOUNTS.remove(level);
    }

    public static void clear(ServerLevel level) {
        ROUNDS.clear(level);
        Set<UUID> ids = MOUNTS.remove(level);
        if (ids == null) return;
        for (UUID id : ids) {
            Entity entity = level.getEntity(id);
            if (entity != null) entity.discard();
        }
    }
}
