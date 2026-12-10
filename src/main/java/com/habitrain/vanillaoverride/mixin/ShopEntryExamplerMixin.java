package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.SREItemUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 小镇做题家“狂暴体验券”门槛的第二道闸门。
 *
 * <p>{@code ShopEntry#canBuy} 由 SRE 的 {@code ShopEntry} 实现，
 * 而做题家的疯魔条目（{@code RoleShopHandler$62}）只覆写了 {@code onBuy}，
 * 因此这个注入对做题家条目依然生效，且在 {@code tryBuy} 里先于 {@code onBuy} 求值：
 * 没券时直接判为不可购买，并给出“你需要狂暴体验券才能购买”的失败提示。
 *
 * <p>真正“买一次消耗一张券”的逻辑在
 * {@code VanillaModifyDefinitions#registerExampler} 的商店变换里完成，
 * 这里只负责提前拦截与提示。其它阵营（仇杀客/亡灵之主/刽子手/默认杀手）
 * 购买疯魔不受影响。
 */
@Mixin(value = ShopEntry.class, remap = false)
public abstract class ShopEntryExamplerMixin {

    @Inject(method = "canBuy", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$requireExamplerPsychoTicket(Player player, CallbackInfoReturnable<Boolean> cir) {
        ShopEntry self = (ShopEntry) (Object) this;
        if (!self.stack().is(TMMItems.PSYCHO_MODE)) return;
        if (!VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.EXAMPLER)) return;
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        if (game == null || !game.isRole(player, ModRoles.EXAMPLER)) return;
        if (SREItemUtils.countItem(player, TMMItems.PSYCHO_MODE) > 0) return;
        self.setFailedMessage(Component.translatable("itemstack.exampler.shop.psychoitem.item_lore.1"));
        cir.setReturnValue(false);
    }
}
