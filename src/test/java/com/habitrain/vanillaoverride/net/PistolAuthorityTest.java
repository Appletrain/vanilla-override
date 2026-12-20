package com.habitrain.vanillaoverride.net;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class PistolAuthorityTest {
    private final UUID holder = UUID.randomUUID(), mercenary = UUID.randomUUID(), employer = UUID.randomUUID();
    private final UUID token = UUID.randomUUID();

    private PistolAuthority.Shot shot(int rejectedGate, UUID activeToken) {
        return new PistolAuthority.Shot(holder, rejectedGate == 8 ? UUID.randomUUID() : holder,
                mercenary, employer, rejectedGate == 9 ? UUID.randomUUID() : mercenary,
                token, activeToken, rejectedGate != 0, rejectedGate != 1, rejectedGate != 2,
                rejectedGate != 3, rejectedGate != 4, rejectedGate != 5,
                rejectedGate == 10 ? 900 : rejectedGate == 11 ? Double.NaN : 9, rejectedGate != 6);
    }

    @Test void blankFireRequiresAnUnboundPistolOrTheMatchingHolder() {
        assertTrue(PistolAuthority.canTrigger(holder, null, null, null, null));
        assertTrue(PistolAuthority.canTrigger(holder, holder, mercenary, employer, token));
        assertFalse(PistolAuthority.canTrigger(holder, holder, mercenary, employer, null));
        assertFalse(PistolAuthority.canTrigger(holder, UUID.randomUUID(), mercenary, employer, token));
        assertFalse(PistolAuthority.canTrigger(holder, null, mercenary, employer, token));
    }

    @Test void activationRequiresALiveContractAndMatchingTokenEvenOnMiss() {
        assertFalse(PistolAuthority.activated(null, null, true));
        assertFalse(PistolAuthority.activated(token, token, false));
        assertFalse(PistolAuthority.activated(token, UUID.randomUUID(), true));
        assertTrue(PistolAuthority.activated(token, token, true));
        assertFalse(PistolAuthority.allows(shot(9, token)), "Wrong target cannot be executed");
    }

    @Test void everyFailedAuthorityGateRejectsWithoutMutation() {
        for (int gate = 0; gate <= 11; gate++) {
            UUID active = gate == 7 ? UUID.randomUUID() : token;
            var deaths = new AtomicInteger();
            var consumes = new AtomicInteger();
            assertFalse(PistolAuthority.fire(shot(gate, active), deaths::incrementAndGet,
                    () -> false, consumes::incrementAndGet), "gate " + gate);
            assertEquals(0, deaths.get());
            assertEquals(0, consumes.get());
        }
    }

    @Test void protectionVetoDoesNotConsumeOrInvalidateToken() {
        var consumes = new AtomicInteger();
        var deaths = new AtomicInteger();
        assertFalse(PistolAuthority.fire(shot(-1, token), deaths::incrementAndGet,
                () -> true, consumes::incrementAndGet));
        assertEquals(1, deaths.get());
        assertEquals(0, consumes.get());
    }

    @Test void successConsumesOnceAndReplayedTokenCannotKillAgain() {
        var active = new AtomicReference<>(token);
        var consumes = new AtomicInteger();
        var deaths = new AtomicInteger();
        Runnable consume = () -> { active.set(null); consumes.incrementAndGet(); };
        assertTrue(PistolAuthority.fire(shot(-1, active.get()), deaths::incrementAndGet, () -> false, consume));
        assertFalse(PistolAuthority.fire(shot(-1, active.get()), deaths::incrementAndGet, () -> false, consume));
        assertEquals(1, deaths.get());
        assertEquals(1, consumes.get());
    }

    @Test void failedDeathCallbackDoesNotCommitConsumption() {
        var consumes = new AtomicInteger();
        assertThrows(IllegalStateException.class, () -> PistolAuthority.fire(shot(-1, token),
                () -> { throw new IllegalStateException("upstream"); }, () -> false, consumes::incrementAndGet));
        assertEquals(0, consumes.get());
    }
}
