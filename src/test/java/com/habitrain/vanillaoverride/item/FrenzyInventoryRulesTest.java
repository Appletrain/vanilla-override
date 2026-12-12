package com.habitrain.vanillaoverride.item;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrenzyInventoryRulesTest {
    @Test void upstreamTaggedFrenzyGunIsNeverLaunderedAsOwnedLoot() {
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, true, false, true));
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, false, false, true));
    }

    @Test void ownedMainhandRevolverOrItemIsPreservedOnFirstApplication() {
        // Shop frenzy with player's own 150g untagged Revolver in main hand (upstream leaves savedMainhandItem EMPTY)
        assertTrue(FrenzyInventoryRules.preserveInitialHand(true, true, false, false));
        // Subsequent invariant repair ticks never re-run initial hand preservation
        assertFalse(FrenzyInventoryRules.preserveInitialHand(false, true, false, false));
        // Non-gun item already stashed by upstream in savedMainhandItem is not copied twice
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, false, false, false));
        // Our own tagged FrenzyRevolver is never treated as player-owned gear
        assertFalse(FrenzyInventoryRules.preserveInitialHand(true, true, true, false));
    }

    @Test void backpackNeverIncludesArmorOrOffhand() {
        assertEquals(36, FrenzyInventoryRules.backpackEnd(41));
        assertEquals(36, FrenzyInventoryRules.backpackEnd(36));
        assertEquals(20, FrenzyInventoryRules.backpackEnd(20));
    }
}
