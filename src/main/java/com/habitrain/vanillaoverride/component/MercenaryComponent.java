package com.habitrain.vanillaoverride.component;

import io.wifi.starrailexpress.api.RoleComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MercenaryComponent implements RoleComponent {
    public enum ContractState { IDLE, CONTRACT_HELD, TASK_ACTIVE }

    private final Player player;
    private ContractState contractState = ContractState.IDLE;
    @Nullable private UUID contractedTarget;
    @Nullable private UUID employer;
    private boolean isEmployed;
    private int failStack;
    @Nullable private UUID observedContractTarget;
    @Nullable private UUID observedEmployer;
    private boolean pistolIssued;
    @Nullable private UUID pistolToken;
    @Nullable public UUID getPistolToken() { return pistolToken; }
    public void setPistolToken(@Nullable UUID value) { pistolToken = value; sync(); }
    private int contractCooldownTicks;
    private int shieldLayers;
    private final Set<UUID> canRetaliate = new HashSet<>();

    public MercenaryComponent(Player player) { this.player = player; }

    @Override public Player getPlayer() { return player; }
    @Override public void init() {
        contractState = ContractState.IDLE;
        contractedTarget = null;
        employer = null;
        isEmployed = false;
        failStack = 0;
        observedContractTarget = null;
        observedEmployer = null;
        pistolIssued = false;
        pistolToken = null;
        contractCooldownTicks = 0;
        shieldLayers = 0;
        canRetaliate.clear();
        sync();
    }
    @Override public void clear() { init(); }

    public ContractState getContractState() { return contractState; }
    public void setContractState(ContractState s) { this.contractState = s; sync(); }
    @Nullable public UUID getContractedTarget() { return contractedTarget; }
    public void setContractedTarget(@Nullable UUID u) { this.contractedTarget = u; sync(); }
    @Nullable public UUID getEmployer() { return employer; }
    public void setEmployer(@Nullable UUID u) { this.employer = u; sync(); }
    public boolean isEmployed() { return isEmployed; }
    public void setEmployed(boolean v) { this.isEmployed = v; sync(); }
    public int getFailStack() { return failStack; }
    public void resetFailures() { failStack = 0; sync(); }
    public void addFailStack() { this.failStack = Math.min(255, failStack + 1); sync(); }
    public Set<UUID> getCanRetaliate() { return java.util.Collections.unmodifiableSet(canRetaliate); }
    public void addRetaliate(UUID u) { canRetaliate.add(u); sync(); }
    public void removeRetaliate(UUID u) { if (canRetaliate.remove(u)) sync(); }
    public void clearRetaliate() { canRetaliate.clear(); sync(); }
    @Nullable public UUID getObservedContractTarget() { return observedContractTarget; }
    @Nullable public UUID getObservedEmployer() { return observedEmployer; }
    public boolean isPistolIssued() { return pistolIssued; }
    public void observeContract(@Nullable UUID target, @Nullable UUID employer) {
        if (!java.util.Objects.equals(observedContractTarget, target)
                || !java.util.Objects.equals(observedEmployer, employer)) {
            observedContractTarget = target;
            observedEmployer = employer;
            pistolIssued = false;
            canRetaliate.clear();
            sync();
        }
    }
    public void markPistolIssued() { pistolIssued = true; sync(); }
    public void clearObservedContract() {
        observedContractTarget = null;
        observedEmployer = null;
        pistolIssued = false;
        sync();
    }
    public int getContractCooldownTicks() { return contractCooldownTicks; }
    public void setContractCooldownTicks(int ticks) { contractCooldownTicks = Math.max(0, ticks); sync(); }
    public void tickContractCooldown() { if (contractCooldownTicks > 0) contractCooldownTicks--; }
    public int getShieldLayers() { return shieldLayers; }
    public boolean buyShieldLayer() {
        if (shieldLayers >= 1 || contractState == ContractState.TASK_ACTIVE) return false;
        shieldLayers = 1;
        sync();
        return true;
    }
    public boolean consumeShieldLayer() {
        if (shieldLayers <= 0) return false;
        shieldLayers--;
        sync();
        return true;
    }
    public void clearShieldLayers() { shieldLayers = 0; sync(); }

    public void sync() { VanillaComponents.MERCENARY.sync(player); }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putString("contractState", contractState.name());
        if (contractedTarget != null) tag.putUUID("contractedTarget", contractedTarget);
        if (employer != null) tag.putUUID("employer", employer);
        tag.putBoolean("isEmployed", isEmployed);
        tag.putInt("failStack", failStack);
        if (observedContractTarget != null) tag.putUUID("observedContractTarget", observedContractTarget);
        if (observedEmployer != null) tag.putUUID("observedEmployer", observedEmployer);
        tag.putBoolean("pistolIssued", pistolIssued);
        if (pistolToken != null) tag.putUUID("pistolToken", pistolToken);
        tag.putInt("contractCooldownTicks", contractCooldownTicks);
        tag.putInt("shieldLayers", shieldLayers);
        tag.putInt("retaliateCount", canRetaliate.size());
        int i = 0;
        for (UUID u : canRetaliate) tag.putUUID("retaliate_" + i++, u);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        try {
            contractState = ContractState.valueOf(tag.getString("contractState"));
        } catch (IllegalArgumentException ignored) {
            contractState = ContractState.IDLE;
        }
        contractedTarget = tag.hasUUID("contractedTarget") ? tag.getUUID("contractedTarget") : null;
        employer = tag.hasUUID("employer") ? tag.getUUID("employer") : null;
        isEmployed = tag.getBoolean("isEmployed");
        failStack = Math.max(0, Math.min(255, tag.getInt("failStack")));
        observedContractTarget = tag.hasUUID("observedContractTarget")
                ? tag.getUUID("observedContractTarget") : null;
        observedEmployer = tag.hasUUID("observedEmployer")
                ? tag.getUUID("observedEmployer") : null;
        pistolIssued = tag.getBoolean("pistolIssued");
        pistolToken = tag.hasUUID("pistolToken") ? tag.getUUID("pistolToken") : null;
        contractCooldownTicks = Math.max(0, tag.getInt("contractCooldownTicks"));
        shieldLayers = Math.max(0, Math.min(1, tag.getInt("shieldLayers")));
        canRetaliate.clear();
        int count = Math.max(0, Math.min(64, tag.getInt("retaliateCount")));
        for (int i = 0; i < count; i++) {
            if (tag.hasUUID("retaliate_" + i)) canRetaliate.add(tag.getUUID("retaliate_" + i));
        }
    }
}
