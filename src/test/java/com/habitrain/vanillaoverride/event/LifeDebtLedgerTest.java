package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LifeDebtLedgerTest {
    @Test void reMarkAndRepeatedGunshotsCannotExtendOrForgiveStartedDebt() {
        var debts = new LifeDebtLedger<String, Object>();
        Object firstRound = new Object();
        Object otherRound = new Object();
        debts.start("target", firstRound, 100, false);
        debts.start("target", otherRound, 200, false);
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
        debts.start("a", a, 0, false);
        debts.start("b", b, 0, false);
        debts.clear(a);
        debts.clear(a);
        assertFalse(debts.contains("a"));
        assertTrue(debts.contains("b"));
        debts.clear();
        assertFalse(debts.contains("b"));
    }

    @Test void specialDamageRequiresAnUnexpiredPersonalGunshotAndActivePsycho() {
        var debts = new LifeDebtLedger<String, Object>();
        var round = new Object();
        debts.start("self", round, 100, true);
        debts.start("marked", round, 100, false);
        debts.start("marked", round, 200, true);
        var self = debts.get("self");
        assertTrue(self.blocksSpecial(round, 100, true, true));
        assertTrue(self.blocksSpecial(round, 399, true, true));
        assertFalse(self.blocksSpecial(round, 400, true, true));
        assertFalse(self.blocksSpecial(round, 200, false, true));
        assertFalse(self.blocksSpecial(round, 200, true, false));
        assertFalse(self.blocksSpecial(new Object(), 200, true, true));
        assertFalse(debts.get("marked").blocksSpecial(round, 200, true, true));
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
