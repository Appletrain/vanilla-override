package com.habitrain.vanillaoverride.event;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/** A gather transaction snapshots valid ownership before charging or computing placement angles. */
final class GatherTransaction {
    private GatherTransaction() {}
    static <T> List<T> purchase(List<T> candidates, Predicate<T> valid, int balance, IntConsumer debit) {
        List<T> selected = candidates.stream().filter(valid).toList();
        if (selected.isEmpty() || balance < 10) return List.of();
        debit.accept(-10);
        return selected;
    }
}
