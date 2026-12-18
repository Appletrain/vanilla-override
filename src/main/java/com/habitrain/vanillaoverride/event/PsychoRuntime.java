package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.network.RemoveStatusBarPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Owns teardown of provider-managed psycho, including role loss and dimension transfer. */
public final class PsychoRuntime {
    private record State(ServerLevel level, ResourceLocation role) {}
    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private PsychoRuntime() {}

    public static void started(Player player) {
        if (!(player instanceof ServerPlayer owner)) return;
        ResourceLocation role = role(owner);
        if (role != null) ACTIVE.put(owner.getUUID(), new State(owner.serverLevel(), role));
    }

    public static boolean manages(Player player) { return ACTIVE.containsKey(player.getUUID()); }

    private static ResourceLocation role(ServerPlayer player) {
        if (VanillaRoleAccess.hasAssignedModifiedRole(player, VanillaModifyDefinitions.EXECUTIONER))
            return VanillaModifyDefinitions.EXECUTIONER;
        if (VanillaRoleAccess.hasAssignedModifiedRole(player, VanillaModifyDefinitions.STALKER))
            return VanillaModifyDefinitions.STALKER;
        return null;
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            State state = ACTIVE.get(player.getUUID());
            var psycho = SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
            if (state == null) {
                if (psycho != null && psycho.getPsychoTicks() > 0) started(player);
                continue;
            }
            var game = SREGameWorldComponent.KEY.maybeGet(state.level).orElse(null);
            if (game == null || !game.isRunning() || state.level != player.serverLevel()
                    || !state.role.equals(role(player)) || !PlayerParticipation.isActive(player)
                    || psycho == null || psycho.getPsychoTicks() <= 0) detach(player);
        }
    }

    public static boolean obsolete(Player player) {
        if (!(player instanceof ServerPlayer owner)) return false;
        State state = ACTIVE.get(owner.getUUID());
        return state != null && (state.level != owner.serverLevel() || !state.role.equals(role(owner)));
    }

    /** Called after native expiration, while inventory ownership is still known. */
    public static void stopped(Player player) {
        if (!(player instanceof ServerPlayer owner)) return;
        if (manages(owner) || role(owner) != null) detach(owner);
    }

    public static void detach(ServerPlayer player) {
        State state = ACTIVE.remove(player.getUUID());
        if (state == null && !FrenzyRevolver.isApplied(player)) return;
        var psycho = SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
        if (psycho != null) {
            // Do not call stopPsycho here: after a role change it deletes the NEW role's item
            // and invokes the NEW role's onPsychoOver callback for an OLD activation.
            psycho.setPsychoTicks(-1);
            psycho.setArmour(0);
            psycho.type = -1;
            psycho.sync();
            ServerPlayNetworking.send(player, new RemoveStatusBarPayload("Psycho"));
        }
        if (FrenzyRevolver.isApplied(player)) {
            var frenzy = ShootingFrenzyPlayerComponent.KEY.maybeGet(player).orElse(null);
            if (frenzy != null) frenzy.stopFrenzy(); // restoration guard must still see APPLIED
            FrenzyRevolver.strip(player);
        }
        recount(state == null ? player.serverLevel() : state.level);
    }

    private static void recount(ServerLevel level) {
        var game = SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
        if (game == null) return;
        int count = 0;
        for (ServerPlayer player : level.players()) {
            var psycho = SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
            if (psycho != null && psycho.getPsychoTicks() > 0) count++;
        }
        game.setPsychosActive(count);
    }

    public static void clear(ServerLevel level) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            State state = ACTIVE.get(player.getUUID());
            if (state != null && state.level == level) detach(player);
        }
        ACTIVE.entrySet().removeIf(entry -> entry.getValue().level == level);
    }

    public static void stop(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) detach(player);
        ACTIVE.clear();
    }
}
