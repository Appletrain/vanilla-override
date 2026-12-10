package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.NotNull;

public final class CameraShearsItem extends Item {
    public CameraShearsItem(Properties properties) { super(properties); }
    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        return VanillaRoleService.disableCamera(player, context.getClickedPos(), context.getItemInHand())
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
}
