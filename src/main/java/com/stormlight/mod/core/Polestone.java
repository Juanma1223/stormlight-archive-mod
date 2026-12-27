package com.stormlight.mod.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The Ten Polestones of Roshar (The Way of Kings / Words of Radiance).
 */
public enum Polestone implements StringRepresentable {
    DIAMOND("diamond", "Diamond", 0xDDF4FF, 0x7A8B94, 1.35f),
    GARNET("garnet", "Garnet", 0x9E1B32, 0x4D1722, 1.05f),
    RUBY("ruby", "Ruby", 0xE62238, 0x6B1822, 1.00f),
    SAPPHIRE("sapphire", "Sapphire", 0x1F6BFF, 0x1A346B, 0.90f),
    EMERALD("emerald", "Emerald", 0x1CC95B, 0x175C31, 0.80f),
    HELIODOR("heliodor", "Heliodor", 0xF5D742, 0x756621, 1.00f),
    TOPAZ("topaz", "Topaz", 0xF29422, 0x734717, 0.95f),
    ZIRCON("zircon", "Zircon", 0x35D4E8, 0x1F5E66, 0.95f),
    AMETHYST("amethyst", "Amethyst", 0xA242F5, 0x4D2373, 0.95f),
    SMOKESTONE("smokestone", "Smokestone", 0x7C6A82, 0x3B343E, 1.10f);

    public static final Codec<Polestone> CODEC = StringRepresentable.fromEnum(Polestone::values);
    public static final StreamCodec<ByteBuf, Polestone> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    private final String id;
    private final String displayName;
    private final int infusedColor;
    private final int dunColor;
    private final float leakRateMultiplier;

    Polestone(String id, String displayName, int infusedColor, int dunColor, float leakRateMultiplier) {
        this.id = id;
        this.displayName = displayName;
        this.infusedColor = infusedColor;
        this.dunColor = dunColor;
        this.leakRateMultiplier = leakRateMultiplier;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getInfusedColor() {
        return infusedColor;
    }

    public int getDunColor() {
        return dunColor;
    }

    public float getLeakRateMultiplier() {
        return leakRateMultiplier;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public static Polestone byId(String id) {
        if (id == null) return DIAMOND;
        String lower = id.toLowerCase(Locale.ROOT);
        for (Polestone p : values()) {
            if (p.id.equals(lower)) return p;
        }
        return DIAMOND;
    }
}
