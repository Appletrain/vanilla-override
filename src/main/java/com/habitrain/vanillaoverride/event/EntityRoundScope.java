package com.habitrain.vanillaoverride.event;

import com.habitrain.core.api.match.MatchRoundId;
import com.habitrain.core.api.match.MatchStateApi;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/** Persistent entity tags cannot authorize an entity from a previous round or server session. */
final class EntityRoundScope<R> {
    private static final Logger LOGGER = LoggerFactory.getLogger(EntityRoundScope.class);
    private record Binding(String token, MatchRoundId round) {}
    private final String prefix;
    private final Function<R, MatchRoundId> lookup;
    private final Map<R, Binding> tokens = new HashMap<>();

    EntityRoundScope(String prefix) {
        this(prefix, key -> key instanceof ServerLevel level ? MatchStateApi.round(level).orElse(null) : null);
    }
    EntityRoundScope(String prefix, Function<R, MatchRoundId> lookup) {
        this.prefix = prefix;
        this.lookup = lookup;
    }
    private Binding binding(R key, boolean create) {
        Binding old = tokens.get(key);
        if (old == null && !create) return null;
        MatchRoundId round = lookup.apply(key);
        if (old != null && (round == null || round.equals(old.round()))) return old;
        if (old != null && old.round() != null) {
            LOGGER.warn("Entity token mismatch for {} (previous={}, current={})", prefix, old.round(), round);
            old = null;
        }
        Binding next = new Binding(old == null ? prefix + UUID.randomUUID() : old.token(), round);
        tokens.put(key, next);
        return next;
    }
    String token(R round) { return binding(round, true).token(); }
    boolean marked(Set<String> tags) { return tags.stream().anyMatch(tag -> tag.startsWith(prefix)); }
    boolean current(R round, Set<String> tags) {
        Binding binding = binding(round, false);
        return binding != null && tags.contains(binding.token());
    }
    void clear(R round) { tokens.remove(round); }
    void clear() { tokens.clear(); }
}
