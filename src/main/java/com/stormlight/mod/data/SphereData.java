package com.stormlight.mod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.SphereDenomination;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Component data stored on every Rosharan Sphere item (Chip, Mark, Broam).
 */
public record SphereData(Polestone polestone, float stormlight) {
    public static final Codec<SphereData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Polestone.CODEC.optionalFieldOf("polestone", Polestone.DIAMOND).forGetter(SphereData::polestone),
            Codec.FLOAT.optionalFieldOf("stormlight", 0.0f).forGetter(SphereData::stormlight)
    ).apply(instance, SphereData::new));

    public static final StreamCodec<ByteBuf, SphereData> STREAM_CODEC = StreamCodec.composite(
            Polestone.STREAM_CODEC, SphereData::polestone,
            ByteBufCodecs.FLOAT, SphereData::stormlight,
            SphereData::new
    );

    public static SphereData dun(Polestone polestone) {
        return new SphereData(polestone, 0.0f);
    }

    public static SphereData infused(Polestone polestone, SphereDenomination denomination) {
        return new SphereData(polestone, denomination.getMaxStormlight());
    }

    public boolean isInfused() {
        return stormlight > 0.5f;
    }

    public float getFillRatio(SphereDenomination denomination) {
        return Math.max(0.0f, Math.min(1.0f, stormlight / denomination.getMaxStormlight()));
    }

    public SphereData withStormlight(float newAmount, SphereDenomination denomination) {
        float clamped = Math.max(0.0f, Math.min(denomination.getMaxStormlight(), newAmount));
        return new SphereData(this.polestone, clamped);
    }
}
