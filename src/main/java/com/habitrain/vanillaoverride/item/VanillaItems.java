package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

public final class VanillaItems {
    public static final Item HARMLESS_REVOLVER = register(
            "harmless_revolver",
            new InertRevolverItem(new Item.Properties().stacksTo(1))
    );
    public static final Item EXECUTIONER_PISTOL = register(
            "executioner_pistol",
            new ExecutionerPistolItem(new Item.Properties().durability(1))
    );
    public static final Item FAKE_REVOLVER = register(
            "fake_revolver",
            new InertRevolverItem(new Item.Properties().stacksTo(1))
    );
    public static final Item MERCENARY_CONTRACT = register(
            "mercenary_contract", new MercenaryContractItem(new Item.Properties().stacksTo(1)));
    public static final Item MERCENARY_SHIELD = register(
            "mercenary_shield", new Item(new Item.Properties().stacksTo(1)));
    public static final Item CAMERA_SHEARS = register(
            "camera_shears", new CameraShearsItem(new Item.Properties().durability(3)));
    public static final Item STALKER_DAGGER = register(
            "stalker_dagger", new StalkerDaggerItem(new Item.Properties().stacksTo(1)));
    public static final Item STALKER_DAGGER_OFFHAND = register(
            "stalker_dagger_offhand", new StalkerDaggerItem(new Item.Properties().stacksTo(1)));
    public static final Item BONE_WAND = register(
            "bone_wand", new BoneWandItem(new Item.Properties().durability(5)));
    public static final Item PLAGUE_FOG = register(
            "plague_fog", new PlagueFogItem(new Item.Properties().stacksTo(16)));
    public static final Item UNDEAD_SIGIL = register(
            "undead_sigil", new UndeadSigilItem(new Item.Properties().stacksTo(16)));
    public static final Item INFECTION_AMPLIFIER = register(
            "infection_amplifier", new InfectionAmplifierItem(new Item.Properties().stacksTo(16)));
    public static final Item KILI_SUMMONER = register(
            "kili_summoner",
            new KiliSummonerItem(new Item.Properties().stacksTo(1))
    );
    public static final Item PICKUP_BLOCK = register(
            "pickup_block",
            new PickupBlockItem(new Item.Properties().stacksTo(16))
    );

    private VanillaItems() {}

    private static Item register(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, VanillaOverrideIds.id(path), item);
    }

    public static void register() {
    }
}
