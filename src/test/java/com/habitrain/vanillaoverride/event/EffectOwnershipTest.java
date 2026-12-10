package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectOwnershipTest {
    @Test void onlyObservedFiniteEffectMayBeRemoved() {
        Object owned = new Object();
        assertTrue(EffectOwnership.matches(owned, owned, 29, 30, 0, 0));
        assertTrue(EffectOwnership.matches(owned, owned, 31, 30, 0, 0));
        assertFalse(EffectOwnership.matches(new Object(), owned, 30, 30, 0, 0));
        assertFalse(EffectOwnership.matches(null, null, 0, 0, 0, 0));
        assertFalse(EffectOwnership.matches(owned, owned, -1, 30, 0, 0));
    }
    @Test void ExtendedOrUpgradedExternalEffectIsPreserved() {
        Object owned = new Object();
        assertFalse(EffectOwnership.matches(owned, owned, 300, 30, 0, 0));
        assertFalse(EffectOwnership.matches(owned, owned, 30, 30, 1, 0));
    }
}
