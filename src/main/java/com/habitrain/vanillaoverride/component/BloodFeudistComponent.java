package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class BloodFeudistComponent implements RoleComponent {
    private final Player player;
    private long lastCheckTime;
    private int progress;
    private boolean benefitsEnabled = true;

    public BloodFeudistComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { lastCheckTime = 0; progress = 0; benefitsEnabled = true; sync(); }
    @Override public void clear() { init(); }

    public long getLastCheckTime() { return lastCheckTime; }
    public void setLastCheckTime(long t) { this.lastCheckTime = t; sync(); }
    public int getProgress() { return progress; }
    public void addProgress() { progress = Math.min(5, progress + 1); sync(); }
    public boolean isBenefitsEnabled() { return benefitsEnabled; }
    public void toggleBenefits() { benefitsEnabled = !benefitsEnabled; sync(); }

    public void sync() { VanillaComponents.BLOOD_FEUDIST.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLong("lastCheckTime", lastCheckTime);
        tag.putInt("progress", progress);
        tag.putBoolean("benefitsEnabled", benefitsEnabled);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        lastCheckTime = Math.max(0L, tag.getLong("lastCheckTime"));
        progress = Math.max(0, Math.min(5, tag.getInt("progress")));
        benefitsEnabled = !tag.contains("benefitsEnabled") || tag.getBoolean("benefitsEnabled");
    }
}
