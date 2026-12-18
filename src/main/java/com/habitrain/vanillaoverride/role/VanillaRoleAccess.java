package com.habitrain.vanillaoverride.role;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import com.habitrain.core.api.role.v2.EffectiveRole;
import com.habitrain.core.api.role.v2.RoleCatalogApi;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.RoleSnapshot;
import com.habitrain.core.api.role.v2.RoleSnapshotId;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Read-only v2 catalog access plus the live SRE-role identity guard. */
public final class VanillaRoleAccess {
    public static final ResourceLocation CREEPER_ID = VanillaOverrideIds.id("creeper");
    public static final ResourceLocation CREEPER_TARGET = VanillaOverrideIds.bounsRole("creeper");
    public static final ResourceLocation DELAYER_ID = VanillaOverrideIds.id("delayer");
    public static final ResourceLocation DELAYER_TARGET = VanillaOverrideIds.noellesRole("delayer");

    private static final ConcurrentHashMap<ResourceLocation, RoleKey> ROLE_KEYS = new ConcurrentHashMap<>();
    private static volatile SnapshotCache snapshotCache;

    private VanillaRoleAccess() {}

    public static boolean isModified(ResourceLocation id) {
        if (id == null) return false;
        try {
            return resolve(id).modified();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static boolean isReplaced(ResourceLocation id) {
        if (id == null) return false;
        try {
            return resolve(id).replaced();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static Optional<EffectiveRole> find(ResourceLocation id) {
        if (id == null) return Optional.empty();
        try {
            return Optional.ofNullable(resolve(id).effective());
        } catch (RuntimeException ignored) {
            return Optional.empty();
        }
    }

    public static boolean hasLiveRole(ServerPlayer player, ResourceLocation targetId,
                                      ResourceLocation replacementId) {
        return hasRole(player, targetId, replacementId)
                && PlayerParticipation.isActive(player);
    }

    public static boolean hasRole(ServerPlayer player, ResourceLocation targetId,
                                  ResourceLocation replacementId) {
        if (player == null || targetId == null || replacementId == null) return false;
        try {
            ResolvedRole resolved = resolve(targetId);
            EffectiveRole effective = resolved.effective();
            if (!resolved.replaced() || effective == null || !replacementId.equals(effective.id())) return false;

            SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
            if (game == null || !game.isRunning()) return false;
            SRERole actual = game.getRole(player);
            SRERole expected = effective.role();
            return actual != null && expected != null && actual == expected;
        } catch (RuntimeException ignored) {
            // A catalog can be unavailable during early bootstrap or teardown. Runtime gates fail closed.
            return false;
        }
    }

    /** Authorization requires a running round as well as canonical live role identity. */
    public static boolean hasModifiedRole(Player player, ResourceLocation roleId) {
        if (player == null || roleId == null) return false;
        var game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && game.isRunning() && hasAssignedModifiedRole(player, game, roleId);
    }

    /**
     * Checks whether a modified role rule is active for the current running round, verifying the
     * preferred owner (e.g., killer) when present, or falling back to any assigned holder in the level.
     */
    public static boolean hasActiveModifiedRole(net.minecraft.world.level.Level level, Player preferredOwner, ResourceLocation roleId) {
        if (level == null || roleId == null) return false;
        try {
            ResolvedRole resolved = resolve(roleId);
            if (!resolved.modified() || resolved.role() == null) return false;
            var game = SREGameWorldComponent.KEY.getNullable(level);
            if (game == null || !game.isRunning()) return false;
            SRERole expected = resolved.role();
            if (preferredOwner != null) {
                return game.getRole(preferredOwner) == expected;
            }
            for (Player candidate : level.players()) {
                if (game.getRole(candidate) == expected) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Initialization/teardown must also work before start and after the running flag is cleared. */
    public static boolean hasAssignedModifiedRole(Player player, ResourceLocation roleId) {
        if (player == null || roleId == null) return false;
        var game = SREGameWorldComponent.KEY.getNullable(player.level());
        return game != null && hasAssignedModifiedRole(player, game, roleId);
    }

    private static boolean hasAssignedModifiedRole(Player player, SREGameWorldComponent game, ResourceLocation roleId) {
        try {
            ResolvedRole resolved = resolve(roleId);
            return resolved.modified() && resolved.role() != null && game.getRole(player) == resolved.role();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static ResolvedRole resolve(ResourceLocation id) {
        RoleCatalogApi catalog = catalog();
        RoleSnapshotId snapId = catalog.snapshot();
        SnapshotCache cache = snapshotCache;
        if (cache != null && cache.snapshotId.equals(snapId)) {
            return cache.get(id);
        }
        RoleSnapshot frozen = catalog.currentSnapshot().orElse(null);
        if (frozen != null) {
            SnapshotCache next = new SnapshotCache(frozen.id(), frozen, new ConcurrentHashMap<>());
            snapshotCache = next;
            return next.get(id);
        }
        RoleKey k = key(id);
        EffectiveRole effective = catalog.find(k).orElse(null);
        return new ResolvedRole(
                catalog.isModified(k),
                catalog.isReplaced(k),
                effective,
                effective != null ? effective.role() : null);
    }

    private static RoleCatalogApi catalog() {
        return RoleCatalogApi.instance();
    }

    private static RoleKey key(ResourceLocation id) {
        return ROLE_KEYS.computeIfAbsent(id, RoleKey::of);
    }

    private record ResolvedRole(boolean modified, boolean replaced, EffectiveRole effective, SRERole role) {}

    private record SnapshotCache(
            RoleSnapshotId snapshotId,
            RoleSnapshot snapshot,
            ConcurrentHashMap<ResourceLocation, ResolvedRole> roles) {
        ResolvedRole get(ResourceLocation id) {
            ResolvedRole existing = roles.get(id);
            if (existing != null) {
                return existing;
            }
            RoleKey k = key(id);
            EffectiveRole effective = snapshot.find(k).orElse(null);
            ResolvedRole computed = new ResolvedRole(
                    effective != null && effective.source() == EffectiveRole.Source.MODIFIED,
                    snapshot.isReplaced(id),
                    effective,
                    effective != null ? effective.role() : null);
            roles.putIfAbsent(id, computed);
            return computed;
        }
    }
}
