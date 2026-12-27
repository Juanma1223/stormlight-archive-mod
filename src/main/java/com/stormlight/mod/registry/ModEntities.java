package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.entity.IllusionDecoyEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, StormlightMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<IllusionDecoyEntity>> ILLUSION_DECOY =
            ENTITIES.register("illusion_decoy", () -> EntityType.Builder.of(IllusionDecoyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("illusion_decoy"));

    private ModEntities() {}
}
