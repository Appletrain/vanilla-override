package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoleRulesTest {
    @Test void onlyActualNonSuicideGoodFactionDeathsAdvanceFeudist() {
        assertTrue(RoleRules.feudistProgress(true, true, false, true, true));
        assertFalse(RoleRules.feudistProgress(false, true, false, true, true));
        assertFalse(RoleRules.feudistProgress(true, false, false, true, true));
        assertFalse(RoleRules.feudistProgress(true, true, true, true, true));
        assertFalse(RoleRules.feudistProgress(true, true, false, false, true));
        assertFalse(RoleRules.feudistProgress(true, true, false, true, false));
    }
    @Test void targetExemptionNeverResurrectsStoppedOrUnauthorizedFrenzy() {
        assertTrue(RoleRules.retainFrenzy(true, true, true));
        assertFalse(RoleRules.retainFrenzy(false, true, true));
        assertFalse(RoleRules.retainFrenzy(true, false, true));
        assertFalse(RoleRules.retainFrenzy(true, true, false));
    }
    @Test void onlySuccessfulContractStartsNinetySecondCooldown() {
        assertEquals(1800, RoleRules.contractCooldown(true));
        assertEquals(0, RoleRules.contractCooldown(false));
    }
    @Test void executionerNeverReducesHigherBaseRewards() {
        assertEquals(100, RoleRules.executionerSupplement(50));
        assertEquals(0, RoleRules.executionerSupplement(150));
        assertEquals(0, RoleRules.executionerSupplement(250));
    }
    @Test void halfPriceRoundsDownWithMinimumOne() {
        assertEquals(1, RoleRules.halfPrice(0));
        assertEquals(1, RoleRules.halfPrice(1));
        assertEquals(162, RoleRules.halfPrice(325));
    }
}
