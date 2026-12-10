package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class EntityRoundScopeTest {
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
