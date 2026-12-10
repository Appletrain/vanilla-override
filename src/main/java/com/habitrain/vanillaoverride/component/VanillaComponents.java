package com.habitrain.vanillaoverride.component;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.world.entity.player.Player;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;

public final class VanillaComponents implements EntityComponentInitializer {
    public static final ComponentKey<DelayerComponent> DELAYER =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("delayer"), DelayerComponent.class);
    public static final ComponentKey<MercenaryComponent> MERCENARY =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("mercenary"), MercenaryComponent.class);
    public static final ComponentKey<CreeperComponent> CREEPER =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("creeper"), CreeperComponent.class);
    public static final ComponentKey<UndeadLordComponent> UNDEAD_LORD =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("undead_lord"), UndeadLordComponent.class);
    public static final ComponentKey<BloodFeudistComponent> BLOOD_FEUDIST =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("blood_feudist"), BloodFeudistComponent.class);
    public static final ComponentKey<InfectionComponent> INFECTION =
            ComponentRegistry.getOrCreate(VanillaOverrideIds.id("infection"), InfectionComponent.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.beginRegistration(Player.class, DELAYER)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(DelayerComponent::new);
        registry.beginRegistration(Player.class, MERCENARY)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(MercenaryComponent::new);
        registry.beginRegistration(Player.class, CREEPER)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(CreeperComponent::new);
        registry.beginRegistration(Player.class, UNDEAD_LORD)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(UndeadLordComponent::new);
        registry.beginRegistration(Player.class, BLOOD_FEUDIST)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(BloodFeudistComponent::new);
        registry.beginRegistration(Player.class, INFECTION)
                .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
                .end(InfectionComponent::new);
    }
}
