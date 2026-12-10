package com.habitrain.vanillaoverride.item;

import net.minecraft.network.chat.Component;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public final class KiliSummonerItem extends Item {
    public static final String KILI_TAG = "vanilla_override.kili";
    private static final double KILI_SPEED = 0.35D;

    public KiliSummonerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            @NotNull Level level,
            @NotNull Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                || !VanillaRoleService.canSummonOldMan(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }

        Horse horse = EntityType.HORSE.create(serverLevel);
        if (horse == null) {
            return InteractionResultHolder.fail(stack);
        }

        horse.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        horse.setCustomName(Component.translatable("entity.vanilla_override.kili"));
        horse.setCustomNameVisible(true);
        horse.setPersistenceRequired();
        horse.setTamed(true);
        horse.setOwnerUUID(player.getUUID());
        horse.equipSaddle(Items.SADDLE.getDefaultInstance(), SoundSource.NEUTRAL);
        horse.addTag(KILI_TAG);
        var moveAttr = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveAttr != null) moveAttr.setBaseValue(KILI_SPEED);
        var jumpAttr = horse.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) jumpAttr.setBaseValue(0.8D);
        com.habitrain.vanillaoverride.event.OldManMounts.prepare(horse);
        if (!serverLevel.addFreshEntity(horse)) {
            return InteractionResultHolder.fail(stack);
        }

        com.habitrain.vanillaoverride.event.OldManMounts.track(horse);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.success(stack);
    }
}
