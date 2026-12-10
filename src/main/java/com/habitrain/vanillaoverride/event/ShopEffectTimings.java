package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Provider-owned runtime values; the API shop transform only declares shop changes. */
public final class ShopEffectTimings {
    public static final int NINJA_BLACKOUT_TICKS = 10 * 20;
    public static final int NINJA_BLACKOUT_COOLDOWN_TICKS = 45 * 20;
    public static final int BLOOD_FEUDIST_PSYCHO_COOLDOWN_TICKS = 90 * 20;

    private ShopEffectTimings() {}

    public static boolean useBlackout(Player player, int duration, Operation<Boolean> upstream) {
        boolean modified = isModifiedRole(player, VanillaModifyDefinitions.NINJA);
        boolean success = upstream.call(player, modified ? NINJA_BLACKOUT_TICKS : duration);
        if (modified && success) {
            finishCooldown(player, VanillaModifyDefinitions.NINJA,
                    TMMItems.BLACKOUT, NINJA_BLACKOUT_COOLDOWN_TICKS);
        }
        return success;
    }

    public static boolean usePsychoMode(Player player, double multiplier, int armour,
                                       Operation<Boolean> upstream) {
        boolean modified = isModifiedRole(player, VanillaModifyDefinitions.BLOOD_FEUDIST);
        boolean success = upstream.call(player, multiplier, armour);
        if (modified && success) {
            finishCooldown(player, VanillaModifyDefinitions.BLOOD_FEUDIST,
                    TMMItems.PSYCHO_MODE, BLOOD_FEUDIST_PSYCHO_COOLDOWN_TICKS);
        }
        return success;
    }

    private static void finishCooldown(Player player, ResourceLocation roleId, Item item, int ticks) {
        SuccessfulShopEffectScope.completeSuccessfulEffect(player, () -> {
            if (isModifiedRole(player, roleId)) {
                player.getCooldowns().addCooldown(item, ticks);
            }
        });
    }

    private static boolean isModifiedRole(Player player, ResourceLocation roleId) {
        if (!(player instanceof ServerPlayer) || !VanillaRoleAccess.hasModifiedRole(player, roleId)) {
            return false;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        var role = game == null ? null : game.getRole(player);
        return role != null && roleId.equals(role.getIdentifier());
    }
}
