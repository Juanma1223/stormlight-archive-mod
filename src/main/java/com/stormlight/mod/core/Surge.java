package com.stormlight.mod.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * The six Surges wielded by Windrunners, Lightweavers, Edgedancers, and Jezrien's Honorblade in Books 1-2.
 */
public enum Surge implements StringRepresentable {
    GRAVITATION("gravitation", "Gravitation", "Basic & Reverse Lashings", 0x4EC5FF, 35.0f),
    ADHESION("adhesion", "Adhesion", "Full Lashing & Binding", 0x80E5FF, 30.0f),
    ILLUMINATION("illumination", "Illumination", "Lightweaving & Illusion Decoys", 0xFF6B8B, 40.0f),
    TRANSFORMATION("transformation", "Transformation", "Soulcasting Matter", 0xD94862, 55.0f),
    ABRASION("abrasion", "Abrasion", "Frictionless Glide", 0x55F29E, 10.0f),
    PROGRESSION("progression", "Progression", "Regrowth & Living Growth", 0x8CFF66, 40.0f);

    public static final Codec<Surge> CODEC = StringRepresentable.fromEnum(Surge::values);
    public static final StreamCodec<ByteBuf, Surge> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    private final String id;
    private final String displayName;
    private final String description;
    private final int color;
    private final float baseCost;

    Surge(String id, String displayName, String description, int color, float baseCost) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.color = color;
        this.baseCost = baseCost;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getColor() {
        return color;
    }

    public float getBaseCost() {
        return baseCost;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
