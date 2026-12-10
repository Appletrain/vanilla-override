package com.habitrain.vanillaoverride.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Persistent entity tags cannot authorize an entity from a previous round or server session. */
final class EntityRoundScope<R> {
    private final String prefix;
    private final Map<R, String> tokens = new HashMap<>();

    EntityRoundScope(String prefix) { this.prefix = prefix; }
    String token(R round) { return tokens.computeIfAbsent(round, ignored -> prefix + UUID.randomUUID()); }
    boolean marked(Set<String> tags) { return tags.stream().anyMatch(tag -> tag.startsWith(prefix)); }
    boolean current(R round, Set<String> tags) {
        String token = tokens.get(round);
        return token != null && tags.contains(token);
    }
    void clear(R round) { tokens.remove(round); }
    void clear() { tokens.clear(); }
}
