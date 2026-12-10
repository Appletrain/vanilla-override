package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.VanillaItems;
import io.wifi.starrailexpress.network.original.GunShootPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Alternate native packets cannot turn inert/task guns into an unbound damage request. */
@Mixin(GunShootPayload.Receiver.class)
abstract class TemporaryWeaponUseMixin {
    @Inject(method = "receive(Lio/wifi/starrailexpress/network/original/GunShootPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$guardTemporaryGun(GunShootPayload payload,
                                                  ServerPlayNetworking.Context context, CallbackInfo ci) {
        var player = context.player();
        ItemStack stack = player.getMainHandItem();
        if (stack.is(VanillaItems.EXECUTIONER_PISTOL) || stack.is(VanillaItems.HARMLESS_REVOLVER)
                || stack.is(VanillaItems.FAKE_REVOLVER)) {
            ci.cancel(); // pistol authority is exclusively VanillaPackets
        } else if (FrenzyRevolver.isFrenzyRevolver(stack) && !FrenzyRevolver.isFrenzyActive(player)) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            ci.cancel();
        }
    }
}
