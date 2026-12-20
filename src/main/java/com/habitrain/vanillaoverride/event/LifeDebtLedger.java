package com.habitrain.vanillaoverride.event;

import java.util.HashMap;
import java.util.Map;

/** A debt survives mark/owner changes; only settlement or its owning round can remove it. */
final class LifeDebtLedger<P, R> {
    static final int DURATION = 15 * 20;
    record Debt<R>(R round, long dueTick, boolean ownShot) {
        boolean blocksSpecial(R currentRound, long now, boolean stillDelayer, boolean psycho) {
            return ownShot && stillDelayer && psycho && currentRound == round && now < dueTick;
        }
    }
    private final Map<P, Debt<R>> debts = new HashMap<>();
    void start(P player, R round, long now, boolean ownShot) {
        debts.putIfAbsent(player, new Debt<>(round, now + DURATION, ownShot));
    }
    Debt<R> get(P player) { return debts.get(player); }
    boolean contains(P player) { return debts.containsKey(player); }
    void settled(P player) { debts.remove(player); }
    void clear(R round) { debts.entrySet().removeIf(e -> e.getValue().round() == round); }
    void clear() { debts.clear(); }
    static boolean crossesExtension(int previous, int current, boolean used) {
        return !used && previous > 1700 && current <= 1700 && current > 0;
    }
}
