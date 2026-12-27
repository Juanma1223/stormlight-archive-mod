package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.block.SphereLanternBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, StormlightMod.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SphereLanternBlockEntity>> SPHERE_LANTERN =
            BLOCK_ENTITIES.register("sphere_lantern",
                    () -> BlockEntityType.Builder.of(SphereLanternBlockEntity::new, ModBlocks.SPHERE_LANTERN.get()).build(null));

    private ModBlockEntities() {}
}
