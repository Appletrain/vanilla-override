package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents;
import io.wifi.starrailexpress.contract.economy.EconomyEvents;
import io.wifi.starrailexpress.contract.match.PlayerRuleEvents;
import io.wifi.starrailexpress.contract.match.RoleBalancePreset;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.SREItemUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Bridges only the role catalog, sparse state and items owned by this preset. */
public enum VanillaBalance implements RoleBalancePreset {
    INSTANCE;

    @Override public boolean providesGunDropRule() { return true; }
    @Override public TriState decideGunDrop(boolean hit, boolean executionTarget, boolean frenzy, TriState original) {
        if (!hit) return original;
        return executionTarget || frenzy ? TriState.FALSE : TriState.TRUE;
    }

    @Override public boolean assigned(Player player, Role role) {
        return VanillaRoleAccess.hasAssignedModifiedRole(player, switch (role) {
            case MERCENARY -> VanillaModifyDefinitions.MERCENARY;
            case STALKER -> VanillaModifyDefinitions.STALKER;
            case BLOOD_FEUDIST -> VanillaModifyDefinitions.BLOOD_FEUDIST;
            case BETTER_VIGILANTE -> VanillaModifyDefinitions.BETTER_VIGILANTE;
            case EXECUTIONER -> VanillaModifyDefinitions.EXECUTIONER;
            case UNDEAD_LORD -> VanillaModifyDefinitions.UNDEAD_LORD;
            case EXAMPLER -> VanillaModifyDefinitions.EXAMPLER;
            case NINJA -> VanillaModifyDefinitions.NINJA;
        });
    }
    @Override public boolean activeExampler(Player victim, Player examiner) {
        return VanillaRoleAccess.hasActiveModifiedRole(victim.level(), examiner, VanillaModifyDefinitions.EXAMPLER);
    }
    @Override public boolean contractAttack(Player killer, Player victim) {
        return VanillaRoleService.isContractAttack(killer, victim);
    }
    @Override public boolean canRetaliate(Player mercenary, Player target) {
        var state = VanillaComponents.MERCENARY.peek(mercenary);
        return target != null && state != null && state.getCanRetaliate().contains(target.getUUID());
    }
    @Override public void rememberAttacker(Player player, Player target) {
        if (player instanceof ServerPlayer sp) VanillaComponents.MERCENARY.getOrCreate(sp).addRetaliate(target.getUUID());
    }
    @Override public Benefits benefits(Player player) {
        var state = VanillaComponents.BLOOD_FEUDIST.peek(player);
        return state == null ? new Benefits(0, true) : new Benefits(state.getProgress(), state.isBenefitsEnabled());
    }
    @Override public boolean stalkerAttack(ServerPlayer attacker, Entity target) {
        return VanillaRoleService.handleStalkerLeftClickAttack(attacker, target);
    }
    @Override public void lastStand(ServerPlayer player) { RedNavyMusicService.refresh(player.serverLevel()); }
    @Override public boolean obsoletePsycho(Player player) { return PsychoRuntime.obsolete(player); }
    @Override public void psychoStarted(Player player) { PsychoRuntime.started(player); }
    @Override public void psychoStopped(Player player) { PsychoRuntime.stopped(player); }
    @Override public boolean ownsPsychoEquipment(Player player) {
        return player instanceof ServerPlayer && (PsychoRuntime.manages(player) || FrenzyRevolver.isApplied(player));
    }
    @Override public boolean hasFrenzyEquipment(Player player) { return FrenzyRevolver.isApplied(player); }
    @Override public void equipFrenzy(ServerPlayer player) { FrenzyRevolver.equipNow(player); }
    @Override public void clearFrenzyEquipment(Player player) { FrenzyRevolver.removeLingering(player); }

    private static boolean temporary(ItemStack stack) {
        return FrenzyRevolver.isFrenzyRevolver(stack) || stack.is(VanillaItems.EXECUTIONER_PISTOL);
    }
    public static void registerGuards() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity drop && temporary(drop.getItem())) drop.discard();
        });
        PlayerRuleEvents.ALLOW_PICKUP.register((player, stack) -> !temporary(stack)
                && !VanillaRoleService.isPickupBlocked(player)
                && (!stack.is(VanillaItems.FAKE_REVOLVER) || VanillaRoleService.canPickupFakeRevolver(player)));
        WeaponCombatEvents.BEFORE_GUN_FIRE.register(WeaponCombatEvents.PHASE_SECURITY_GUARD, (ctx, current) -> {
            ItemStack stack = ctx.weaponStack();
            // The bound pistol dispatches its own EXECUTIONER verdict after checking the holder.
            if ((stack.is(VanillaItems.EXECUTIONER_PISTOL) && ctx.kind() != WeaponCombatEvents.GunKind.EXECUTIONER)
                    || stack.is(VanillaItems.HARMLESS_REVOLVER) || stack.is(VanillaItems.FAKE_REVOLVER)) {
                return WeaponCombatEvents.FireVerdict.Cancel.silentBlock();
            }
            if (FrenzyRevolver.isFrenzyRevolver(stack) && !FrenzyRevolver.isFrenzyActive(ctx.shooter())) {
                FrenzyRevolver.removeLingering(ctx.shooter());
                return WeaponCombatEvents.FireVerdict.Cancel.silentBlock();
            }
            return current;
        });
        EconomyEvents.BEFORE_SHOP_PURCHASE.register(EconomyEvents.PHASE_RESTRICTION, (ctx, current) -> {
            if (ctx.previewStack().is(TMMItems.PSYCHO_MODE)
                    && VanillaRoleAccess.hasModifiedRole(ctx.buyer(), VanillaModifyDefinitions.EXAMPLER)
                    && SREItemUtils.countItem(ctx.buyer(), TMMItems.PSYCHO_MODE) <= 0) {
                return new EconomyEvents.ShopPurchaseVerdict.Deny("itemstack.exampler.shop.psychoitem.item_lore.1", true);
            }
            return current;
        });
    }
}
