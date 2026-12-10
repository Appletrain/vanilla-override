package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 刽子手的枪永远不会因为开枪而“碎掉”。
 *
 * <p>这是一道<b>纵深防御</b>，不是主修复：{@code receive} 里
 * {@code shouldBreakKillerGunOnGunKill} 的调用点在 {@code allowDrop} 返回 {@code FALSE}
 * 之后会被整段跳过，所以疯魔期间本来就走不到这里。它防的是另一种情况——
 * 本模组那个掉枪 {@code @Redirect} 带着 {@code require = 0}，残月改结构后会<b>静默失效</b>，
 * 那时这条路就会复活。
 *
 * <p>断枪判定还受 {@code config/starrailexpress.json} 里的
 * {@code enableBrokenGunDropWhenKillerShootsPlayer}（默认 false）控制，服务端管理员
 * 可以打开它，所以不能假设它永远返回 false。
 */
@Mixin(targets = "io.wifi.starrailexpress.util.BrokenGunDropUtils", remap = false)
public abstract class BrokenGunDropMixin {

    private static final String SHOULD_BREAK =
            "shouldBreakKillerGunOnGunKill("
                    + "Lio/wifi/starrailexpress/cca/SREGameWorldComponent;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/item/ItemStack;)Z";

    /** 目标方法是静态的，handler 也必须是静态的。 */
    @Inject(method = SHOULD_BREAK, at = @At("HEAD"), cancellable = true, require = 0)
    private static void vanillaOverride$neverBreakExecutionerGun(
            SREGameWorldComponent game, Player shooter, Player victim, ItemStack gun,
            CallbackInfoReturnable<Boolean> cir) {
        if (com.habitrain.vanillaoverride.item.FrenzyRevolver.isFrenzyActive(shooter)) {
            cir.setReturnValue(false);
        }
    }
}
