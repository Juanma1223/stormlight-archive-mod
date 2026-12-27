package com.stormlight.mod.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Rosharan sphere denominations: Chip (1x), Mark (5x), Broam (20x).
 */
public enum SphereDenomination implements StringRepresentable {
    CHIP("chip", "Chip", 100.0f),
    MARK("mark", "Mark", 500.0f),
    BROAM("broam", "Broam", 2000.0f);

    public static final Codec<SphereDenomination> CODEC = StringRepresentable.fromEnum(SphereDenomination::values);
    public static final StreamCodec<ByteBuf, SphereDenomination> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    private final String id;
    private final String displayName;
    private final float maxStormlight;

    SphereDenomination(String id, String displayName, float maxStormlight) {
        this.id = id;
        this.displayName = displayName;
        this.maxStormlight = maxStormlight;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getMaxStormlight() {
        return maxStormlight;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
