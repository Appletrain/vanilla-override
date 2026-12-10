package com.habitrain.vanillaoverride.net;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ExecutionerPistolShootPayload(int targetEntityId) implements CustomPacketPayload {
    public static final Type<ExecutionerPistolShootPayload> ID =
            new Type<>(VanillaOverrideIds.id("executioner_pistol_shoot"));
    public static final StreamCodec<FriendlyByteBuf, ExecutionerPistolShootPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT,
                    ExecutionerPistolShootPayload::targetEntityId,
                    ExecutionerPistolShootPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
