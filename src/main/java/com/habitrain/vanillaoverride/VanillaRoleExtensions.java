package com.habitrain.vanillaoverride;

import com.habitrain.core.api.role.v3.RoleBehaviorBootstrap;
import com.habitrain.core.api.role.v3.RoleBindings;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.ReplacementDefinitions;

/** Common Core v3 provider. Registration is transactional and happens exactly once per bootstrap. */
public final class VanillaRoleExtensions implements RoleBehaviorBootstrap {
    @Override
    public void register(RoleBindings registrar) {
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
