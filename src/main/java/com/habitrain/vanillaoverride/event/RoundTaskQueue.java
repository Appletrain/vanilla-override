package com.habitrain.vanillaoverride.event;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/** Delayed tasks that are discarded when their round ends. */
final class RoundTaskQueue<K> {
    private final Map<K, PriorityQueue<Task>> queues = new HashMap<>();
    private long sequence;

    void schedule(K round, long dueTick, Runnable action) {
        queues.computeIfAbsent(round, ignored -> new PriorityQueue<>(
                Comparator.comparingLong(Task::dueTick).thenComparingLong(Task::sequence)))
                .add(new Task(dueTick, sequence++, action));
    }

    void tick(K round, long currentTick) {
        PriorityQueue<Task> queue = queues.get(round);
        if (queue == null) return;
        // Remove before executing: callbacks may schedule another task or end the round.
        while (queues.get(round) == queue && !queue.isEmpty() && queue.peek().dueTick <= currentTick) {
            queue.remove().action.run();
        }
        if (queue.isEmpty()) queues.remove(round, queue);
    }

    void clear(K round) {
        queues.remove(round);
    }

    void clear() {
        queues.clear();
    }

    private record Task(long dueTick, long sequence, Runnable action) {}
}
