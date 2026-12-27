package com.stormlight.mod.network;

import com.stormlight.mod.StormlightMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Syncs current Overworld Highstorm phase & intensity to clients for HUD and wind/mist effects.
 * phase: 0 = CALM, 1 = APPROACHING, 2 = ACTIVE, 3 = RECEDING
 */
public record SyncHighstormPayload(int phase, float intensity, int ticksRemaining) implements CustomPacketPayload {
    public static final Type<SyncHighstormPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "sync_highstorm"));

    public static final StreamCodec<ByteBuf, SyncHighstormPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SyncHighstormPayload::phase,
            ByteBufCodecs.FLOAT, SyncHighstormPayload::intensity,
            ByteBufCodecs.INT, SyncHighstormPayload::ticksRemaining,
            SyncHighstormPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
