package com.habitrain.vanillaoverride.component;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import io.wifi.starrailexpress.api.SparseRoleSlotKey;

/** All round state shares the SRE role-data host and its sync lifecycle. */
public final class VanillaComponents {
    private VanillaComponents() {}
    public static void register() {} // Force registration of the factories before the first client snapshot.
    public static final SparseRoleSlotKey<DelayerComponent> DELAYER =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("delayer"), DelayerComponent.class, DelayerComponent::new);
    public static final SparseRoleSlotKey<MercenaryComponent> MERCENARY =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("mercenary"), MercenaryComponent.class, MercenaryComponent::new);
    public static final SparseRoleSlotKey<CreeperComponent> CREEPER =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("creeper"), CreeperComponent.class, CreeperComponent::new);
    public static final SparseRoleSlotKey<UndeadLordComponent> UNDEAD_LORD =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("undead_lord"), UndeadLordComponent.class, UndeadLordComponent::new);
    public static final SparseRoleSlotKey<BloodFeudistComponent> BLOOD_FEUDIST =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("blood_feudist"), BloodFeudistComponent.class, BloodFeudistComponent::new);
    public static final SparseRoleSlotKey<InfectionComponent> INFECTION =
            SparseRoleSlotKey.getOrCreate(VanillaOverrideIds.id("infection"), InfectionComponent.class, InfectionComponent::new);
}
