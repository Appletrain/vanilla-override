package com.habitrain.vanillaoverride.net;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C anonymous state broadcast for Red Navy Last Stand music (no role/player identity leaked). */
public record RedNavyMusicPayload(boolean active) implements CustomPacketPayload {
    public static final Type<RedNavyMusicPayload> ID =
            new Type<>(VanillaOverrideIds.id("red_navy_music"));
    public static final StreamCodec<FriendlyByteBuf, RedNavyMusicPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, RedNavyMusicPayload::active,
                    RedNavyMusicPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
