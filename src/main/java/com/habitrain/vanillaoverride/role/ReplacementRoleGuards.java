package com.habitrain.vanillaoverride.role;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Compatibility facade for Core v2 replacement guards. */
public final class ReplacementRoleGuards {
    private ReplacementRoleGuards() {}

    public static boolean hasRole(ServerPlayer player, ResourceLocation targetId,
                                  ResourceLocation replacementId) {
        return VanillaRoleAccess.hasRole(player, targetId, replacementId);
    }

    public static boolean hasLiveRole(ServerPlayer player, ResourceLocation targetId,
                                      ResourceLocation replacementId) {
        return VanillaRoleAccess.hasLiveRole(player, targetId, replacementId);
    }

    public static boolean isCreeper(ServerPlayer player) {
        return hasLiveRole(player, ReplacementDefinitions.CREEPER_TARGET,
                ReplacementDefinitions.CREEPER_ID);
    }

    public static boolean isDelayer(ServerPlayer player) {
        return hasLiveRole(player, ReplacementDefinitions.DELAYER_TARGET,
                ReplacementDefinitions.DELAYER_ID);
    }
}
