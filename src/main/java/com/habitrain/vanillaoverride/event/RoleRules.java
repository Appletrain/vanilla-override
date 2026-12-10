package com.habitrain.vanillaoverride.event;

/** Pure production rules at role/economy boundaries; no client or registry initialization. */
public final class RoleRules {
    private RoleRules() {}
    static boolean feudistProgress(boolean running, boolean sameWorld, boolean suicide,
                                   boolean victimGood, boolean killerGood) {
        return running && sameWorld && !suicide && victimGood && killerGood;
    }
    static boolean retainFrenzy(boolean before, boolean current, boolean authorized) {
        return before && current && authorized;
    }
    static int contractCooldown(boolean succeeded) { return succeeded ? 90 * 20 : 0; }
    static int executionerSupplement(int base) { return Math.max(0, 150 - base); }
    public static int halfPrice(int original) { return Math.max(1, original / 2); }
}
