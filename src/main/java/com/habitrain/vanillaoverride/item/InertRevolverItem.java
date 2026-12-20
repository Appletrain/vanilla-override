package com.habitrain.vanillaoverride.item;

import io.wifi.starrailexpress.content.item.RevolverItem;
import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.agmas.noellesroles.gunfx.GunTracers;
import org.jetbrains.annotations.NotNull;

/** A revolver-shaped item that deliberately never sends a damage request. */
public final class InertRevolverItem extends RevolverItem {
    public InertRevolverItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            if (stack.is(VanillaItems.FAKE_REVOLVER)) GunTracers.broadcastFake(serverPlayer);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
            serverPlayer.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
