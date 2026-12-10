package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Infection is player state, not a property of the upstream undead role. */
public final class InfectionComponent implements RoleComponent {
    private final Player player;
    private double amount;
    private int conversionTicks;
    @Nullable private UUID owner;

    public InfectionComponent(Player player) { this.player = player; }
    @Override public Player getPlayer() { return player; }
    @Override public void init() { amount = 0; conversionTicks = 0; owner = null; sync(); }
    @Override public void clear() { init(); }
    public double getAmount() { return amount; }
    public int getConversionTicks() { return conversionTicks; }
    @Nullable public UUID getOwner() { return owner; }
    public boolean add(double delta, UUID source) {
        if (!Double.isFinite(delta) || delta <= 0) return false;
        amount = Math.min(100.0D, amount + delta);
        owner = source;
        if (amount >= 100.0D && conversionTicks == 0) conversionTicks = 60;
        sync();
        return true;
    }
    public void tickDecay() {
        if (conversionTicks > 0) conversionTicks--;
        else if (amount > 0) amount = Math.max(0.0D, amount - 0.1D);
    }
    public void resetInfection() { init(); }
    public void sync() { VanillaComponents.INFECTION.sync(player); }
    @Override public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putDouble("amount", amount);
        tag.putInt("conversionTicks", conversionTicks);
        if (owner != null) tag.putUUID("owner", owner);
    }
    @Override public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        double value = tag.getDouble("amount");
        amount = Double.isFinite(value) ? Math.max(0.0D, Math.min(100.0D, value)) : 0.0D;
        conversionTicks = Math.max(0, tag.getInt("conversionTicks"));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
