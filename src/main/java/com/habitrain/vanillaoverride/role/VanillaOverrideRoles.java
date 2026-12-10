package com.habitrain.vanillaoverride.role;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;

/** Compatibility-named facade for the two Core v2 replacement declarations. */
public final class VanillaOverrideRoles {
    private VanillaOverrideRoles() {}

    public static void register(RoleExtensionRegistrar registrar) {
        ReplacementDefinitions.register(registrar);
    }
}
