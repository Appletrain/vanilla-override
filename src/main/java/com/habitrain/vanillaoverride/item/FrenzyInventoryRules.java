package com.habitrain.vanillaoverride.item;

/** Ownership decisions shared by first activation and inventory repair. */
final class FrenzyInventoryRules {
    private FrenzyInventoryRules() {}

    static boolean preserveInitialHand(boolean first, boolean savedEmpty,
                                       boolean markedHand, boolean upstreamTempGun) {
        // Upstream 5.0.0 tags its temporary gun with sre_frenzy_temp_gun and leaves an existing
        // main-hand gun unsaved when entering frenzy. Preserve only an untagged pre-existing item.
        return first && savedEmpty && !markedHand && !upstreamTempGun;
    }

    static int backpackEnd(int containerSize) { return Math.min(36, containerSize); }
}
