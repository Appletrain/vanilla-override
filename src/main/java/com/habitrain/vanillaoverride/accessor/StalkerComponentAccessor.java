package com.habitrain.vanillaoverride.accessor;

/**
 * Accessor interface for StalkerPlayerComponent
 * This allows external code to access the psycho mode methods added by the mixin
 */
public interface StalkerComponentAccessor {
    boolean vanillaOverride$isPsychoModeActive();
    void vanillaOverride$setPsychoModeActive(boolean active);
    int vanillaOverride$getPsychoModeTimer();
    int vanillaOverride$getDashCooldown();
}