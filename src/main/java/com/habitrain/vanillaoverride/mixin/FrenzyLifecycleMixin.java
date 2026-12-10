package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.PsychoRuntime;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShootingFrenzyPlayerComponent.class)
abstract class FrenzyLifecycleMixin {
    @Shadow @Final private Player player;

    @Inject(method = "startFrenzy", at = @At("HEAD"))
    private void vanillaOverride$finishOldRoleBeforeStart(CallbackInfoReturnable<Boolean> cir) {
        if (PsychoRuntime.obsolete(player)) PsychoRuntime.stopped(player);
    }

    @Inject(method = "startFrenzy", at = @At("RETURN"))
    private void vanillaOverride$trackStart(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            PsychoRuntime.started(player);
            if (player instanceof net.minecraft.server.level.ServerPlayer owner
                    && com.habitrain.vanillaoverride.item.FrenzyRevolver.isFrenzyActive(owner))
                com.habitrain.vanillaoverride.item.FrenzyRevolver.equipNow(owner);
        }
    }
}
