package com.stormlight.mod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stormlight.mod.core.Polestone;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Component data stored on Shardblade items (bonded owner UUID, pommel polestone, summoned flag).
 */
public record ShardbladeData(String bondedOwnerUuid, String bondedOwnerName, Polestone pommelGem, boolean summoned) {
    public static final ShardbladeData UNBONDED = new ShardbladeData("", "", Polestone.DIAMOND, false);

    public static final Codec<ShardbladeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("owner_uuid", "").forGetter(ShardbladeData::bondedOwnerUuid),
            Codec.STRING.optionalFieldOf("owner_name", "").forGetter(ShardbladeData::bondedOwnerName),
            Polestone.CODEC.optionalFieldOf("pommel_gem", Polestone.DIAMOND).forGetter(ShardbladeData::pommelGem),
            Codec.BOOL.optionalFieldOf("summoned", false).forGetter(ShardbladeData::summoned)
    ).apply(instance, ShardbladeData::new));

    public static final StreamCodec<ByteBuf, ShardbladeData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShardbladeData::bondedOwnerUuid,
            ByteBufCodecs.STRING_UTF8, ShardbladeData::bondedOwnerName,
            Polestone.STREAM_CODEC, ShardbladeData::pommelGem,
            ByteBufCodecs.BOOL, ShardbladeData::summoned,
            ShardbladeData::new
    );

    public boolean isBonded() {
        return bondedOwnerUuid != null && !bondedOwnerUuid.isEmpty();
    }

    public boolean isBondedTo(String uuid) {
        return isBonded() && bondedOwnerUuid.equals(uuid);
    }
}
