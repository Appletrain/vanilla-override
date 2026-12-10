package com.habitrain.vanillaoverride.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.game.roles.killer.stalker.StalkerPlayerComponent;
import org.agmas.noellesroles.init.ModItems;

/** Server-owned maximum-charge dash intent. Psycho does not depend on the phase-three mode toggle. */
public final class StalkerDashService {
    private StalkerDashService() {}

    public static boolean eligible(int phase, boolean psycho, boolean dashMode) {
        return psycho || (phase == 3 && dashMode);
    }
    public static int cooldown(boolean psycho) { return psycho ? 35 : 40; }

    public static boolean dashStalkerWithQ(ServerPlayer player) {
        if (!canDashWithQ(player)) return false;
        var component = StalkerPlayerComponent.KEY.maybeGet(player).orElse(null);
        if (component == null) return false;
        component.isCharging = true;
        component.chargeTime = StalkerPlayerComponent.MAX_CHARGE_TIME;
        component.releaseCharge();
        if (!component.isDashing) return false;
        component.dashCooldown = cooldown(VanillaRoleService.isStalkerPsychoMode(player));
        component.dashDirection = player.getLookAngle().normalize();
        component.sync();
        return true;
    }

    public static boolean canDashWithQ(ServerPlayer player) {
        if (!VanillaRoleService.isStalker(player)) return false;
        var component = StalkerPlayerComponent.KEY.maybeGet(player).orElse(null);
        return component != null && !component.isDashing && !component.isDashOnCooldown()
                && (knife(player.getMainHandItem()) || knife(player.getOffhandItem()))
                && eligible(component.phase, VanillaRoleService.isStalkerPsychoMode(player), component.dashModeActive);
    }
    private static boolean knife(ItemStack stack) {
        return stack.is(ModItems.STALKER_KNIFE) || stack.is(ModItems.STALKER_KNIFE_OFFHAND)
                || stack.is(com.habitrain.vanillaoverride.item.VanillaItems.STALKER_DAGGER)
                || stack.is(com.habitrain.vanillaoverride.item.VanillaItems.STALKER_DAGGER_OFFHAND);
    }
}
