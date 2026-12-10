package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import io.wifi.starrailexpress.api.GameMode;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Exampler problem-set failure fee ({@code MODIFY}: 纯杀手 50 / 其余阵营 200).
 *
 * <p>Anchors on the {@code GameMode#killPlayer} invocation inside
 * {@code GameUtils.killPlayer(..., ResourceLocation, boolean)} — the single
 * funnel every {@code fail_exam} death flows through. The previous revision
 * redirected the synthetic handler lambda in {@code ModPacketsReciever}
 * ({@code lambda$registerPackets$N}); that suffix is renumbered by every SRE
 * recompile ( {@code $6} in this source vs {@code $8} on 7/25 and {@code $11}
 * on 8/30 in the shipped jars) and Mixin 0.8.x matches method selectors
 * literally — no wildcard support — so a synthetic-lambda target can never
 * survive an SRE update. {@code GameUtils#killPlayer} / {@code GameMode#killPlayer}
 * are real, stable names.
 *
 * <p>Intercepting before the game mode runs means the saved player never enters
 * the death flow (no pre-veto kill records/announcements). Every other kill
 * reason is passed through untouched; {@code require = 0} makes the mixin
 * degrade gracefully if a future SRE ever reshapes this call — the fee is then
 * still enforced by the AllowPlayerDeathWithKiller hook in VanillaRoleService.
 */
@Mixin(targets = "io.wifi.starrailexpress.game.GameUtils", remap = false)
public abstract class ExamplerFeeMixin {

    /**
     * {@code GameUtils} 里有三个同名重载 {@code killPlayer}，必须给出完整描述符，
     * 否则选择器会命中多个方法、注入点匹配不到而出错。带描述符的写法在 remapJar
     * 之后会被自动重映射成 intermediary，和 {@code @At} 里的目标保持一致。
     */
    @Redirect(
            method = "killPlayer(Lnet/minecraft/world/entity/player/Player;Z"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/resources/ResourceLocation;Z)V",
            at = @At(value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/api/GameMode;killPlayer"
                            + "(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;Z)V"),
            require = 0
    )
    private static void vanillaOverride$redirectExamplerDeath(
            GameMode gameMode,
            Player dyingPlayer,
            boolean spawnBody,
            Player killer,
            ResourceLocation reason,
            boolean forceDeath
    ) {
        ResourceLocation examplerTarget = VanillaOverrideIds.noellesRole("exampler");
        if (forceDeath
                || reason == null
                || !"fail_exam".equals(reason.getPath())
                || !VanillaRoleAccess.hasActiveModifiedRole(dyingPlayer.level(), killer, examplerTarget)) {
            gameMode.killPlayer(dyingPlayer, spawnBody, killer, reason, forceDeath);
            return;
        }

        var shop = SREPlayerShopComponent.KEY.maybeGet(dyingPlayer).orElse(null);
        int fee = VanillaRoleService.examplerFailFee(dyingPlayer);
        if (shop != null && shop.balance >= fee) {
            shop.addToBalance(-fee);
            if (dyingPlayer instanceof ServerPlayer sp) {
                sp.displayClientMessage(
                        Component.translatable("message.exampler.xiaozai", fee)
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                        true);
            }
        } else {
            gameMode.killPlayer(dyingPlayer, spawnBody, killer, reason, forceDeath);
        }
    }
}
