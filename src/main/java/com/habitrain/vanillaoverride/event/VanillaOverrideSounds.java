package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class VanillaOverrideSounds {
    public static final SoundEvent RED_NAVY = register("red_navy");

    private VanillaOverrideSounds() {}

    private static SoundEvent register(String path) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT,
                VanillaOverrideIds.id(path), SoundEvent.createVariableRangeEvent(VanillaOverrideIds.id(path)));
    }

    public static void register() {}
}
