package com.stormlight.mod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Component data stored on Shardplate armor pieces (integrity, Stormlight charge, cracked state).
 */
public record ShardplateData(float integrity, float maxIntegrity, float stormlightCharge) {
    public static final float DEFAULT_MAX_INTEGRITY = 100.0f;
    public static final float DEFAULT_MAX_CHARGE = 500.0f;

    public static final ShardplateData FULL = new ShardplateData(DEFAULT_MAX_INTEGRITY, DEFAULT_MAX_INTEGRITY, DEFAULT_MAX_CHARGE);

    public static final Codec<ShardplateData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("integrity", DEFAULT_MAX_INTEGRITY).forGetter(ShardplateData::integrity),
            Codec.FLOAT.optionalFieldOf("max_integrity", DEFAULT_MAX_INTEGRITY).forGetter(ShardplateData::maxIntegrity),
            Codec.FLOAT.optionalFieldOf("stormlight_charge", DEFAULT_MAX_CHARGE).forGetter(ShardplateData::stormlightCharge)
    ).apply(instance, ShardplateData::new));

    public static final StreamCodec<ByteBuf, ShardplateData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ShardplateData::integrity,
            ByteBufCodecs.FLOAT, ShardplateData::maxIntegrity,
            ByteBufCodecs.FLOAT, ShardplateData::stormlightCharge,
            ShardplateData::new
    );

    public boolean isCracked() {
        return integrity < maxIntegrity * 0.5f && integrity > 0.0f;
    }

    public boolean isShattered() {
        return integrity <= 0.0f;
    }

    public boolean isPowered() {
        return !isShattered() && stormlightCharge > 1.0f;
    }

    public float integrityRatio() {
        return maxIntegrity <= 0 ? 0.0f : Math.max(0.0f, Math.min(1.0f, integrity / maxIntegrity));
    }

    public ShardplateData damage(float amount) {
        return new ShardplateData(Math.max(0.0f, integrity - amount), maxIntegrity, Math.max(0.0f, stormlightCharge - amount * 1.5f));
    }

    public ShardplateData regrow(float integrityGain, float chargeGain) {
        return new ShardplateData(
                Math.min(maxIntegrity, integrity + integrityGain),
                maxIntegrity,
                Math.min(DEFAULT_MAX_CHARGE, stormlightCharge + chargeGain)
        );
    }

    public ShardplateData consumeCharge(float amount) {
        return new ShardplateData(integrity, maxIntegrity, Math.max(0.0f, stormlightCharge - amount));
    }
}
