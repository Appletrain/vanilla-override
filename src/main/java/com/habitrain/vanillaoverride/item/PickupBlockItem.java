package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.effect.VanillaEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PickupBlockItem extends Item {
    
    public PickupBlockItem(Properties properties) {
        super(properties);
    }
    
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!activate(player)) return InteractionResultHolder.fail(stack);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    /** Shop activation does not use or consume the buyer's held item. */
    public static boolean activate(Player player) {
        if (!(player instanceof ServerPlayer buyer)
                || !com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasModifiedRole(buyer,
                    com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions.BLOOD_FEUDIST)
                || !io.wifi.starrailexpress.game.GameUtils.isPlayerAliveAndSurvival(buyer)
                || player.getCooldowns().isOnCooldown(VanillaItems.PICKUP_BLOCK)) return false;
        for (ServerPlayer target : buyer.serverLevel().players()) {
            if (io.wifi.starrailexpress.game.GameUtils.isPlayerAliveAndSurvival(target)) {
                target.addEffect(VanillaEffects.pickupBlock(30 * 20));
            }
        }
        player.getCooldowns().addCooldown(VanillaItems.PICKUP_BLOCK, 60 * 20);
        return true;
    }
}
