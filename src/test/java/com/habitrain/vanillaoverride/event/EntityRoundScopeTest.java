package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class EntityRoundScopeTest {
    @Test void missedCleanupAndTemporaryReadFailureDoNotJoinTwoRounds() {
        var serverId = java.util.UUID.randomUUID();
        var current = new java.util.concurrent.atomic.AtomicReference<>(
                new com.habitrain.core.api.match.MatchRoundId(serverId, 1, "a"));
        var scope = new EntityRoundScope<String>("provider.round.", level -> current.get());
        String token = scope.token("world");
        current.set(null);
        assertTrue(scope.current("world", Set.of(token)));
        current.set(new com.habitrain.core.api.match.MatchRoundId(serverId, 2, "a"));
        assertFalse(scope.current("world", Set.of(token)));
        String next = scope.token("world");
        assertNotEquals(token, next);
        assertTrue(scope.current("world", Set.of(next)));
        assertFalse(scope.current("world", Set.of(token)));
    }

    @Test void unloadedEntitiesCannotCrossRoundOrDimensionBoundaries() {
        var scope = new EntityRoundScope<Object>("provider.round.");
        Object a = new Object(), b = new Object();
        String old = scope.token(a);
        assertTrue(scope.current(a, Set.of(old)));
        assertFalse(scope.current(b, Set.of(old)));
        scope.clear(a);
        assertFalse(scope.current(a, Set.of(old)));
        assertNotEquals(old, scope.token(a));
        assertTrue(scope.marked(Set.of(old)));
    }

    @Test void serverRestartDoesNotTrustPersistedToken() {
        var first = new EntityRoundScope<String>("provider.round.");
        String old = first.token("world");
        var restarted = new EntityRoundScope<String>("provider.round.");
        assertFalse(restarted.current("world", Set.of(old)));
        assertNotEquals(old, restarted.token("world"));
    }
}
