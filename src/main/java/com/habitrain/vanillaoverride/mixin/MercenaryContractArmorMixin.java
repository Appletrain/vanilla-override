package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.wifi.starrailexpress.api.GameMode;
import io.wifi.starrailexpress.cca.SREArmorPlayerComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREWeakArmorPlayerComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A contract bypasses armor checks only, never forceDeath or unrelated cancellation events. */
@Mixin(GameMode.class)
abstract class MercenaryContractArmorMixin {
    @WrapOperation(method = "killPlayer", at = @At(value = "INVOKE",
            target = "Lio/wifi/starrailexpress/cca/SREArmorPlayerComponent;getArmor()I"))
    private int vanillaOverride$contractArmor(SREArmorPlayerComponent armor, Operation<Integer> original,
            @Local(argsOnly = true, ordinal = 0) Player victim, @Local(argsOnly = true, ordinal = 1) Player killer) {
        return VanillaRoleService.isContractAttack(killer, victim) ? 0 : original.call(armor);
    }
    @WrapOperation(method = "killPlayer", at = @At(value = "INVOKE",
            target = "Lio/wifi/starrailexpress/cca/SREWeakArmorPlayerComponent;getWeakArmor()I"))
    private int vanillaOverride$contractWeakArmor(SREWeakArmorPlayerComponent armor, Operation<Integer> original,
            @Local(argsOnly = true, ordinal = 0) Player victim, @Local(argsOnly = true, ordinal = 1) Player killer) {
        return VanillaRoleService.isContractAttack(killer, victim) ? 0 : original.call(armor);
    }
    @WrapOperation(method = "killPlayer", at = @At(value = "INVOKE",
            target = "Lio/wifi/starrailexpress/cca/SREPlayerPsychoComponent;getArmour()I"))
    private int vanillaOverride$contractPsychoArmor(SREPlayerPsychoComponent armor, Operation<Integer> original,
            @Local(argsOnly = true, ordinal = 0) Player victim, @Local(argsOnly = true, ordinal = 1) Player killer) {
        return VanillaRoleService.isContractAttack(killer, victim) ? 0 : original.call(armor);
    }
}
