package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class DelayerComponent implements RoleComponent {
    private final Player player;
    @Nullable private UUID markedTarget;
    private boolean hasUsedTimeExtend;
    private boolean tempLifeActive;
    private int tempLifeTicks;
    private boolean forceEndingTempLife;
    private int anchorTicks;
    private int rewindStunTicks;
    @Nullable private Vec3 anchorPosition;
    private int anchorBalance;
    private float anchorHealth;
    private java.util.List<MobEffectInstance> anchorEffects = java.util.List.of();

    public DelayerComponent(Player player) {
        this.player = player;
    }

    @Override
    public Player getPlayer() { return player; }

    @Override
    public void init() {
        markedTarget = null;
        hasUsedTimeExtend = false;
        tempLifeActive = false;
        tempLifeTicks = 0;
        forceEndingTempLife = false;
        clearAnchor();
        sync();
    }

    @Override
    public void clear() { init(); }

    @Nullable public UUID getMarkedTarget() { return markedTarget; }
    public void setMarkedTarget(@Nullable UUID target) { this.markedTarget = target; sync(); }
    public boolean hasUsedTimeExtend() { return hasUsedTimeExtend; }
    public void setHasUsedTimeExtend(boolean v) { this.hasUsedTimeExtend = v; sync(); }
    public boolean isTempLifeActive() { return tempLifeActive; }
    public void setTempLifeActive(boolean v) { this.tempLifeActive = v; sync(); }
    public int getTempLifeTicks() { return tempLifeTicks; }
    public void startTempLife(int ticks) {
        this.tempLifeActive = true;
        this.tempLifeTicks = ticks;
        sync();
    }
    public int tickTempLife() {
        if (tempLifeTicks > 0) {
            tempLifeTicks--;
        }
        return tempLifeTicks;
    }
    public void stopTempLife() {
        tempLifeActive = false;
        tempLifeTicks = 0;
        sync();
    }
    public boolean isForceEndingTempLife() { return forceEndingTempLife; }
    public void setForceEndingTempLife(boolean value) { forceEndingTempLife = value; sync(); }
    public boolean hasAnchor() { return anchorPosition != null && anchorTicks > 0; }
    public int getAnchorTicks() { return anchorTicks; }
    public void startAnchor(Vec3 position, int balance, float health, java.util.List<MobEffectInstance> effects) {
        anchorPosition = position;
        anchorBalance = balance;
        anchorHealth = health;
        anchorEffects = effects.stream().map(MobEffectInstance::new).toList();
        anchorTicks = 20 * 20;
        sync();
    }
    public int tickAnchor() { return anchorTicks > 0 ? --anchorTicks : 0; }
    public int getRewindStunTicks() { return rewindStunTicks; }
    public void setRewindStunTicks(int ticks) { rewindStunTicks = Math.max(0, ticks); sync(); }
    public void tickRewindStun() { if (rewindStunTicks > 0) rewindStunTicks--; }
    @Nullable public Vec3 getAnchorPosition() { return anchorPosition; }
    public int getAnchorBalance() { return anchorBalance; }
    public float getAnchorHealth() { return anchorHealth; }
    public java.util.List<MobEffectInstance> getAnchorEffects() { return anchorEffects; }
    public void clearAnchor() {
        anchorTicks = 0;
        rewindStunTicks = 0;
        anchorPosition = null;
        anchorBalance = 0;
        anchorHealth = 0;
        anchorEffects = java.util.List.of();
    }

    public void sync() {
        VanillaComponents.DELAYER.sync(player);
    }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        if (markedTarget != null) tag.putUUID("markedTarget", markedTarget);
        tag.putBoolean("hasUsedTimeExtend", hasUsedTimeExtend);
        tag.putBoolean("tempLifeActive", tempLifeActive);
        tag.putInt("tempLifeTicks", tempLifeTicks);
        tag.putBoolean("forceEndingTempLife", forceEndingTempLife);
        tag.putInt("anchorTicks", anchorTicks);
        tag.putInt("rewindStunTicks", rewindStunTicks);
        if (anchorPosition != null) {
            tag.putDouble("anchorX", anchorPosition.x);
            tag.putDouble("anchorY", anchorPosition.y);
            tag.putDouble("anchorZ", anchorPosition.z);
            tag.putInt("anchorBalance", anchorBalance);
            tag.putFloat("anchorHealth", anchorHealth);
        }
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        markedTarget = tag.hasUUID("markedTarget") ? tag.getUUID("markedTarget") : null;
        hasUsedTimeExtend = tag.getBoolean("hasUsedTimeExtend");
        tempLifeActive = tag.getBoolean("tempLifeActive");
        tempLifeTicks = Math.max(0, tag.getInt("tempLifeTicks"));
        forceEndingTempLife = tag.getBoolean("forceEndingTempLife");
        anchorTicks = Math.max(0, tag.getInt("anchorTicks"));
        rewindStunTicks = Math.max(0, tag.getInt("rewindStunTicks"));
        if (tag.contains("anchorX") && tag.contains("anchorY") && tag.contains("anchorZ")
                && Double.isFinite(tag.getDouble("anchorX")) && Double.isFinite(tag.getDouble("anchorY"))
                && Double.isFinite(tag.getDouble("anchorZ"))) {
            anchorPosition = new Vec3(tag.getDouble("anchorX"), tag.getDouble("anchorY"), tag.getDouble("anchorZ"));
            anchorBalance = tag.getInt("anchorBalance");
            float health = tag.getFloat("anchorHealth");
            anchorHealth = Float.isFinite(health) ? Math.max(0.0F, health) : 0.0F;
        } else {
            anchorPosition = null;
            anchorBalance = 0;
            anchorHealth = 0.0F;
            anchorTicks = 0;
        }
        anchorEffects = java.util.List.of();
    }
}
