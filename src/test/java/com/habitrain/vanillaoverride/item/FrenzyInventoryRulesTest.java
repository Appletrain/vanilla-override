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

    @Test void reclaimedGunSlotIsAvailableWithEveryOtherSlotFull() {
        boolean[] occupied = new boolean[9];
        java.util.Arrays.fill(occupied, true);
        occupied[7] = false;
        assertEquals(7, FrenzyInventoryRules.chooseRestoreHotbarSlot(7, occupied));
    }

    @Test void restoreSlotPrefersOriginalHotbarSlotAndFallsBackToFreeSlot() {
        boolean[] freePreferred = new boolean[9];
        freePreferred[0] = true;
        freePreferred[1] = true;
        assertEquals(3, FrenzyInventoryRules.chooseRestoreHotbarSlot(3, freePreferred));

        boolean[] occupiedPreferred = new boolean[9];
        occupiedPreferred[0] = true;
        occupiedPreferred[3] = true;
        assertEquals(1, FrenzyInventoryRules.chooseRestoreHotbarSlot(3, occupiedPreferred));

        boolean[] full = new boolean[9];
        java.util.Arrays.fill(full, true);
        assertEquals(-1, FrenzyInventoryRules.chooseRestoreHotbarSlot(3, full));
    }
}
