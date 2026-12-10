package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LifeDebtLedgerTest {
    @Test void reMarkAndRepeatedGunshotsCannotExtendOrForgiveStartedDebt() {
        var debts = new LifeDebtLedger<String, Object>();
        Object firstRound = new Object();
        Object otherRound = new Object();
        debts.start("target", firstRound, 100);
        debts.start("target", otherRound, 200);
        assertEquals(400, debts.get("target").dueTick());
        assertSame(firstRound, debts.get("target").round());
        debts.clear(otherRound);
        assertTrue(debts.contains("target"));
        debts.settled("target");
        assertFalse(debts.contains("target"));
    }

    @Test void roundAndServerTeardownAreDimensionIsolatedAndIdempotent() {
        var debts = new LifeDebtLedger<String, Object>();
        Object a = new Object(), b = new Object();
        debts.start("a", a, 0);
        debts.start("b", b, 0);
        debts.clear(a);
        debts.clear(a);
        assertFalse(debts.contains("a"));
        assertTrue(debts.contains("b"));
        debts.clear();
        assertFalse(debts.contains("b"));
    }

    @Test void extensionRequiresFirstDownwardCrossingOfEightyFiveSeconds() {
        assertTrue(LifeDebtLedger.crossesExtension(1701, 1700, false));
        assertTrue(LifeDebtLedger.crossesExtension(1800, 1690, false));
        assertFalse(LifeDebtLedger.crossesExtension(1700, 1699, false));
        assertFalse(LifeDebtLedger.crossesExtension(1600, 1800, false));
        assertFalse(LifeDebtLedger.crossesExtension(1800, 0, false));
        assertFalse(LifeDebtLedger.crossesExtension(1800, 1700, true));
    }
}
