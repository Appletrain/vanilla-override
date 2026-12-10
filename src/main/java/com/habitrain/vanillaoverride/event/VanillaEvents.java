package com.habitrain.vanillaoverride.event;

/** Backwards-compatible entrypoint for the replacement runtime. */
public final class VanillaEvents {
    private VanillaEvents() {}
    public static void register() { VanillaRoleService.register(); }
    public static void cleanseLightingArea(net.minecraft.server.level.ServerPlayer player) {
        VanillaRoleService.cleanseLightingArea(player);
    }
}
