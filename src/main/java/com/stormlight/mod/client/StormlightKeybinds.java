package com.stormlight.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.stormlight.mod.network.StormlightActionPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class StormlightKeybinds {
    public static final String CATEGORY = "key.categories.stormlight";

    public static final KeyMapping DRAW_STORMLIGHT = new KeyMapping(
            "key.stormlight.draw_stormlight", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping CYCLE_SURGE = new KeyMapping(
            "key.stormlight.cycle_surge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping CAST_SURGE = new KeyMapping(
            "key.stormlight.cast_surge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping TOGGLE_SHARDBLADE = new KeyMapping(
            "key.stormlight.toggle_shardblade", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping OATH_STATUS = new KeyMapping(
            "key.stormlight.oath_status", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);

    private StormlightKeybinds() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DRAW_STORMLIGHT);
        event.register(CYCLE_SURGE);
        event.register(CAST_SURGE);
        event.register(TOGGLE_SHARDBLADE);
        event.register(OATH_STATUS);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        boolean sneaking = mc.player.isShiftKeyDown();

        while (DRAW_STORMLIGHT.consumeClick()) {
            PacketDistributor.sendToServer(new StormlightActionPayload(StormlightActionPayload.ACTION_DRAW_STORMLIGHT, sneaking));
        }
        while (CYCLE_SURGE.consumeClick()) {
            PacketDistributor.sendToServer(new StormlightActionPayload(StormlightActionPayload.ACTION_CYCLE_SURGE, sneaking));
        }
        while (CAST_SURGE.consumeClick()) {
            PacketDistributor.sendToServer(new StormlightActionPayload(StormlightActionPayload.ACTION_CAST_SURGE, sneaking));
        }
        while (TOGGLE_SHARDBLADE.consumeClick()) {
            int action = sneaking
                    ? StormlightActionPayload.ACTION_SHIFT_LIVING_BLADE
                    : StormlightActionPayload.ACTION_TOGGLE_SHARDBLADE;
            PacketDistributor.sendToServer(new StormlightActionPayload(action, sneaking));
        }
        while (OATH_STATUS.consumeClick()) {
            PacketDistributor.sendToServer(new StormlightActionPayload(StormlightActionPayload.ACTION_OATH_STATUS, sneaking));
        }
    }
}
