package com.habitrain.vanillaoverride.item;

/** Ownership decisions shared by first activation and inventory repair. */
final class FrenzyInventoryRules {
    private FrenzyInventoryRules() {}

    static boolean preserveInitialHand(boolean nativeFrenzy, boolean first,
                                       boolean savedEmpty, boolean markedHand) {
        // Native start already saved the original, even when it was EMPTY. Its new gun is not loot.
        return !nativeFrenzy && first && savedEmpty && !markedHand;
    }

    static int backpackEnd(int containerSize) { return Math.min(36, containerSize); }
}
