package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class BoneWandItem extends Item {
    public BoneWandItem(Properties properties) { super(properties); }
    @Override
    public @NotNull InteractionResult interactLivingEntity(
            ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (player instanceof ServerPlayer owner && entity instanceof ServerPlayer target
                && VanillaRoleService.infectWithBoneWand(owner, target, stack)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
