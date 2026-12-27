package com.stormlight.mod.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.List;

/**
 * Radiant Orders featured across The Way of Kings and Words of Radiance.
 */
public enum RadiantOrder implements StringRepresentable {
    NONE("none", "Unbonded", "None", 0x99B7C7, List.of(), null),
    WINDRUNNER("windrunner", "Windrunner", "Honorspren", 0x3BA4FF,
            List.of(Surge.GRAVITATION, Surge.ADHESION), ShardbladeType.SYLBLADE),
    LIGHTWEAVER("lightweaver", "Lightweaver", "Cryptic", 0xC43B5C,
            List.of(Surge.ILLUMINATION, Surge.TRANSFORMATION), ShardbladeType.PATTERNBLADE),
    EDGEDANCER("edgedancer", "Edgedancer", "Cultivationspren", 0x3BD67C,
            List.of(Surge.ABRASION, Surge.PROGRESSION), ShardbladeType.WYNDLEBLADE);

    public static final Codec<RadiantOrder> CODEC = StringRepresentable.fromEnum(RadiantOrder::values);
    public static final StreamCodec<ByteBuf, RadiantOrder> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    private final String id;
    private final String displayName;
    private final String sprenName;
    private final int color;
    private final List<Surge> surges;
    private final ShardbladeType livingBlade;

    RadiantOrder(String id, String displayName, String sprenName, int color,
                 List<Surge> surges, ShardbladeType livingBlade) {
        this.id = id;
        this.displayName = displayName;
        this.sprenName = sprenName;
        this.color = color;
        this.surges = surges;
        this.livingBlade = livingBlade;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSprenName() {
        return sprenName;
    }

    public int getColor() {
        return color;
    }

    public List<Surge> getSurges() {
        return surges;
    }

    public ShardbladeType getLivingBlade() {
        return livingBlade;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public static RadiantOrder byId(String id) {
        if (id == null) return NONE;
        for (RadiantOrder order : values()) {
            if (order.id.equalsIgnoreCase(id)) return order;
        }
        return NONE;
    }
}
