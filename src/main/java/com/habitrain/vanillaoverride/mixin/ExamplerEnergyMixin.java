package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Normalize the Exampler's negative energy origin only at initialization, never every tick. */
@Mixin(SREAbilityPlayerComponent.class)
public abstract class ExamplerEnergyMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void vanillaOverride$startExamplerEnergyAtZero(CallbackInfo ci) {
        var self = (SREAbilityPlayerComponent) (Object) this;
        if (self.status < 0 && VanillaRoleAccess.hasAssignedModifiedRole(self.getPlayer(),
                VanillaModifyDefinitions.EXAMPLER)) {
            self.status = 0;
            self.sync();
        }
    }
}
