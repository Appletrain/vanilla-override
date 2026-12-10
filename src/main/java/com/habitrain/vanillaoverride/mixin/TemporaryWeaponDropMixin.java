package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.VanillaItems;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Task weapons may never escape as persistent drops, including chunk reload and death drops. */
@Mixin(ItemEntity.class)
abstract class TemporaryWeaponDropMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$discardTaskWeapons(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!self.level().isClientSide && (FrenzyRevolver.isFrenzyRevolver(self.getItem())
                || self.getItem().is(VanillaItems.EXECUTIONER_PISTOL))) {
            self.discard();
            ci.cancel();
        }
    }
}
