package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.neutral.mercenary.MercenaryPlayerComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native confirmation still runs; only its contract authority is adapted to our UUID-based task. */
@Mixin(MercenaryPlayerComponent.class)
abstract class MercenaryComponentMixin {
    @Shadow @Final private Player player;

    private boolean vanillaOverride$managed() {
        return VanillaRoleAccess.hasAssignedModifiedRole(player, VanillaModifyDefinitions.MERCENARY);
    }

    @Inject(method = "isContractTarget", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$contractTarget(Player target, CallbackInfoReturnable<Boolean> cir) {
        if (!vanillaOverride$managed()) return;
        var state = VanillaComponents.MERCENARY.maybeGet(player).orElse(null);
        cir.setReturnValue(target != null && state != null && state.isEmployed()
                && target.getUUID().equals(state.getContractedTarget()));
    }

    @Inject(method = "isForcedTarget", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$retaliationTarget(Player target, CallbackInfoReturnable<Boolean> cir) {
        if (!vanillaOverride$managed()) return;
        var state = VanillaComponents.MERCENARY.maybeGet(player).orElse(null);
        cir.setReturnValue(target != null && state != null && state.getCanRetaliate().contains(target.getUUID()));
    }

    @Inject(method = "setForcedTarget", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$rememberAttacker(Player target, CallbackInfo ci) {
        if (!vanillaOverride$managed()) return;
        if (target != null && target != player)
            VanillaComponents.MERCENARY.maybeGet(player).ifPresent(state -> state.addRetaliate(target.getUUID()));
        ci.cancel();
    }

    // Do not grant/remove unrelated SRE armor or settle the same kill twice.
    @Inject(method = {"enterIdleState", "serverTick", "onContractTargetKilled", "onContractTargetLost"},
            at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$providerOwnsLifecycle(CallbackInfo ci) {
        if (vanillaOverride$managed()) ci.cancel();
    }
}
