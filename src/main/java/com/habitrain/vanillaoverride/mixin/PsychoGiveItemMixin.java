package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 进疯魔时不再白送一把普通左轮。
 *
 * <p>{@code SRERole.onPsychoGiveItem} 的默认实现会往背包空槽里塞一把
 * {@code getPsychoItem()}——对刽子手就是 {@code TMMItems.REVOLVER}。
 * 疯魔左轮由本模组自己装备，再来一把白送的普通左轮会让玩家平白多出一把枪。
 *
 * <p>注入打在基类上，所以只在本类实现被调用时生效：刽子手（{@code ModRoles$6}）
 * 只覆盖了 {@code getPsychoItem()}、没覆盖这个方法，会命中；Monokuma 与
 * {@code ModRoles$12} 各自覆盖了它，走的是自己的实现，不受影响。
 *
 * <p><b>必须返回 {@code true}</b>：{@code startPsycho_time} 里是
 * {@code if (!giveResult) return false;}，返回 false 会让疯魔整个启动失败。
 * 这里等于“谎报发放成功、实际发 0 件”。副作用是背包满时刽子手也能进入疯魔了，
 * 而原来会被这个返回值挡住——算改善。
 */
@Mixin(targets = "io.wifi.starrailexpress.api.SRERole", remap = false)
public class PsychoGiveItemMixin {

    private static final String ON_PSYCHO_GIVE_ITEM =
            "onPsychoGiveItem(Lnet/minecraft/world/entity/player/Player;"
                    + "Lio/wifi/starrailexpress/cca/SREPlayerPsychoComponent;)Z";

    @Inject(method = ON_PSYCHO_GIVE_ITEM, at = @At("HEAD"), cancellable = true, require = 0)
    private void vanillaOverride$noFreeRevolver(
            Player player, SREPlayerPsychoComponent psycho,
            CallbackInfoReturnable<Boolean> cir) {
        if (VanillaRoleService.isModifiedExecutioner(player)
                || (player instanceof net.minecraft.server.level.ServerPlayer sp && VanillaRoleService.isStalker(sp))) {
            cir.setReturnValue(true);
        }
    }
}
