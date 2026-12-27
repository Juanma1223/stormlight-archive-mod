package com.stormlight.mod;

import com.mojang.logging.LogUtils;
import com.stormlight.mod.command.StormlightCommands;
import com.stormlight.mod.config.StormlightConfig;
import com.stormlight.mod.entity.IllusionDecoyEntity;
import com.stormlight.mod.magic.OathHandler;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.network.ModNetworking;
import com.stormlight.mod.registry.ModArmorMaterials;
import com.stormlight.mod.registry.ModAttachments;
import com.stormlight.mod.registry.ModBlockEntities;
import com.stormlight.mod.registry.ModBlocks;
import com.stormlight.mod.registry.ModCreativeTabs;
import com.stormlight.mod.registry.ModDataComponents;
import com.stormlight.mod.registry.ModEntities;
import com.stormlight.mod.registry.ModItems;
import com.stormlight.mod.world.HighstormHandler;
import com.stormlight.mod.world.ModLootHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import org.slf4j.Logger;

@Mod(StormlightMod.MODID)
public class StormlightMod {
    public static final String MODID = "stormlight";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StormlightMod(IEventBus modEventBus, ModContainer modContainer) {
        // Mod-bus registries
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        // Mod-bus lifecycle & networking
        modEventBus.addListener(ModNetworking::register);
        modEventBus.addListener(this::registerEntityAttributes);

        // Config
        modContainer.registerConfig(ModConfig.Type.COMMON, StormlightConfig.SPEC);

        // Game-bus events
        NeoForge.EVENT_BUS.addListener(HighstormHandler::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ModLootHandler::onLootTableLoad);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onLivingDamagePre);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onItemToss);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(StormlightHandler::onPlayerChangeDim);
        NeoForge.EVENT_BUS.addListener(OathHandler::onServerChat);
        NeoForge.EVENT_BUS.addListener(OathHandler::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("Stormlight Archive Mod initialized — Life before death, strength before weakness, journey before destination.");
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.ILLUSION_DECOY.get(), IllusionDecoyEntity.createAttributes().build());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        StormlightCommands.register(event.getDispatcher());
    }
}
