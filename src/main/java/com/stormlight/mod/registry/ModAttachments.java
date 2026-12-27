package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.data.StormlightData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, StormlightMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StormlightData>> STORMLIGHT =
            ATTACHMENT_TYPES.register("stormlight", () -> AttachmentType.builder(StormlightData::new)
                    .serialize(StormlightData.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {}
}
