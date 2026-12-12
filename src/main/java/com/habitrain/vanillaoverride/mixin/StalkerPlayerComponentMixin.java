package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.accessor.StalkerComponentAccessor;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.game.roles.killer.stalker.StalkerPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses the upstream psycho timer, shield, music and filter rather than a second boolean timer. */
@Mixin(StalkerPlayerComponent.class)
public abstract class StalkerPlayerComponentMixin implements StalkerComponentAccessor {
    public boolean vanillaOverride$isPsychoModeActive() { return vanillaOverride$getPsychoModeTimer() > 0; }
    public void vanillaOverride$setPsychoModeActive(boolean active) {
        var self = (StalkerPlayerComponent)(Object)this;
        if (!(self.getPlayer() instanceof ServerPlayer sp) || !VanillaRoleService.isStalker(sp)) return;
        var psycho = SREPlayerPsychoComponent.KEY.maybeGet(sp).orElse(null);
        if (psycho == null) return;
        if (active) psycho.startPsycho(); else psycho.stopPsychoAndSync();
        psycho.sync();
        self.sync();
    }
    public int vanillaOverride$getPsychoModeTimer() {
        var self = (StalkerPlayerComponent)(Object)this;
        var psycho = SREPlayerPsychoComponent.KEY.maybeGet(self.getPlayer()).orElse(null);
        return psycho == null ? 0 : Math.max(0, psycho.getPsychoTicks());
    }
    public int vanillaOverride$getDashCooldown() { return vanillaOverride$isPsychoModeActive() ? 35 : 40; }

    @Inject(method = "serverTick", at = @At("HEAD"), remap = false)
    private void vanillaOverride$keepExecutionPhaseTimerAlive(CallbackInfo ci) {
        var self = (StalkerPlayerComponent)(Object)this;
        if (self.getPlayer() instanceof ServerPlayer sp
                && VanillaRoleService.isStalker(sp)
                && self.phase == 3
                && self.dashModeActive
                && self.phase3Timer <= 2) {
            self.phase3Timer = 2400;
        }
    }

    @Inject(method = "checkPhaseAdvance", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$phase2AdvanceByKillsOnly(CallbackInfo ci) {
        var self = (StalkerPlayerComponent)(Object)this;
        if (self.getPlayer() instanceof ServerPlayer sp && VanillaRoleService.isStalker(sp) && self.phase == 2) {
            if (self.phase2Kills >= self.ph2_kill_need) {
                VanillaRoleService.advanceStalkerToExecution(sp, self);
            }
            ci.cancel();
        }
    }

    @Inject(method = "regressToPhase2", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$keepExecutionPhase(CallbackInfo ci) {
        var self = (StalkerPlayerComponent)(Object)this;
        if (self.getPlayer() instanceof ServerPlayer sp && VanillaRoleService.isStalker(sp)) ci.cancel();
    }

    @Inject(method = "releaseCharge", at = @At("TAIL"))
    private void vanillaOverride$dashCooldown(CallbackInfo ci) {
        var self = (StalkerPlayerComponent)(Object)this;
        if (self.isDashing && self.getPlayer() instanceof ServerPlayer sp && VanillaRoleService.isStalker(sp)) {
            self.dashCooldown = vanillaOverride$getDashCooldown();
            self.dashDirection = sp.getLookAngle().normalize();
            self.sync();
        }
    }
}
