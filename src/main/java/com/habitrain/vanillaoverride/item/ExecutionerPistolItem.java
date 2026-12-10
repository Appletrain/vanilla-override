package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.net.ExecutionerPistolShootPayload;
import io.wifi.starrailexpress.content.item.RevolverItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public final class ExecutionerPistolItem extends RevolverItem {
    public static final String MERCENARY_UUID = "mercenary_uuid";
    public static final String EMPLOYER_UUID = "employer_uuid";
    public static final String EMPLOYER_NAME = "employer_name";
    public static final String TARGET_UUID = "target_uuid";
    public static final String CONTRACT_TOKEN = "contract_token";
    private static java.util.function.Consumer<Player> clientFire = player -> {};

    /** Installed only by the physical client initializer; common bytecode has no client references. */
    public static void installClientFire(java.util.function.Consumer<Player> handler) { clientFire = handler; }

    public ExecutionerPistolItem(Item.Properties properties) {
        super(properties);
    }

    public static ItemStack create(UUID mercenary, UUID employer, String employerName, UUID target) {
        ItemStack stack = VanillaItems.EXECUTIONER_PISTOL.getDefaultInstance();
        CompoundTag tag = new CompoundTag();
        tag.putUUID(MERCENARY_UUID, mercenary);
        if (employer != null) {
            tag.putUUID(EMPLOYER_UUID, employer);
        }
        tag.putString(EMPLOYER_NAME, employerName == null ? "" : employerName);
        tag.putUUID(TARGET_UUID, target);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static UUID getUuid(ItemStack stack, String key) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.hasUUID(key)) {
            return null;
        }
        return tag.getUUID(key);
    }

    public static String getString(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getString(key);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.OFF_HAND || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            clientFire.accept(player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        String employer = getString(stack, EMPLOYER_NAME);
        if (!employer.isBlank()) {
            tooltip.add(Component.translatable(
                    "tooltip.vanilla_override.executioner_pistol.employer",
                    employer
            ).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(
                "tooltip.vanilla_override.executioner_pistol.targets"
        ).withStyle(ChatFormatting.DARK_RED));
    }
}
