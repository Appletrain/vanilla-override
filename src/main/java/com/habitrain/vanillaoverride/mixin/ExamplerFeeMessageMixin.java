package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.Noellesroles;
import org.agmas.noellesroles.role.ModRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 小镇做题家“做题失败”缴费修正（本模组规则：纯杀手 50 金币，其余阵营含杀手中立 200 金币）。
 *
 * <p>原版在 {@code ModPacketsReciever} 的答题网络包处理里写死了一条分支：
 * {@code if (balance >= 100) { addToBalance(-100); displayClientMessage(xiaozai(100)); } else { 死亡 }}。
 * 那段逻辑位于合成 lambda（{@code lambda$registerPackets$N}），名字每次残月重编译都会
 * 重新编号，无法作为稳定锚点。
 *
 * <p>这里改为按“消息”拦截：只有缴费成功的那一条分支会发出
 * {@code message.exampler.xiaozai} 且参数恒为 100，所以在该消息送达客户端之前
 * 修正余额并把文案换成正确的金额即可；无法负担时退还已扣金额并按失败处理死亡。
 * 本模组自己的层（{@link ExamplerFeeMixin} 与
 * {@code VanillaRoleService} 的死亡判定）发出的消息参数就是正确金额，
 * 命中“金额一致直接放行”的短路，不会递归。
 *
 * <p><b>必须锚在 {@code ServerPlayer} 上</b>：1.21.1 里 {@code ServerPlayer} 覆写了
 * {@code displayClientMessage}（{@code class_3222.method_7353}），残月发出的调用
 * {@code invokevirtual class_3222.method_7353} 分派到的是这个覆写版本；
 * 早先注入到基类 {@code Player} 上的写法永远不会被调用（表现为“钱照扣、还是 100”）。
 */
@Mixin(ServerPlayer.class)
public abstract class ExamplerFeeMessageMixin {

    @Inject(method = "displayClientMessage", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$reconcileExamplerFee(Component message, boolean actionBar, CallbackInfo ci) {
        if (!(message.getContents() instanceof TranslatableContents contents)) return;
        if (!"message.exampler.xiaozai".equals(contents.getKey())) return;
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (!VanillaRoleAccess.hasActiveModifiedRole(self.level(), null, VanillaModifyDefinitions.EXAMPLER)) return;

        Object[] args = contents.getArgs();
        int fee = VanillaRoleService.examplerFailFee(self);
        int charged = args.length > 0 && args[0] instanceof Integer value ? value : fee;
        if (charged == fee) return; // 本模组发出的正确金额，放行

        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.maybeGet(self).orElse(null);
        if (shop == null) return;
        ci.cancel();

        if (charged > fee) {
            // 纯杀手阵营：把原版多扣的部分退回去
            shop.addToBalance(charged - fee);
            vanillaOverride$sendFee(self, fee, actionBar);
            return;
        }

        int extra = fee - charged;
        if (shop.balance >= extra) {
            // 其余阵营：补足差价
            shop.addToBalance(-extra);
            vanillaOverride$sendFee(self, fee, actionBar);
            return;
        }

        // 补不起：退还原版已扣的金额，按“做题失败”处理
        shop.addToBalance(charged);
        GameUtils.killPlayer(self, true, vanillaOverride$examplerOf(self), Noellesroles.id("fail_exam"));
    }

    @Unique
    private static void vanillaOverride$sendFee(ServerPlayer player, int fee, boolean actionBar) {
        player.displayClientMessage(
                Component.translatable("message.exampler.xiaozai", fee)
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                actionBar);
    }

    @Unique
    private static ServerPlayer vanillaOverride$examplerOf(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        if (game == null) return null;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (game.isRole(other, ModRoles.EXAMPLER)) return other;
        }
        return null;
    }
}
