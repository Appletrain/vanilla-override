package com.habitrain.vanillaoverride;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.event.PortModifierFixes;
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
        VanillaEffects.register();
        VanillaItems.register();
        VanillaOverrideSounds.register();
        contentInitialized = true;
    }

    @Override
    public void onInitialize() {
        initializeContent();
        VanillaEvents.register();
        PortModifierFixes.register();
        VanillaPackets.register();
        LOGGER.info("[vanilla_override] initialized");
    }
}
