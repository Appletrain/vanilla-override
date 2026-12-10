package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.PsychoRuntime;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SREPlayerPsychoComponent.class)
abstract class PsychoLifecycleMixin {
    @Shadow @Final private Player player;

    @Inject(method = "startPsycho_time", at = @At("HEAD"))
    private void vanillaOverride$finishOldRoleBeforeStart(int time, int armour, CallbackInfoReturnable<Boolean> cir) {
        if (PsychoRuntime.obsolete(player)) PsychoRuntime.stopped(player);
    }

    @Inject(method = "startPsycho_time", at = @At("RETURN"))
    private void vanillaOverride$trackStart(int time, int armour, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) PsychoRuntime.started(player);
    }

    @Inject(method = "stopPsycho", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$avoidNewRoleCallback(CallbackInfoReturnable<Integer> cir) {
        if (PsychoRuntime.obsolete(player)) {
            PsychoRuntime.stopped(player);
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "stopPsycho", at = @At("RETURN"))
    private void vanillaOverride$finish(CallbackInfoReturnable<Integer> cir) {
        PsychoRuntime.stopped(player);
    }
}
