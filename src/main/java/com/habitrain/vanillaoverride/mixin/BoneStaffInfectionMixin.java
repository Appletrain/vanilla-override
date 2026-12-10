package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.config.NoellesRolesConfig;
import org.agmas.noellesroles.content.item.BoneStaffHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keep the native attack/recharge/durability path and its displayed infection amount in agreement. */
@Mixin(BoneStaffHandler.class)
abstract class BoneStaffInfectionMixin {
    @Redirect(method = "onEntityDamaged", at = @At(value = "FIELD",
            target = "Lorg/agmas/noellesroles/config/NoellesRolesConfig;undeadLordBoneStaffInfection:D"))
    private static double vanillaOverride$fixedInfection(NoellesRolesConfig config,
                                                       @Local(ordinal = 0) ServerPlayer serverAttacker) {
        return VanillaRoleAccess.hasModifiedRole(serverAttacker, VanillaModifyDefinitions.UNDEAD_LORD)
                ? 35.0F : config.undeadLordBoneStaffInfection;
    }
}
