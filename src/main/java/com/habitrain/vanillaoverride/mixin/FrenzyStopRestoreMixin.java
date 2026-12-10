package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 疯魔结束时别把主手的枪抹成空气（“切成普通左轮会让普通左轮消失”的那一半）。
 *
 * <p>{@code ShootingFrenzyPlayerComponent#stopFrenzy()} 的字节码是：
 *
 * <pre>
 *   if (player.getMainHandItem().is(TMMItemTags.GUNS))
 *       player.setItemInHand(MAIN_HAND, savedMainhandItem.copy());   // ← 破坏性覆写
 *   savedMainhandItem = ItemStack.EMPTY;
 * </pre>
 *
 * <p>而 {@code savedMainhandItem} 已经被本模组接管并清空（进疯魔前那把枪由
 * {@code FrenzyRevolver} 收进背包保管了）。于是只要疯魔结束时手里是把枪，
 * 这里就会把它<b>覆写成空气</b>——玩家自己买的左轮就是这么没的。
 *
 * <h2>为什么拦 {@code ItemStack.is(TagKey)} 而不是 {@code setItemInHand}</h2>
 *
 * <p>那句 {@code setItemInHand} 在字节码里的所有者是 {@code class_1657}(Player)，
 * 但方法本身<b>声明在 {@code class_1309}(LivingEntity)</b> 上，{@code Player} 并没有覆写它
 * （{@code javap} 已核实：{@code class_1657} 不含 {@code method_6122}/{@code method_6047}）。
 * 注解里的所有者写 {@code Player} 还是 {@code LivingEntity}，remap 之后哪个能和调用点逐字
 * 对上是不确定的，一旦对不上 {@code require = 0} 会让它<b>静默失效</b>。
 *
 * <p>而 {@code ItemStack.is(TagKey)} 就声明在 {@code ItemStack} 自己身上
 * （{@code class_1799.method_31573}），所有者毫无歧义；把它改成返回 {@code false}，
 * 后面那句 {@code ifeq} 直接跳过整个覆写分支，效果与拦 {@code setItemInHand} 等价，
 * 且不碰任何继承解析。
 */
@Mixin(targets = "org.agmas.noellesroles.game.roles.killer.executioner."
        + "ShootingFrenzyPlayerComponent", remap = false)
public abstract class FrenzyStopRestoreMixin {

    /** 目标方法：无参、void，描述符必须写全。 */
    private static final String STOP_FRENZY = "stopFrenzy()V";

    /**
     * {@code stopFrenzy()} 里那次「主手是不是枪」的判定（字节码 23）。
     * 该方法在整个 {@code stopFrenzy()} 里只有这一个调用点，{@code ordinal = 0} 唯一命中。
     */
    private static final String ITEM_STACK_IS_TAG =
            "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z";

    /**
     * 残月自己的私有字段 {@code private final Player player}，只读取不写入。
     *
     * <p>{@code @Redirect} 的 handler 只能拿到被重定向调用的接收者与实参，
     * 要判断“这个玩家是不是被改造的刽子手”只能从这里拿人。
     */
    @Shadow
    @Final
    private Player player;

    /**
     * 对被改造的刽子手，让那次“主手是枪”的判定恒为 {@code false}，整个覆写分支被跳过。
     *
     * <p>不检验手里那把是不是疯魔左轮：对这类玩家，{@code savedMainhandItem} 已由本模组
     * 清空，写回去会把主手抹成空气。字段访问由必需的 Mixin accessor 校验，
     * 不再通过可能静默失败的反射转移物品。
     */
    @Redirect(
            method = STOP_FRENZY,
            at = @At(value = "INVOKE", ordinal = 0, target = ITEM_STACK_IS_TAG),
            require = 0
    )
    private boolean vanillaOverride$keepGunAtFrenzyEnd(ItemStack stack, TagKey<Item> tag) {
        if (com.habitrain.vanillaoverride.item.FrenzyRevolver.isApplied(this.player)) return false;
        return stack.is(tag);
    }
}
