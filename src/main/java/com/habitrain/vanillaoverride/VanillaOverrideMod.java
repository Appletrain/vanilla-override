package com.habitrain.vanillaoverride;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.event.VanillaEvents;
import com.habitrain.vanillaoverride.event.VanillaOverrideSounds;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.vanillaoverride.net.VanillaPackets;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VanillaOverrideMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(VanillaOverrideIds.MOD_ID);
    private static boolean contentInitialized;

    /** Idempotent common content initialization used by both Fabric and Core entrypoints. */
    public static synchronized void initializeContent() {
        if (contentInitialized) return;
        VanillaComponents.register();
        VanillaEffects.register();
        VanillaItems.register();
        VanillaOverrideSounds.register();
        contentInitialized = true;
    }

    @Override
    public void onInitialize() {
        initializeContent();
        if (io.wifi.starrailexpress.game.ProductionBalance.enabled()) {
            io.wifi.starrailexpress.game.ProductionBalance.install(com.habitrain.vanillaoverride.event.VanillaBalance.INSTANCE);
            net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                    VanillaOverrideIds.id("production_roles"),
                    net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(VanillaOverrideIds.MOD_ID).orElseThrow(),
                    net.fabricmc.fabric.api.resource.ResourcePackActivationType.ALWAYS_ENABLED);
            VanillaEvents.register();
            com.habitrain.vanillaoverride.event.VanillaBalance.registerGuards();
        }
        VanillaPackets.register();
        LOGGER.info("[vanilla_override] initialized");
    }
}
