package com.stormlight.mod.client;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.data.SphereData;
import com.stormlight.mod.item.SphereItem;
import com.stormlight.mod.registry.ModEntities;
import com.stormlight.mod.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = StormlightMod.MODID, dist = Dist.CLIENT)
public class StormlightClient {
    public StormlightClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(StormlightKeybinds::register);
        modEventBus.addListener(this::registerGuiLayers);
        modEventBus.addListener(this::registerItemColors);
        modEventBus.addListener(this::registerEntityRenderers);

        NeoForge.EVENT_BUS.addListener(StormlightKeybinds::onClientTick);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation infusedProp = ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "infused");
            ItemProperties.register(ModItems.SPHERE_CHIP.get(), infusedProp,
                    (stack, level, entity, seed) -> SphereItem.isInfused(stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.SPHERE_MARK.get(), infusedProp,
                    (stack, level, entity, seed) -> SphereItem.isInfused(stack) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.SPHERE_BROAM.get(), infusedProp,
                    (stack, level, entity, seed) -> SphereItem.isInfused(stack) ? 1.0F : 0.0F);
        });
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "stormlight_hud"),
                StormlightHudOverlay::render
        );
    }

    private void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            // Layer 0 = glass sphere bead (untinted), Layer 1 = inner polestone gem (tinted!)
            if (tintIndex == 1 && stack.getItem() instanceof SphereItem) {
                SphereData data = SphereItem.getSphereData(stack);
                int rgb = data.isInfused() ? data.polestone().getInfusedColor() : data.polestone().getDunColor();
                return 0xFF000000 | rgb;
            }
            return 0xFFFFFFFF;
        }, ModItems.SPHERE_CHIP.get(), ModItems.SPHERE_MARK.get(), ModItems.SPHERE_BROAM.get());
    }

    private void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ILLUSION_DECOY.get(), IllusionDecoyRenderer::new);
    }
}
