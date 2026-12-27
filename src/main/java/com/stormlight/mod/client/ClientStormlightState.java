package com.stormlight.mod.client;

import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.registry.ModAttachments;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side synced cache for Stormlight player state and Highstorm conditions.
 * Kept free of client-only class references so dedicated servers can safely load networking classes.
 */
public final class ClientStormlightState {
    private static StormlightData cachedData = new StormlightData();
    private static int highstormPhase = 0;
    private static float highstormIntensity = 0.0f;
    private static int highstormTicksRemaining = 0;

    private ClientStormlightState() {}

    public static void applyStormlightSync(Player player, StormlightData incoming) {
        cachedData.copyFrom(incoming);
        if (player != null) {
            player.getData(ModAttachments.STORMLIGHT.get()).copyFrom(incoming);
        }
    }

    public static void applyHighstormSync(int phase, float intensity, int ticksRemaining) {
        highstormPhase = phase;
        highstormIntensity = intensity;
        highstormTicksRemaining = ticksRemaining;
    }

    public static StormlightData getData() {
        return cachedData;
    }

    public static int getHighstormPhase() {
        return highstormPhase;
    }

    public static float getHighstormIntensity() {
        return highstormIntensity;
    }

    public static int getHighstormTicksRemaining() {
        return highstormTicksRemaining;
    }
}
