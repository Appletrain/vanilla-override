package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class GatherTransactionTest {
    @Test void emptyDeadUnloadedOrUnownedCandidatesNeverCostMoney() {
        var cost = new AtomicInteger();
        assertTrue(GatherTransaction.purchase(List.of("dead", "unloaded", "foreign"), x -> false,
                100, cost::addAndGet).isEmpty());
        assertTrue(GatherTransaction.purchase(List.of(), x -> true, 100, cost::addAndGet).isEmpty());
        assertEquals(0, cost.get());
    }
    @Test void insufficientFundsDoNotPartiallyGather() {
        var cost = new AtomicInteger();
        assertTrue(GatherTransaction.purchase(List.of("owned"), x -> true, 9, cost::addAndGet).isEmpty());
        assertEquals(0, cost.get());
    }
    @Test void successfulGatherChargesExactlyOnceAndReturnsFixedImmutableSnapshot() {
        var cost = new AtomicInteger();
        var result = GatherTransaction.purchase(List.of("owned1", "foreign", "owned2"),
                x -> x.startsWith("owned"), 10, cost::addAndGet);
        assertEquals(List.of("owned1", "owned2"), result);
        assertEquals(-10, cost.get());
        assertThrows(UnsupportedOperationException.class, () -> result.removeFirst());
    }
}
