package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.VanillaItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remove temporary weapons from external slots before they are synchronized or saved. */
@Mixin(AbstractContainerMenu.class)
abstract class TemporaryWeaponContainerMixin {
    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void vanillaOverride$purgeExternalWeapons(CallbackInfo ci) {
        // Client menus have no remote synchronizer. Never mutate predicted client slots.
        if (((AbstractContainerMenuAccessor) this).vanillaOverride$getSynchronizer() == null) return;
        var menu = (AbstractContainerMenu) (Object) this;
        for (var slot : menu.slots) {
            if (slot.container instanceof Inventory) continue;
            var stack = slot.getItem();
            if (FrenzyRevolver.isFrenzyRevolver(stack) || stack.is(VanillaItems.EXECUTIONER_PISTOL))
                slot.set(net.minecraft.world.item.ItemStack.EMPTY);
        }
        if (FrenzyRevolver.isFrenzyRevolver(menu.getCarried())
                || menu.getCarried().is(VanillaItems.EXECUTIONER_PISTOL))
            menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
    }
}
