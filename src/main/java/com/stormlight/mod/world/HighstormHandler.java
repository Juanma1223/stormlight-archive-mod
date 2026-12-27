package com.stormlight.mod.world;

import com.stormlight.mod.config.StormlightConfig;
import com.stormlight.mod.data.SphereData;
import com.stormlight.mod.item.SphereItem;
import com.stormlight.mod.network.SyncHighstormPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Drives periodic Highstorms across the Overworld:
 * - Stormwall approach warning
 * - Westward gale force winds & lightning
 * - Debris damage to unsheltered entities
 * - Rapid Stormlight infusion of all spheres exposed to the open sky
 */
public final class HighstormHandler {
    private HighstormHandler() {}

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        HighstormSavedData storm = HighstormSavedData.get(level);
        boolean transitioned = storm.tickCountdown();

        if (transitioned) {
            switch (storm.getPhase()) {
                case HighstormSavedData.PHASE_CALM -> {
                    storm.startApproaching();
                    broadcast(level, Component.literal("A wall of black stormclouds rises on the eastern horizon. The Highstorm approaches!")
                            .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
                    syncAll(level, storm);
                }
                case HighstormSavedData.PHASE_APPROACHING -> {
                    storm.startActiveStorm();
                    level.setWeatherParameters(0, StormlightConfig.HIGHSTORM_DURATION_TICKS.get() + 400, true, true);
                    broadcast(level, Component.literal("THE STORMWALL STRIKES! Seek solid shelter — leave spheres exposed to infuse them!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    for (ServerPlayer player : level.players()) {
                        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                                SoundSource.WEATHER, 2.0f, 0.7f);
                    }
                    syncAll(level, storm);
                }
                case HighstormSavedData.PHASE_ACTIVE -> {
                    storm.startReceding();
                    broadcast(level, Component.literal("The Highstorm begins to blow past into the west. The weeping sky clears.")
                            .withStyle(ChatFormatting.GRAY));
                    syncAll(level, storm);
                }
                case HighstormSavedData.PHASE_RECEDING -> {
                    storm.stopStorm();
                    level.setWeatherParameters(12000, 0, false, false);
                    syncAll(level, storm);
                }
            }
        }

        // Periodic sync every 20 ticks while active/approaching/receding
        long gameTime = level.getGameTime();
        if (gameTime % 20L == 0L && storm.getPhase() != HighstormSavedData.PHASE_CALM) {
            syncAll(level, storm);
        }

        if (storm.isStormApproaching()) {
            // Pre-storm rain build-up
            if (gameTime % 100L == 0L && !level.isRaining()) {
                level.setWeatherParameters(0, 2400, true, false);
            }
        } else if (storm.isStormActive()) {
            tickActiveHighstorm(level, gameTime);
        }
    }

    private static void tickActiveHighstorm(ServerLevel level, long gameTime) {
        // Keep thundering weather alive throughout the Highstorm
        if (gameTime % 60L == 0L && !level.isThundering()) {
            level.setWeatherParameters(0, 1200, true, true);
        }

        for (ServerPlayer player : level.players()) {
            BlockPos pos = player.blockPosition();
            boolean exposed = level.canSeeSky(pos.above());

            // Spawn rushing stormwall particles around players
            if (gameTime % 4L == 0L) {
                double px = player.getX() + (level.random.nextDouble() - 0.5) * 18.0;
                double py = player.getY() + level.random.nextDouble() * 6.0;
                double pz = player.getZ() + (level.random.nextDouble() - 0.5) * 18.0;
                level.sendParticles(ParticleTypes.CLOUD, px, py, pz, 2, -0.6, -0.1, 0.05, 0.25);
            }

            if (exposed) {
                // Westward wind push (-X direction, east-to-west like Roshar!)
                if (!player.isCreative() && !player.isSpectator()) {
                    Vec3 push = new Vec3(-0.075, 0.0, (level.random.nextDouble() - 0.5) * 0.02);
                    player.setDeltaMovement(player.getDeltaMovement().add(push));
                    player.hurtMarked = true;
                }

                // Periodic wind-blown debris damage when unsheltered
                if (StormlightConfig.ENABLE_HIGHSTORM_DAMAGE.get() && gameTime % 50L == 0L
                        && !player.isCreative() && !player.isSpectator()) {
                    float dmg = StormlightConfig.HIGHSTORM_DEBRIS_DAMAGE.get().floatValue();
                    if (dmg > 0.0f) {
                        player.hurt(level.damageSources().flyIntoWall(), dmg);
                        player.displayClientMessage(Component.literal("The Highstorm batters you! Find solid overhead shelter!")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }

                // Infuse spheres held in hand/inventory if outdoors
                if (gameTime % 20L == 0L) {
                    infusePlayerInventorySpheres(player, level);
                }
            }

            // Infuse dropped sphere items near players & push exposed mobs westward
            if (gameTime % 20L == 0L) {
                AABB area = player.getBoundingBox().inflate(32.0);
                List<Entity> nearby = level.getEntities(player, area);
                for (Entity entity : nearby) {
                    if (!level.canSeeSky(entity.blockPosition().above())) continue;
                    if (entity instanceof ItemEntity itemEntity) {
                        ItemStack stack = itemEntity.getItem();
                        if (stack.getItem() instanceof SphereItem sphereItem) {
                            infuseStack(stack, sphereItem, 0.35f);
                            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                    itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                                    4, 0.15, 0.15, 0.15, 0.02);
                        }
                    } else if (entity instanceof LivingEntity living && !living.isInvulnerable()) {
                        living.setDeltaMovement(living.getDeltaMovement().add(-0.18, 0.02, 0.0));
                        living.hurtMarked = true;
                    }
                }
            }
        }
    }

    private static void infusePlayerInventorySpheres(ServerPlayer player, ServerLevel level) {
        boolean anyInfused = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SphereItem sphereItem) {
                if (infuseStack(stack, sphereItem, 0.25f)) {
                    anyInfused = true;
                }
            }
        }
        if (anyInfused) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    6, 0.4, 0.5, 0.4, 0.03);
        }
    }

    public static boolean infuseStack(ItemStack stack, SphereItem sphereItem, float fraction) {
        SphereData data = SphereItem.getSphereData(stack);
        float max = sphereItem.getDenomination().getMaxStormlight();
        if (data.stormlight() < max) {
            SphereItem.setSphereData(stack, data.withStormlight(data.stormlight() + max * fraction, sphereItem.getDenomination()));
            return true;
        }
        return false;
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (player.serverLevel() != null) {
            HighstormSavedData storm = HighstormSavedData.get(player.serverLevel());
            PacketDistributor.sendToPlayer(player, new SyncHighstormPayload(
                    storm.getPhase(), storm.getIntensity(), storm.getTicksUntilNextTransition()));
        }
    }

    public static void syncAll(ServerLevel level, HighstormSavedData storm) {
        SyncHighstormPayload payload = new SyncHighstormPayload(
                storm.getPhase(), storm.getIntensity(), storm.getTicksUntilNextTransition());
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    private static void broadcast(ServerLevel level, Component message) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(message);
        }
    }
}
