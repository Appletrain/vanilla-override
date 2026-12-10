package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.agmas.noellesroles.utils.MCItemsUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让“疯魔结束”不再删掉玩家自己买的那把左轮。
 *
 * <p>{@code stopPsycho()} 收尾时会执行
 * {@code MCItemsUtils.clearItem(player, role.getPsychoItem())}，而刽子手的
 * {@code getPsychoItem()} 返回的正是 {@code TMMItems.REVOLVER}。那个方法按背包索引
 * 从 0 往上删<b>第一把</b>匹配的物品——疯魔期间玩家自己的枪被收在背包里、索引更低，
 * 于是被删掉的是<b>玩家的枪</b>，而不是主手的疯魔左轮。这就是“买了的左轮会消失”。
 *
 * <p>对“被改造的刽子手 + 左轮”这个组合，把整个调用接管掉，改成按本模组的标记精确回收，
 * 并且<b>绝不回落到原逻辑</b>。其余职业（无职业时清的是球棒）走原样，不受影响。
 *
 * <p>{@code stopPsycho()I} 是所有结束路径的唯一汇聚点——自然到期、{@code clear()}、
 * 游戏结束、手动 {@code /tmm:game psycho stop} 全部经过它（
 * {@code stopPsychoAndSync} 与 {@code stopPsychoAndRefreshPsychoCount} 内部都是转发），
 * 所以一处重定向就够。
 */
@Mixin(targets = "io.wifi.starrailexpress.cca.SREPlayerPsychoComponent", remap = false)
public abstract class PsychoStopClearMixin {

    private static final String CLEAR_ITEM =
            "Lorg/agmas/noellesroles/utils/MCItemsUtils;clearItem"
                    + "(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/item/Item;)I";

    /**
     * {@code clearItem} 是静态方法，所以 handler 也必须是静态的。
     * {@code ordinal = 0} 是为将来留的保险——目前 {@code stopPsycho()} 里只有这一个调用点。
     */
    @Redirect(
            method = "stopPsycho()I",
            at = @At(value = "INVOKE", ordinal = 0, target = CLEAR_ITEM),
            require = 0
    )
    private static int vanillaOverride$keepOwnRevolver(Player player, Item item) {
        if (com.habitrain.vanillaoverride.event.PsychoRuntime.manages(player))
            return FrenzyRevolver.removeLingering(player);
        if (com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasAssignedModifiedRole(player,
                com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions.STALKER)) return 0;
        if (!FrenzyRevolver.shouldHijackPsychoItemRemoval(player, item)) {
            return MCItemsUtils.clearItem(player, item);
        }
        // 只回收带标记的疯魔左轮，玩家自己的枪原样留在背包里
        return FrenzyRevolver.removeLingering(player);
    }
}
