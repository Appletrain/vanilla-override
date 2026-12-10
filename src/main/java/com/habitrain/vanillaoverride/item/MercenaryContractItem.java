package com.habitrain.vanillaoverride.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Local contract data. It never references the upstream mercenary component. */
public final class MercenaryContractItem extends Item {
    public static final String EMPLOYER = "employer";
    public static final String EMPLOYER_NAME = "employer_name";
    public static final String TARGET = "target";
    public static final String TARGET_NAME = "target_name";

    public MercenaryContractItem(Properties properties) { super(properties); }

    @Override
    public @NotNull Component getName(ItemStack stack) {
        return Component.translatable(
                isSigned(stack)
                        ? "item.vanilla_override.signed_contract"
                        : "item.vanilla_override.blank_contract"
        );
    }

    public static boolean isSigned(ItemStack stack) { return getUuid(stack, EMPLOYER) != null && getUuid(stack, TARGET) != null; }
    public static void sign(ItemStack stack, UUID employer, String employerName, UUID target, String targetName) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(EMPLOYER, employer);
        tag.putString(EMPLOYER_NAME, employerName);
        tag.putUUID(TARGET, target);
        tag.putString(TARGET_NAME, targetName);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
    @Nullable public static UUID getUuid(ItemStack stack, String key) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID(key) ? tag.getUUID(key) : null;
    }
    public static String getString(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(key);
    }
}
