package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.ShopEffectTimings;
import com.habitrain.vanillaoverride.event.SuccessfulShopEffectScope;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Applies this provider's numbers at the actual SRE skill execution points. */
@Mixin(SREPlayerShopComponent.class)
public abstract class ShopEffectTimingMixin {

    @WrapMethod(method = "tryBuy")
    private void vanillaOverride$finishSuccessfulPurchase(int index, Operation<Void> upstream) {
        Player player = ((SREPlayerShopComponent) (Object) this).getPlayer();
        // Upstream role callbacks can write another cooldown after activating a
        // skill. Finalize ours after the callback, only when activation succeeded.
        try (var scope = SuccessfulShopEffectScope.begin(player)) {
            upstream.call(index);
        }
    }

    @WrapMethod(method = "useBlackout(Lnet/minecraft/world/entity/player/Player;I)Z")
    private static boolean vanillaOverride$ninjaBlackout(
            Player player, int duration, Operation<Boolean> upstream) {
        return ShopEffectTimings.useBlackout(player, duration, upstream);
    }

    @WrapMethod(method = "usePsychoMode(Lnet/minecraft/world/entity/player/Player;DI)Z")
    private static boolean vanillaOverride$bloodFeudistPsycho(
            Player player, double multiplier, int armour, Operation<Boolean> upstream) {
        return ShopEffectTimings.usePsychoMode(player, multiplier, armour, upstream);
    }
}
