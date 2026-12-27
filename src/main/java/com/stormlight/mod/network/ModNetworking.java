package com.stormlight.mod.network;

import com.stormlight.mod.client.ClientStormlightState;
import com.stormlight.mod.magic.OathHandler;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.magic.SurgeHandler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetworking {
    private ModNetworking() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(
                SyncStormlightPayload.TYPE,
                SyncStormlightPayload.STREAM_CODEC,
                ModNetworking::handleSyncStormlight
        );

        registrar.playToClient(
                SyncHighstormPayload.TYPE,
                SyncHighstormPayload.STREAM_CODEC,
                ModNetworking::handleSyncHighstorm
        );

        registrar.playToServer(
                StormlightActionPayload.TYPE,
                StormlightActionPayload.STREAM_CODEC,
                ModNetworking::handleServerAction
        );
    }

    private static void handleSyncStormlight(SyncStormlightPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientStormlightState.applyStormlightSync(context.player(), payload.data()));
    }

    private static void handleSyncHighstorm(SyncHighstormPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientStormlightState.applyHighstormSync(
                payload.phase(), payload.intensity(), payload.ticksRemaining()));
    }

    private static void handleServerAction(StormlightActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            switch (payload.actionId()) {
                case StormlightActionPayload.ACTION_DRAW_STORMLIGHT ->
                        StormlightHandler.drawStormlightFromInventory(player);
                case StormlightActionPayload.ACTION_CYCLE_SURGE ->
                        StormlightHandler.cycleActiveSurge(player);
                case StormlightActionPayload.ACTION_CAST_SURGE ->
                        SurgeHandler.castActiveSurge(player, payload.sneaking());
                case StormlightActionPayload.ACTION_TOGGLE_SHARDBLADE ->
                        StormlightHandler.toggleShardblade(player);
                case StormlightActionPayload.ACTION_SHIFT_LIVING_BLADE ->
                        StormlightHandler.shiftLivingBladeForm(player);
                case StormlightActionPayload.ACTION_OATH_STATUS ->
                        OathHandler.sendOathGuidance(player);
                default -> {}
            }
        });
    }
}
