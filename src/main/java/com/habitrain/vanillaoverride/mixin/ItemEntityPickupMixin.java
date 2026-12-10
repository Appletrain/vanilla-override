package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.VanillaItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class ItemEntityPickupMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$blockRestrictedPickups(Player player, CallbackInfo ci) {
        ItemEntity itemEntity = (ItemEntity) (Object) this;
        if (com.habitrain.vanillaoverride.item.FrenzyRevolver.isFrenzyRevolver(itemEntity.getItem())) {
            if (!itemEntity.level().isClientSide) itemEntity.discard();
            ci.cancel();
            return;
        }
        if (VanillaRoleService.isPickupBlocked(player)
                || (itemEntity.getItem().is(VanillaItems.FAKE_REVOLVER)
                && !VanillaRoleService.canPickupFakeRevolver(player))) {
            ci.cancel();
        }
    }
}
