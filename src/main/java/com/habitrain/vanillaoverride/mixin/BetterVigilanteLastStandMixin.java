package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaOverrideSounds;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import org.agmas.noellesroles.game.roles.special.better_vigilante.BetterVigilantePlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Plays the Red Navy theme when Better Vigilante transitions into Last Stand. */
@Mixin(value = BetterVigilantePlayerComponent.class, remap = false)
public abstract class BetterVigilanteLastStandMixin {
    @Unique
    private boolean vanillaOverride$wasLastStandActive;

    @Inject(method = "activateLastStand", at = @At("HEAD"))
    private void vanillaOverride$captureBeforeLastStand(CallbackInfo ci) {
        vanillaOverride$wasLastStandActive = ((BetterVigilantePlayerComponent) (Object) this).lastStandActivated;
    }

    @Inject(method = "activateLastStand", at = @At("TAIL"))
    private void vanillaOverride$playRedNavyOnLastStand(CallbackInfo ci) {
        BetterVigilantePlayerComponent self = (BetterVigilantePlayerComponent) (Object) this;
        if (vanillaOverride$wasLastStandActive || !self.lastStandActivated) return;
        if (!(self.getPlayer() instanceof ServerPlayer sp)) return;
        if (!VanillaRoleAccess.hasModifiedRole(sp, VanillaModifyDefinitions.BETTER_VIGILANTE)) return;
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                VanillaOverrideSounds.RED_NAVY, SoundSource.MASTER, 1.0F, 1.0F);
    }
}
