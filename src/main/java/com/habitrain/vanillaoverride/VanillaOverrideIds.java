package com.habitrain.vanillaoverride;

import net.minecraft.resources.ResourceLocation;

public final class VanillaOverrideIds {
    public static final String MOD_ID = "vanilla_override";
    public static final String NOELLES_ROLES_MOD_ID = "noellesroles";
    public static final String BOUNS_ROLES_MOD_ID = "bouns";
    public static final String HABI_ROLE_PORT_MOD_ID = "habi_role_port";

    private VanillaOverrideIds() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation noellesRole(String path) {
        return ResourceLocation.fromNamespaceAndPath(NOELLES_ROLES_MOD_ID, path);
    }

    public static ResourceLocation bounsRole(String path) {
        return ResourceLocation.fromNamespaceAndPath(BOUNS_ROLES_MOD_ID, path);
    }

    public static ResourceLocation portRole(String path) {
        return ResourceLocation.fromNamespaceAndPath(HABI_ROLE_PORT_MOD_ID, path);
    }
}
