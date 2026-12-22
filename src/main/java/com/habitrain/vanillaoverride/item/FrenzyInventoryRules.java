package com.habitrain.vanillaoverride.item;

/** Ownership decisions shared by first activation and inventory repair. */
final class FrenzyInventoryRules {
    private FrenzyInventoryRules() {}

    static boolean preserveInitialHand(boolean first, boolean savedEmpty,
                                       boolean markedHand, boolean upstreamTempGun) {
        // Upstream 5.0.0 tags its temporary gun with sre_frenzy_temp_gun and leaves an existing
        // main-hand gun unsaved when entering frenzy. Preserve only an untagged pre-existing item.
        return first && savedEmpty && !markedHand && !upstreamTempGun;
    }

    static int backpackEnd(int containerSize) { return Math.min(36, containerSize); }

    /**
     * 选择疯魔结束后把大背包暂存原物归还到快捷栏的目标槽位：
     * 优先放回进疯魔前的原快捷栏槽位；若已被占用则顺寻快捷栏首个空槽；全满返回 -1。
     */
    static int chooseRestoreHotbarSlot(int preferredSlot, boolean[] hotbarOccupied) {
        if (hotbarOccupied == null || hotbarOccupied.length == 0) return -1;
        if (preferredSlot >= 0 && preferredSlot < hotbarOccupied.length && !hotbarOccupied[preferredSlot]) {
            return preferredSlot;
        }
        for (int slot = 0; slot < hotbarOccupied.length; slot++) {
            if (!hotbarOccupied[slot]) return slot;
        }
        return -1;
    }
}
