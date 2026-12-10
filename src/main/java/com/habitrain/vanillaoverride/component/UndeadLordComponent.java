package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class UndeadLordComponent implements RoleComponent {
    private final Player player;
    private int reviveCooldownTicks;
    private int amplifierTicks;
    private final java.util.Set<java.util.UUID> minions = new java.util.HashSet<>();

    public UndeadLordComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { reviveCooldownTicks = 0; amplifierTicks = 0; minions.clear(); sync(); }
    @Override public void clear() { init(); }
    public int getReviveCooldownTicks() { return reviveCooldownTicks; }
    public void setReviveCooldownTicks(int ticks) { reviveCooldownTicks = Math.max(0, ticks); sync(); }
    public void tick() { if (reviveCooldownTicks > 0) reviveCooldownTicks--; if (amplifierTicks > 0) amplifierTicks--; }
    public int getAmplifierTicks() { return amplifierTicks; }
    public void setAmplifierTicks(int ticks) { amplifierTicks = Math.max(0, ticks); sync(); }
    public boolean isAmplified() { return amplifierTicks > 0; }
    public java.util.Set<java.util.UUID> getMinions() { return java.util.Collections.unmodifiableSet(minions); }
    public void addMinion(java.util.UUID id) { minions.add(id); sync(); }
    public void removeMinion(java.util.UUID id) { minions.remove(id); sync(); }
    public void clearMinions() { minions.clear(); sync(); }
    public void sync() { VanillaComponents.UNDEAD_LORD.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putInt("reviveCooldownTicks", reviveCooldownTicks);
        tag.putInt("amplifierTicks", amplifierTicks);
        tag.putInt("minionCount", minions.size());
        int index = 0;
        for (java.util.UUID minion : minions) tag.putUUID("minion_" + index++, minion);
    }
    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        reviveCooldownTicks = Math.max(0, tag.getInt("reviveCooldownTicks"));
        amplifierTicks = Math.max(0, tag.getInt("amplifierTicks"));
        minions.clear();
        int count = Math.max(0, Math.min(128, tag.getInt("minionCount")));
        for (int index = 0; index < count; index++) {
            if (tag.hasUUID("minion_" + index)) minions.add(tag.getUUID("minion_" + index));
        }
    }
}
