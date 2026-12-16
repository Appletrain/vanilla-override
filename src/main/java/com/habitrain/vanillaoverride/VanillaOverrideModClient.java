package com.habitrain.vanillaoverride;

import com.habitrain.vanillaoverride.client.VanillaOverrideKeybinds;
import net.fabricmc.api.ClientModInitializer;

public final class VanillaOverrideModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Role HUD content is registered through Core's role_client_extensions entrypoint.
        VanillaOverrideKeybinds.register();
        com.habitrain.vanillaoverride.client.RedNavyClientMusic.register();
        com.habitrain.vanillaoverride.item.ExecutionerPistolItem.installClientFire(player -> {
            var hit = io.wifi.starrailexpress.content.item.RevolverItem.getGunTarget(player);
            int id = hit instanceof net.minecraft.world.phys.EntityHitResult entityHit ? entityHit.getEntity().getId() : -1;
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new com.habitrain.vanillaoverride.net.ExecutionerPistolShootPayload(id));
            player.setXRot(player.getXRot() - 4.0F);
            io.wifi.starrailexpress.content.item.RevolverItem.spawnHandParticle();
        });
    }
}
