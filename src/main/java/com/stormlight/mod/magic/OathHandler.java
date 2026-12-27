package com.stormlight.mod.magic;

import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Locale;

/**
 * Handles speaking the Immortal Words in chat, organic spren attraction, and Radiant Ideal breakthroughs.
 * Strictly grounded in The Way of Kings and Words of Radiance.
 */
public final class OathHandler {
    private OathHandler() {}

    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String raw = event.getRawText();
        if (raw == null || raw.isBlank()) return;
        String msg = normalize(raw);

        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        RadiantOrder order = data.getOrder();
        int ideal = data.getIdealLevel();

        // First Ideal (All Orders)
        if (ideal == 0 && matchesFirstIdeal(msg)) {
            if (order == RadiantOrder.NONE) {
                // Default organic attraction to Honorspren if none chosen yet, or prompt
                data.setOrder(RadiantOrder.WINDRUNNER);
                order = RadiantOrder.WINDRUNNER;
                player.sendSystemMessage(Component.literal("A ribbon of blue light — an Honorspren — darts beside your shoulder!")
                        .withStyle(ChatFormatting.AQUA));
            }
            acceptIdeal(player, data, 1,
                    "Life before death. Strength before weakness. Journey before destination.",
                    "Your Nahel Bond takes root. You can now hold more Stormlight and it leaks more slowly.");
            return;
        }

        if (order == RadiantOrder.NONE || ideal >= 3) return;

        // Second Ideal (Unlocks Surgebinding!)
        if (ideal == 1) {
            boolean accepted = switch (order) {
                case WINDRUNNER -> msg.contains("protect those who cannot protect themselves");
                case LIGHTWEAVER -> matchesLightweaverTruth(msg);
                case EDGEDANCER -> msg.contains("remember those who have been forgotten");
                default -> false;
            };
            if (accepted) {
                String unlockMsg = switch (order) {
                    case WINDRUNNER -> "You have unlocked Gravitation and Adhesion! Press [G] to cycle Surges and [V] to Lash.";
                    case LIGHTWEAVER -> "Pattern hums with delight! You have unlocked Illumination and Transformation (Soulcasting).";
                    case EDGEDANCER -> "Wyndle sighs approvingly! You have unlocked Abrasion and Progression (Regrowth).";
                    default -> "";
                };
                acceptIdeal(player, data, 2, raw.trim(), unlockMsg);
            }
            return;
        }

        // Third Ideal (Unlocks Living Shardblade!)
        if (ideal == 2) {
            boolean accepted = switch (order) {
                case WINDRUNNER -> msg.contains("protect even those i hate");
                case LIGHTWEAVER -> matchesLightweaverTruth(msg) && msg.length() >= 18;
                case EDGEDANCER -> msg.contains("listen to those who have been ignored");
                default -> false;
            };
            if (accepted) {
                String unlockMsg = switch (order) {
                    case WINDRUNNER -> "Your Honorspren can now form the Living Sylblade! Press [B] to summon instantly, or Shift+[B] to shift between Sylblade and Sylspear.";
                    case LIGHTWEAVER -> "Pattern crystallizes into the Living Patternblade! Press [B] to summon instantaneously.";
                    case EDGEDANCER -> "Your Cultivationspren forms a Living Shardrod! Press [B] to summon instantaneously.";
                    default -> "";
                };
                acceptIdeal(player, data, 3, raw.trim(), unlockMsg);
            }
        }
    }

    /**
     * Track organic Windrunner protective deeds (slaying monsters near villagers) to attract an Honorspren naturally.
     */
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Monster monster)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;

        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        boolean nearVillager = !monster.level()
                .getEntitiesOfClass(Villager.class, monster.getBoundingBox().inflate(16.0))
                .isEmpty();

        if (nearVillager) {
            data.incrementProtectiveDeeds();
            if (data.getOrder() == RadiantOrder.NONE && data.getProtectiveDeeds() == 3) {
                data.setOrder(RadiantOrder.WINDRUNNER);
                StormlightHandler.syncToPlayer(player);
                player.sendSystemMessage(Component.literal("A glowing blue Honorspren flutters around you, drawn by your defense of the helpless!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                sendOathGuidance(player);
            }
        }
    }

    private static void acceptIdeal(ServerPlayer player, StormlightData data, int newIdeal, String spokenWords, String rewardHint) {
        data.setIdealLevel(newIdeal);
        data.refillStormlight();
        StormlightHandler.syncToPlayer(player);

        ServerLevel level = player.serverLevel();
        // Thunderclap & Beacon power-up
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.8f, 1.0f);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 1.2f);

        // Dramatic Stormlight pillar eruption
        for (int i = 0; i < 65; i++) {
            double angle = i * 0.35;
            double radius = 0.5 + (i % 10) * 0.14;
            double yOff = (i / 65.0) * 3.8;
            level.sendParticles(ParticleTypes.END_ROD,
                    player.getX() + Math.cos(angle) * radius,
                    player.getY() + yOff,
                    player.getZ() + Math.sin(angle) * radius,
                    2, 0.05, 0.05, 0.05, 0.03);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX() + Math.cos(angle) * (radius + 0.3),
                        player.getY() + yOff,
                        player.getZ() + Math.sin(angle) * (radius + 0.3),
                        2, 0.1, 0.1, 0.1, 0.05);
            }
        }

        // Radiant surge vitality burst
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));

        player.sendSystemMessage(Component.literal("THESE WORDS ARE ACCEPTED.")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("You have sworn Ideal " + newIdeal + " of the "
                + data.getOrder().getDisplayName() + "s!").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal(rewardHint).withStyle(ChatFormatting.GRAY));
    }

    public static void sendOathGuidance(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        RadiantOrder order = data.getOrder();
        int ideal = data.getIdealLevel();

        player.sendSystemMessage(Component.literal("=== Knights Radiant — Nahel Bond ===")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("Order: " + order.getDisplayName()
                + " | Spren: " + order.getSprenName()
                + " | Ideal: " + ideal + "/3").withStyle(ChatFormatting.WHITE));

        if (order == RadiantOrder.NONE) {
            player.sendSystemMessage(Component.literal("Use a Spren Focus item (Honorspren Ribbon, Cryptic Pattern, or Cultivationspren Vine) "
                    + "or protect villagers from monsters to attract a spren, or speak the First Ideal in chat:")
                    .withStyle(ChatFormatting.GRAY));
            player.sendSystemMessage(Component.literal("\"Life before death, strength before weakness, journey before destination.\"")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            return;
        }

        if (ideal == 0) {
            player.sendSystemMessage(Component.literal("Speak the First Ideal in chat:").withStyle(ChatFormatting.GRAY));
            player.sendSystemMessage(Component.literal("\"Life before death, strength before weakness, journey before destination.\"")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        } else if (ideal == 1) {
            player.sendSystemMessage(Component.literal("Speak your Second Ideal in chat to unlock Surgebinding:")
                    .withStyle(ChatFormatting.GRAY));
            String next = switch (order) {
                case WINDRUNNER -> "\"I will protect those who cannot protect themselves.\"";
                case LIGHTWEAVER -> "Speak a personal Truth in chat starting with \"Truth: ...\" (e.g. \"Truth: I am terrified of failing those around me.\")";
                case EDGEDANCER -> "\"I will remember those who have been forgotten.\"";
                default -> "";
            };
            player.sendSystemMessage(Component.literal(next).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        } else if (ideal == 2) {
            player.sendSystemMessage(Component.literal("Speak your Third Ideal in chat to unlock your Living Shardblade:")
                    .withStyle(ChatFormatting.GRAY));
            String next = switch (order) {
                case WINDRUNNER -> "\"I will protect even those I hate, so long as it is right.\"";
                case LIGHTWEAVER -> "Speak a deeper personal Truth in chat starting with \"Truth: ...\"";
                case EDGEDANCER -> "\"I will listen to those who have been ignored.\"";
                default -> "";
            };
            player.sendSystemMessage(Component.literal(next).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        } else {
            player.sendSystemMessage(Component.literal("You have reached the Third Ideal (Words of Radiance pinnacle)! "
                    + "Press [B] to summon your Living Shardblade, [G] to cycle Surges, and [V] to cast.")
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    private static boolean matchesFirstIdeal(String normalized) {
        return normalized.contains("life before death")
                && normalized.contains("strength before weakness")
                && normalized.contains("journey before destination");
    }

    private static boolean matchesLightweaverTruth(String normalized) {
        return normalized.startsWith("truth")
                || normalized.contains("my truth")
                || normalized.contains("i killed")
                || normalized.contains("i am afraid")
                || normalized.contains("i lied")
                || normalized.contains("i am broken")
                || normalized.contains("i admit");
    }

    private static String normalize(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
