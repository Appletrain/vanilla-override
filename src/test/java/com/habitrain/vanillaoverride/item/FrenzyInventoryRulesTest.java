package com.habitrain.vanillaoverride.item;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrenzyInventoryRulesTest {
    @Test void nativeEmptyHandNeverLaundersTheGeneratedGun() {
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, true, true, false));
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, true, false, false));
    }

    @Test void genericPsychoPreservesOwnedHandExactlyOnFirstApplication() {
        assertTrue(FrenzyInventoryRules.preserveInitialHand(false, true, true, false));
        assertFalse(FrenzyInventoryRules.preserveInitialHand(false, false, true, false));
        assertFalse(FrenzyInventoryRules.preserveInitialHand(false, true, false, false));
        assertFalse(FrenzyInventoryRules.preserveInitialHand(false, true, true, true));
    }

    @Test void backpackNeverIncludesArmorOrOffhand() {
        assertEquals(36, FrenzyInventoryRules.backpackEnd(41));
        assertEquals(36, FrenzyInventoryRules.backpackEnd(36));
        assertEquals(20, FrenzyInventoryRules.backpackEnd(20));
    }
}
