package com.stormlight.mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.magic.OathHandler;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.registry.ModAttachments;
import com.stormlight.mod.world.HighstormHandler;
import com.stormlight.mod.world.HighstormSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * /stormlight command suite for testing and server administration.
 */
public final class StormlightCommands {
    private StormlightCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("stormlight")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    OathHandler.sendOathGuidance(player);
                    StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
                    player.sendSystemMessage(Component.literal(String.format("Stormlight: %.0f / %.0f",
                            data.getStormlight(), data.getMaxStormlight())).withStyle(ChatFormatting.AQUA));
                    return 1;
                }))
                .then(Commands.literal("fill").requires(src -> src.hasPermission(2)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
                    data.refillStormlight();
                    StormlightHandler.syncToPlayer(player);
                    ctx.getSource().sendSuccess(() -> Component.literal("Filled Stormlight to maximum!").withStyle(ChatFormatting.AQUA), false);
                    return 1;
                }))
                .then(Commands.literal("order").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("order", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "order");
                            RadiantOrder order = RadiantOrder.byId(name);
                            StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
                            data.setOrder(order);
                            StormlightHandler.syncToPlayer(player);
                            ctx.getSource().sendSuccess(() -> Component.literal("Set Radiant Order to " + order.getDisplayName())
                                    .withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                .then(Commands.literal("ideal").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 3)).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int level = IntegerArgumentType.getInteger(ctx, "level");
                            StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
                            if (data.getOrder() == RadiantOrder.NONE && level > 0) {
                                data.setOrder(RadiantOrder.WINDRUNNER);
                            }
                            data.setIdealLevel(level);
                            data.refillStormlight();
                            StormlightHandler.syncToPlayer(player);
                            ctx.getSource().sendSuccess(() -> Component.literal("Set Radiant Ideal to " + level
                                    + " (" + data.getOrder().getDisplayName() + ")").withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        })))
                .then(Commands.literal("highstorm").requires(src -> src.hasPermission(2))
                        .then(Commands.literal("start").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            HighstormSavedData storm = HighstormSavedData.get(overworld);
                            storm.startActiveStorm();
                            overworld.setWeatherParameters(0, 3600, true, true);
                            HighstormHandler.syncAll(overworld, storm);
                            ctx.getSource().sendSuccess(() -> Component.literal("A Highstorm has been unleashed across the Overworld!")
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                            return 1;
                        }))
                        .then(Commands.literal("approach").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            HighstormSavedData storm = HighstormSavedData.get(overworld);
                            storm.startApproaching();
                            HighstormHandler.syncAll(overworld, storm);
                            ctx.getSource().sendSuccess(() -> Component.literal("The Stormwall now approaches from the east!")
                                    .withStyle(ChatFormatting.DARK_AQUA), true);
                            return 1;
                        }))
                        .then(Commands.literal("stop").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            HighstormSavedData storm = HighstormSavedData.get(overworld);
                            storm.stopStorm();
                            overworld.setWeatherParameters(12000, 0, false, false);
                            HighstormHandler.syncAll(overworld, storm);
                            ctx.getSource().sendSuccess(() -> Component.literal("The Highstorm has been calmed.")
                                    .withStyle(ChatFormatting.GRAY), true);
                            return 1;
                        }))
                        .then(Commands.literal("status").executes(ctx -> {
                            ServerLevel overworld = ctx.getSource().getServer().overworld();
                            HighstormSavedData storm = HighstormSavedData.get(overworld);
                            String phaseName = switch (storm.getPhase()) {
                                case HighstormSavedData.PHASE_APPROACHING -> "APPROACHING";
                                case HighstormSavedData.PHASE_ACTIVE -> "ACTIVE";
                                case HighstormSavedData.PHASE_RECEDING -> "RECEDING";
                                default -> "CALM";
                            };
                            int seconds = storm.getTicksUntilNextTransition() / 20;
                            ctx.getSource().sendSuccess(() -> Component.literal("Highstorm Phase: " + phaseName
                                    + " | Next transition in " + seconds + "s | Total storms: " + storm.getStormCount())
                                    .withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
        );
    }
}
