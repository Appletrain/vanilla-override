package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.game.roles.neutral.mercenary.MercenaryPlayerComponent;

import java.util.Objects;
import java.util.UUID;

/** Mirrors provider authority for the native HUD; never runs native shield or reward callbacks. */
final class MercenaryNativeState {
    private MercenaryNativeState() {}
    private record View(UUID target, String targetName, UUID employer, String employerName,
                        boolean active, int cooldown, int shields) {}
    private static View view(MercenaryPlayerComponent state) {
        return new View(state.contractTargetUuid, state.contractTargetName, state.employerUuid,
                state.employerName, state.contractActive, state.contractCooldown, state.bonusShields);
    }
    static void sync(ServerPlayer player) {
        var nativeState = MercenaryPlayerComponent.KEY.maybeGet(player).orElse(null);
        var state = VanillaComponents.MERCENARY.maybeGet(player).orElse(null);
        if (nativeState == null || state == null) return;
        View before = view(nativeState);
        nativeState.contractActive = state.isEmployed();
        nativeState.contractTargetUuid = state.getContractedTarget();
        nativeState.employerUuid = state.getEmployer();
        nativeState.contractTargetName = name(player, state.getContractedTarget());
        nativeState.employerName = name(player, state.getEmployer());
        nativeState.contractCooldown = state.getContractCooldownTicks();
        nativeState.bonusShields = state.getShieldLayers();
        if (!Objects.equals(before, view(nativeState))) nativeState.sync();
    }
    private static String name(ServerPlayer player, UUID id) {
        var target = id == null ? null : player.getServer().getPlayerList().getPlayer(id);
        return target == null ? "" : target.getScoreboardName();
    }
}
