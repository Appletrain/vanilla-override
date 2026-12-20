package com.habitrain.vanillaoverride;

import com.habitrain.vanillaoverride.client.VanillaOverrideKeybinds;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.agmas.noellesroles.content.item.BoneStaffItem;

public final class VanillaOverrideModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Role HUD content is registered through the sre:role_client_bootstrap entrypoint.
        VanillaOverrideKeybinds.register();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (!(stack.getItem() instanceof BoneStaffItem)
                    || !VanillaRoleAccess.isModified(VanillaModifyDefinitions.UNDEAD_LORD)) return;
            for (int i = 0; i < lines.size(); i++) {
                Component line = lines.get(i);
                if (line.getContents() instanceof TranslatableContents text
                        && "item.noellesroles.bone_staff.tooltip.infection".equals(text.getKey())) {
                    lines.set(i, Component.translatable(text.getKey(), VanillaModifyDefinitions.BONE_STAFF_INFECTION)
                            .setStyle(line.getStyle()));
                    break;
                }
            }
        });
        com.habitrain.vanillaoverride.client.RedNavyClientMusic.register();
        com.habitrain.vanillaoverride.item.ExecutionerPistolItem.installClientFire(player -> {
            var hit = io.wifi.starrailexpress.util.WeaponRaycastUtils.tracePlayers(player, 30.0D);
            int id = hit instanceof net.minecraft.world.phys.EntityHitResult entityHit ? entityHit.getEntity().getId() : -1;
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new com.habitrain.vanillaoverride.net.ExecutionerPistolShootPayload(id));
            player.setXRot(player.getXRot() - 4.0F);
            io.wifi.starrailexpress.content.item.RevolverItem.spawnHandParticle();
        });
    }
}
