package com.habitrain.vanillaoverride.net;

import com.habitrain.vanillaoverride.VanillaOverrideIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Custom packet for stalker dash (Q key)
 * This triggers the original phase 3 dash logic but via Q key instead of right-click
 */
public record StalkerDashPayload() implements CustomPacketPayload {
    public static final Type<StalkerDashPayload> ID = new Type<>(VanillaOverrideIds.id("stalker_dash"));
    public static final StalkerDashPayload INSTANCE = new StalkerDashPayload();
    public static final StreamCodec<FriendlyByteBuf, StalkerDashPayload> CODEC = StreamCodec.unit(INSTANCE);
    
    @Override 
    public Type<? extends CustomPacketPayload> type() { 
        return ID; 
    }
}