package com.habitrain.vanillaoverride.event;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.content.entity.UndeadEntity;
import org.agmas.noellesroles.game.roles.killer.undead_lord.UndeadLordPlayerComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Adapter to native undead ownership, AI, infection and lifetime; never creates ordinary zombies. */
public final class UndeadRuntime {
    private static final Set<UUID> MANAGED_OWNERS = new HashSet<>();
    private static final EntityRoundScope<ServerLevel> ROUNDS = new EntityRoundScope<>("vanilla_override.undead_round.");
    private static final Map<ServerLevel, Set<UUID>> LOADED = new HashMap<>();
    private UndeadRuntime() {}

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof UndeadEntity undead)) return;
            boolean managed = ROUNDS.marked(entity.getTags());
            ServerPlayer owner = undead.getOwnerUuid() == null ? null
                    : level.getServer().getPlayerList().getPlayer(undead.getOwnerUuid());
            boolean active = activeOwner(owner) && owner.serverLevel() == level;
            if (managed && (!active || !ROUNDS.current(level, entity.getTags()))) {
                entity.discard();
                return;
            }
            if (active) {
                MANAGED_OWNERS.add(owner.getUUID());
                entity.addTag(ROUNDS.token(level));
            }
            LOADED.computeIfAbsent(level, ignored -> new HashSet<>()).add(entity.getUUID());
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            Set<UUID> ids = LOADED.get(level);
            if (ids != null) ids.remove(entity.getUUID());
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LOADED.clear();
            MANAGED_OWNERS.clear();
            ROUNDS.clear();
        });
    }

    public static void tick(net.minecraft.server.MinecraftServer server) {
        for (var owner : server.getPlayerList().getPlayers()) {
            boolean active = activeOwner(owner);
            if (active) MANAGED_OWNERS.add(owner.getUUID());
            else if (MANAGED_OWNERS.contains(owner.getUUID())) detach(owner);
        }
    }

    private static boolean activeOwner(ServerPlayer owner) {
        return owner != null && com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasModifiedRole(owner,
                com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions.UNDEAD_LORD)
                && PlayerParticipation.isActive(owner);
    }

    public static boolean spawn(ServerPlayer owner, Vec3 position) {
        if (!activeOwner(owner)) return false;
        MANAGED_OWNERS.add(owner.getUUID());
        var component = UndeadLordPlayerComponent.KEY.maybeGet(owner).orElse(null);
        return component != null && component.canRaiseFromCorpse()
                && component.spawnUndeadAt(owner.serverLevel(), position, owner.getUUID(), UndeadEntity.DEFAULT_LIFETIME);
    }
    public static boolean infect(ServerPlayer owner, ServerPlayer target, float amount) {
        var component = UndeadLordPlayerComponent.KEY.maybeGet(owner).orElse(null);
        if (component == null || owner.serverLevel() != target.serverLevel()) return false;
        component.addInfection(target, amount);
        return true;
    }
    public static boolean fog(ServerPlayer owner) {
        var component = UndeadLordPlayerComponent.KEY.maybeGet(owner).orElse(null);
        if (component == null) return false;
        component.releasePlagueFog(20 * 20);
        return true;
    }
    public static boolean amplify(ServerPlayer owner) {
        var component = UndeadLordPlayerComponent.KEY.maybeGet(owner).orElse(null);
        if (component == null) return false;
        component.startInfectionAmp(30 * 20);
        return true;
    }
    public static boolean gather(ServerPlayer owner) {
        if (!activeOwner(owner)) return false;
        Set<UUID> ids = LOADED.getOrDefault(owner.serverLevel(), Set.of());
        var valid = new ArrayList<UndeadEntity>();
        for (UUID id : Set.copyOf(ids)) {
            Entity entity = owner.serverLevel().getEntity(id);
            if (entity instanceof UndeadEntity undead && undead.isAlive()
                    && undead.getRemainingLifetime() > 0 && owner.getUUID().equals(undead.getOwnerUuid())) valid.add(undead);
        }
        var shop = SREPlayerShopComponent.KEY.maybeGet(owner).orElse(null);
        if (shop == null) return false;
        var selected = GatherTransaction.purchase(valid, undead -> undead.isAlive()
                        && undead.getRemainingLifetime() > 0 && undead.level() == owner.level()
                        && owner.getUUID().equals(undead.getOwnerUuid()), shop.balance, delta -> shop.award(delta, LedgerCategory.MODIFIER_EFFECT));
        if (selected.isEmpty()) return false;
        for (int i = 0; i < selected.size(); i++) {
            double angle = 2 * Math.PI * i / selected.size();
            selected.get(i).teleportTo(owner.getX() + 1.5 * Math.cos(angle), owner.getY(), owner.getZ() + 1.5 * Math.sin(angle));
        }
        return true;
    }

    public static void detach(ServerPlayer owner) {
        if (!MANAGED_OWNERS.remove(owner.getUUID())) return;
        for (var entry : new ArrayList<>(LOADED.entrySet())) {
            for (UUID id : Set.copyOf(entry.getValue())) {
                Entity entity = entry.getKey().getEntity(id);
                if (entity instanceof UndeadEntity undead && owner.getUUID().equals(undead.getOwnerUuid())) {
                    undead.discard();
                    entry.getValue().remove(id);
                }
            }
        }
        var component = UndeadLordPlayerComponent.KEY.maybeGet(owner).orElse(null);
        if (component != null) component.clear();
    }
    public static void clear(ServerLevel level) {
        for (ServerPlayer owner : level.players()) detach(owner);
        ROUNDS.clear(level);
        Set<UUID> ids = LOADED.remove(level);
        if (ids == null) return;
        for (UUID id : Set.copyOf(ids)) {
            Entity entity = level.getEntity(id);
            if (entity != null && ROUNDS.marked(entity.getTags())) entity.discard();
        }
    }
}
