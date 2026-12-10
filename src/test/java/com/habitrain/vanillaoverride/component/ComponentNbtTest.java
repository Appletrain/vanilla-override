package com.habitrain.vanillaoverride.component;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComponentNbtTest {
    @Test void missingAndInvalidContractStateFailSafely() {
        var state = new MercenaryComponent(null);
        var tag = new CompoundTag();
        tag.putString("contractState", "REMOVED_ENUM");
        tag.putInt("shieldLayers", 200);
        tag.putInt("retaliateCount", Integer.MAX_VALUE);
        tag.putInt("failStack", -5);
        state.readFromSyncNbt(tag, null);
        assertEquals(MercenaryComponent.ContractState.IDLE, state.getContractState());
        assertEquals(1, state.getShieldLayers());
        assertEquals(0, state.getFailStack());
        assertThrows(UnsupportedOperationException.class,
                () -> state.getCanRetaliate().add(java.util.UUID.randomUUID()));
        state.readFromSyncNbt(new CompoundTag(), null);
        assertEquals(0, state.getShieldLayers());
    }

    @Test void bloodBenefitsDefaultToTrueButExplicitFalseSurvives() {
        var state = new BloodFeudistComponent(null);
        state.readFromSyncNbt(new CompoundTag(), null);
        assertTrue(state.isBenefitsEnabled());
        var tag = new CompoundTag();
        tag.putBoolean("benefitsEnabled", false);
        tag.putInt("progress", 999);
        state.readFromSyncNbt(tag, null);
        assertFalse(state.isBenefitsEnabled());
        assertEquals(5, state.getProgress());
    }

    @Test void delayerAnchorAndDebtFieldsRoundTrip() {
        var tag = new CompoundTag();
        tag.putDouble("anchorX", 1.5);
        tag.putDouble("anchorY", 2);
        tag.putDouble("anchorZ", -3);
        tag.putInt("anchorTicks", 123);
        tag.putInt("tempLifeTicks", 287);
        tag.putBoolean("tempLifeActive", true);
        var state = new DelayerComponent(null);
        state.readFromSyncNbt(tag, null);
        var copy = new CompoundTag();
        state.writeToSyncNbt(copy, null);
        assertEquals(123, copy.getInt("anchorTicks"));
        assertEquals(287, copy.getInt("tempLifeTicks"));
        assertTrue(copy.getBoolean("tempLifeActive"));
        assertEquals(1.5, copy.getDouble("anchorX"));
    }

    @Test void nonFiniteComponentNumbersCannotEnterRuntime() {
        var tag = new CompoundTag();
        tag.putFloat("explosionRadius", Float.NaN);
        var creeper = new CreeperComponent(null);
        creeper.readFromSyncNbt(tag, null);
        assertEquals(5, creeper.getExplosionRadius());
        tag.putDouble("amount", Double.POSITIVE_INFINITY);
        var infection = new InfectionComponent(null);
        infection.readFromSyncNbt(tag, null);
        assertEquals(0, infection.getAmount());
        assertFalse(infection.add(Double.NaN, null));
        assertFalse(infection.add(Double.POSITIVE_INFINITY, null));
        tag.putDouble("anchorX", Double.NaN);
        tag.putDouble("anchorY", 1);
        tag.putDouble("anchorZ", 1);
        tag.putFloat("anchorHealth", Float.NaN);
        var delayer = new DelayerComponent(null);
        delayer.readFromSyncNbt(tag, null);
        assertNull(delayer.getAnchorPosition());
        assertEquals(0, delayer.getAnchorHealth());
    }
}
