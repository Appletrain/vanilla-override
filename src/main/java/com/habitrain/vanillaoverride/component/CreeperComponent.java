package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class CreeperComponent implements RoleComponent {
    private final Player player;
    private boolean primed;
    private int primeTime;
    private float explosionRadius;
    private boolean gunTriggered;

    public CreeperComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() { primed = false; primeTime = 0; explosionRadius = 5.0F; gunTriggered = false; sync(); }
    @Override public void clear() { init(); }

    public boolean isPrimed() { return primed; }
    public void setPrimed(boolean v) { this.primed = v; sync(); }
    public int getPrimeTime() { return primeTime; }
    public void tickPrime() { if (primeTime > 0 && --primeTime % 10 == 0) sync(); }
    public void setPrimeTime(int t) { this.primeTime = t; sync(); }
    public float getExplosionRadius() { return explosionRadius; }
    public void setExplosionRadius(float radius) { explosionRadius = radius; sync(); }
    public boolean isGunTriggered() { return gunTriggered; }
    public void setGunTriggered(boolean value) { gunTriggered = value; sync(); }
    public void startPrime(int ticks, float radius, boolean fromGun) {
        primed = true;
        primeTime = ticks;
        explosionRadius = radius;
        gunTriggered = fromGun;
        sync();
    }
    public void clearPrime() { init(); }

    public void sync() { VanillaComponents.CREEPER.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putBoolean("primed", primed);
        tag.putInt("primeTime", primeTime);
        tag.putFloat("explosionRadius", explosionRadius);
        tag.putBoolean("gunTriggered", gunTriggered);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        primed = tag.getBoolean("primed");
        primeTime = Math.max(0, tag.getInt("primeTime"));
        float radius = tag.getFloat("explosionRadius");
        explosionRadius = tag.contains("explosionRadius") && Float.isFinite(radius)
                ? Math.max(0.0F, Math.min(6.0F, radius)) : 5.0F;
        gunTriggered = tag.getBoolean("gunTriggered");
    }
}
