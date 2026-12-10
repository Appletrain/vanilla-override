package com.habitrain.vanillaoverride.event;

/** A replaced, extended or upgraded effect is no longer safe for the provider to remove. */
final class EffectOwnership {
    private EffectOwnership() {}
    static boolean matches(Object current, Object observed, int duration, long remaining,
                           int amplifier, int observedAmplifier) {
        return current != null && current == observed && amplifier == observedAmplifier
                && duration >= 0 && duration <= Math.max(0, remaining) + 1;
    }
}
