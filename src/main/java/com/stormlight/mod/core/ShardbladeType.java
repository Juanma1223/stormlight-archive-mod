package com.stormlight.mod.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Distinct 3D Shardblade, Living Radiant Blade, and Honorblade archetypes from Books 1-2.
 */
public enum ShardbladeType implements StringRepresentable {
    ALETHI_BLADE("alethi_shardblade", "Alethi Shardblade", false, false, 14.0f, -2.3f, 2.0, 0xB8D0E0),
    OATHBRINGER("oathbringer", "Oathbringer", false, false, 16.5f, -2.5f, 2.5, 0xC7B28E),
    SUNRAISER("sunraiser", "Sunraiser", false, false, 15.0f, -2.2f, 2.2, 0xF5D061),
    SYLBLADE("sylblade", "Sylblade", true, false, 15.5f, -2.0f, 2.2, 0x6FD6FF),
    SYLSPEAR("sylspear", "Sylspear", true, false, 14.5f, -2.1f, 3.5, 0x8CE3FF),
    PATTERNBLADE("patternblade", "Patternblade", true, false, 15.0f, -2.0f, 2.0, 0xC9476A),
    WYNDLEBLADE("wyndleblade", "Cultivationspren Shardrod", true, false, 14.0f, -1.9f, 2.3, 0x5CE093),
    JEZRIEN_HONORBLADE("jezrien_honorblade", "Jezrien's Honorblade", false, true, 15.0f, -2.0f, 2.2, 0xE3F7FF);

    public static final Codec<ShardbladeType> CODEC = StringRepresentable.fromEnum(ShardbladeType::values);
    public static final StreamCodec<ByteBuf, ShardbladeType> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

    private final String id;
    private final String displayName;
    private final boolean living;
    private final boolean honorblade;
    private final float attackDamage;
    private final float attackSpeed;
    private final double bonusReach;
    private final int mistColor;

    ShardbladeType(String id, String displayName, boolean living, boolean honorblade,
                   float attackDamage, float attackSpeed, double bonusReach, int mistColor) {
        this.id = id;
        this.displayName = displayName;
        this.living = living;
        this.honorblade = honorblade;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.bonusReach = bonusReach;
        this.mistColor = mistColor;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isLiving() {
        return living;
    }

    public boolean isHonorblade() {
        return honorblade;
    }

    public boolean isDead() {
        return !living && !honorblade;
    }

    public float getAttackDamage() {
        return attackDamage;
    }

    public float getAttackSpeed() {
        return attackSpeed;
    }

    public double getBonusReach() {
        return bonusReach;
    }

    public int getMistColor() {
        return mistColor;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public static ShardbladeType byId(String id) {
        if (id == null) return ALETHI_BLADE;
        for (ShardbladeType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return ALETHI_BLADE;
    }
}
