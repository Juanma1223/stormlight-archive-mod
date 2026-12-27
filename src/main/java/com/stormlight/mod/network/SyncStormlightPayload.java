package com.stormlight.mod.network;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.data.StormlightData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncStormlightPayload(StormlightData data) implements CustomPacketPayload {
    public static final Type<SyncStormlightPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "sync_stormlight"));

    public static final StreamCodec<ByteBuf, SyncStormlightPayload> STREAM_CODEC = StreamCodec.composite(
            StormlightData.STREAM_CODEC, SyncStormlightPayload::data,
            SyncStormlightPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
