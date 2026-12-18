package com.habitrain.vanillaoverride;

import com.habitrain.core.api.role.v2.RoleExtensionEntrypoint;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.ReplacementDefinitions;

/** Common Core v2 provider. Registration is transactional and happens exactly once per bootstrap. */
public final class VanillaRoleExtensions implements RoleExtensionEntrypoint {
    @Override
    public void register(RoleExtensionRegistrar registrar) {
        if (!io.wifi.starrailexpress.game.ProductionBalance.enabled()) return;
        VanillaOverrideMod.initializeContent();
        ReplacementDefinitions.register(registrar);
        VanillaModifyDefinitions.register(registrar);
    }

    @Override
    public boolean requiresClient() {
        return true;
    }
}
