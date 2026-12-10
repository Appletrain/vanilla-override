package com.habitrain.vanillaoverride.effect;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class VanillaEffects {
    public static final MobEffect PICKUP_BLOCK = Registry.register(
            BuiltInRegistries.MOB_EFFECT,
            VanillaOverrideIds.id("pickup_block"),
            new MobEffect(MobEffectCategory.HARMFUL, 0x555555) {
                @Override
                public boolean applyEffectTick(LivingEntity entity, int amplifier) {
                    return true;
                }

                @Override
                public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
                    return true;
                }
            }
    );

    private VanillaEffects() {}

    public static MobEffectInstance pickupBlock(int ticks) {
        return new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(PICKUP_BLOCK),
                ticks, 0, false, false, true);
    }

    public static void register() {
    }
}
