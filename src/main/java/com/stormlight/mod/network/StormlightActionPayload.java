package com.stormlight.mod.network;

import com.stormlight.mod.StormlightMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client-to-server player action packet for Stormlight keybinds.
 */
public record StormlightActionPayload(int actionId, boolean sneaking) implements CustomPacketPayload {
    public static final int ACTION_DRAW_STORMLIGHT = 0;
    public static final int ACTION_CYCLE_SURGE = 1;
    public static final int ACTION_CAST_SURGE = 2;
    public static final int ACTION_TOGGLE_SHARDBLADE = 3;
    public static final int ACTION_SHIFT_LIVING_BLADE = 4;
    public static final int ACTION_OATH_STATUS = 5;

    public static final Type<StormlightActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "stormlight_action"));

    public static final StreamCodec<ByteBuf, StormlightActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, StormlightActionPayload::actionId,
            ByteBufCodecs.BOOL, StormlightActionPayload::sneaking,
            StormlightActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
