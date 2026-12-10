package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.blood_feudist.BloodFeudistPlayerComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Avoid native pre-death rewards and permanent effects alongside the success-only provider state. */
@Mixin(BloodFeudistPlayerComponent.class)
abstract class BloodFeudistComponentMixin {
    @Shadow @Final private Player player;

    private boolean vanillaOverride$managed() {
        return VanillaRoleAccess.hasAssignedModifiedRole(player, VanillaModifyDefinitions.BLOOD_FEUDIST);
    }

    @Inject(method = {"onAccidentalKill", "tick"}, at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$providerOwnsRewards(CallbackInfo ci) {
        if (vanillaOverride$managed()) ci.cancel();
    }

    private com.habitrain.vanillaoverride.component.BloodFeudistComponent vanillaOverride$state() {
        return vanillaOverride$managed() ? VanillaComponents.BLOOD_FEUDIST.maybeGet(player).orElse(null) : null;
    }

    @Inject(method = "hasSpeed1", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$speedStage(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.getProgress() >= 1);
    }
    @Inject(method = "hasHaste2", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$hasteStage(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.getProgress() >= 2);
    }
    @Inject(method = "hasSpeed2", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$secondSpeedStage(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.getProgress() >= 4);
    }
    @Inject(method = "hasImmunity", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$immunityStage(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.getProgress() >= 5);
    }
    @Inject(method = "isSpeedEnabled", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$speedEnabled(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.isBenefitsEnabled() && state.getProgress() >= 1);
    }
    @Inject(method = "isHasteEnabled", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$hasteEnabled(CallbackInfoReturnable<Boolean> cir) {
        var state = vanillaOverride$state();
        if (state != null) cir.setReturnValue(state.isBenefitsEnabled() && state.getProgress() >= 2);
    }

    @Inject(method = "getAccidentalKillCount", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$hudProgress(CallbackInfoReturnable<Integer> cir) {
        if (vanillaOverride$managed()) VanillaComponents.BLOOD_FEUDIST.maybeGet(player)
                .ifPresent(state -> cir.setReturnValue(state.getProgress()));
    }
}
