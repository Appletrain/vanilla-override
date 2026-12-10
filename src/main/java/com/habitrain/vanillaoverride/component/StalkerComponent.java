package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class StalkerComponent implements RoleComponent {
    private final Player player;
    private int phase = 1;
    private int observation;
    private int observationCooldownTicks;
    private int daggerKills;
    private int phase3Timer;
    private boolean immunityUsed;
    private boolean psychoModeActive; // 疯魔模式状态
    private int psychoModeTimer; // 疯魔模式剩余时间（ticks）

    private static final int PHASE_1_ENERGY_NEED = 100;
    private static final int PHASE_2_KILL_NEED = 3;
    private static final int PHASE_3_TIME = 60 * 20; // 60 seconds then regress
    private static final int DASH_COOLDOWN = 40; // 2秒 (40 ticks)
    private static final int PSYCHO_DASH_COOLDOWN = 30; // 1.5秒 (30 ticks)
    private static final int PSYCHO_MODE_DURATION = 30 * 20; // 30秒

    public StalkerComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() {
        phase = 1; observation = 0; observationCooldownTicks = 0;
        daggerKills = 0; phase3Timer = 0; immunityUsed = false;
        psychoModeActive = false;
        psychoModeTimer = 0;
        sync();
    }
    @Override public void clear() { init(); }

    public int getPhase() { return phase; }
    public void setPhase(int p) { this.phase = p; sync(); }
    public int getObservation() { return observation; }
    public void addObservation(int amount) { observation = Math.min(PHASE_1_ENERGY_NEED, observation + amount); sync(); }
    public void resetObservation() { observation = 0; sync(); }
    public int getObservationCooldownTicks() { return observationCooldownTicks; }
    public void setObservationCooldownTicks(int ticks) { observationCooldownTicks = Math.max(0, ticks); }
    public int getDaggerKills() { return daggerKills; }
    public void addDaggerKill() { daggerKills++; sync(); }
    public int getPhase3Timer() { return phase3Timer; }
    public void setPhase3Timer(int t) { this.phase3Timer = t; sync(); }
    public boolean isImmunityUsed() { return immunityUsed; }
    public void setImmunityUsed(boolean v) { this.immunityUsed = v; sync(); }
    public int getEnergyNeeded() { return PHASE_1_ENERGY_NEED; }
    public int getKillNeeded() { return PHASE_2_KILL_NEED; }
    public int getDashCooldown() { 
        return psychoModeActive ? PSYCHO_DASH_COOLDOWN : DASH_COOLDOWN; 
    }
    
    // 疯魔模式相关方法
    public boolean isPsychoModeActive() { return psychoModeActive; }
    public void setPsychoModeActive(boolean active) { 
        this.psychoModeActive = active; 
        if (active) {
            psychoModeTimer = PSYCHO_MODE_DURATION; // 设置30秒倒计时
        } else {
            psychoModeTimer = 0;
        }
        sync(); 
    }
    
    public int getPsychoModeTimer() { return psychoModeTimer; }
    
    // 获取刀冷却减半后的值（疯魔模式下减半）
    public int getHalvedCooldown(int originalCooldown) {
        return psychoModeActive ? originalCooldown / 2 : originalCooldown;
    }

    public void tick() {
        if (observationCooldownTicks > 0) observationCooldownTicks--;
        // 移除三阶段退化逻辑：潜行者进入三阶段后不会自动退回二阶段
        // if (phase == 3 && phase3Timer > 0) {
        //     phase3Timer--;
        //     if (phase3Timer <= 0) {
        //         phase = 2;
        //         sync();
        //     }
        // }
        
        // 处理疯魔模式倒计时
        if (psychoModeActive && psychoModeTimer > 0) {
            psychoModeTimer--;
            if (psychoModeTimer <= 0) {
                psychoModeActive = false;
                sync();
            }
        }
    }

    public void sync() { VanillaComponents.STALKER.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putInt("phase", phase);
        tag.putInt("observation", observation);
        tag.putInt("observationCooldownTicks", observationCooldownTicks);
        tag.putInt("daggerKills", daggerKills);
        tag.putInt("phase3Timer", phase3Timer);
        tag.putBoolean("immunityUsed", immunityUsed);
        tag.putBoolean("psychoModeActive", psychoModeActive);
        tag.putInt("psychoModeTimer", psychoModeTimer);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        phase = Math.max(1, Math.min(3, tag.getInt("phase")));
        observation = Math.max(0, Math.min(PHASE_1_ENERGY_NEED, tag.getInt("observation")));
        observationCooldownTicks = Math.max(0, tag.getInt("observationCooldownTicks"));
        daggerKills = Math.max(0, tag.getInt("daggerKills"));
        phase3Timer = Math.max(0, tag.getInt("phase3Timer"));
        immunityUsed = tag.getBoolean("immunityUsed");
        psychoModeActive = tag.getBoolean("psychoModeActive");
        psychoModeTimer = Math.max(0, tag.getInt("psychoModeTimer"));
    }
}
