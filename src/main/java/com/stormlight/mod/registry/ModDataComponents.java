package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.data.ShardbladeData;
import com.stormlight.mod.data.ShardplateData;
import com.stormlight.mod.data.SphereData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, StormlightMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SphereData>> SPHERE_DATA =
            DATA_COMPONENTS.register("sphere_data", () -> DataComponentType.<SphereData>builder()
                    .persistent(SphereData.CODEC)
                    .networkSynchronized(SphereData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ShardbladeData>> SHARDBLADE_DATA =
            DATA_COMPONENTS.register("shardblade_data", () -> DataComponentType.<ShardbladeData>builder()
                    .persistent(ShardbladeData.CODEC)
                    .networkSynchronized(ShardbladeData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ShardplateData>> SHARDPLATE_DATA =
            DATA_COMPONENTS.register("shardplate_data", () -> DataComponentType.<ShardplateData>builder()
                    .persistent(ShardplateData.CODEC)
                    .networkSynchronized(ShardplateData.STREAM_CODEC)
                    .build());

    private ModDataComponents() {}
}
