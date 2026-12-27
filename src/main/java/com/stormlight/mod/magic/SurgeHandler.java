package com.stormlight.mod.magic;

import com.stormlight.mod.config.StormlightConfig;
import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.core.Surge;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.entity.IllusionDecoyEntity;
import com.stormlight.mod.item.ShardbladeItem;
import com.stormlight.mod.item.ShardplateArmorItem;
import com.stormlight.mod.registry.ModAttachments;
import com.stormlight.mod.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Executes all six Surges from The Way of Kings and Words of Radiance:
 * Gravitation, Adhesion, Illumination, Transformation (Soulcasting), Abrasion, Progression.
 */
public final class SurgeHandler {
    private SurgeHandler() {}

    public static void castActiveSurge(ServerPlayer player, boolean sneaking) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        boolean holdingHonorblade = ShardbladeItem.isHoldingJezrienHonorblade(player);

        // Book 2 lore: Dead Shardblade held by a Radiant suppresses Surges with screams
        if (data.getOrder() != RadiantOrder.NONE && data.getIdealLevel() >= 2
                && ShardbladeItem.isHoldingDeadShardblade(player)) {
            player.displayClientMessage(Component.literal("The dead Shardblade screams in your mind, blocking your Surges!")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
            return;
        }

        // Book 2 lore: Wearing dead Shardplate interferes with Surgecasting / Lashings
        if (ShardplateArmorItem.isWearingAnyShardplate(player)) {
            player.displayClientMessage(Component.literal("Dead Shardplate interferes with your Surgebinding!")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        Surge surge = data.getActiveSurge(holdingHonorblade);
        if (surge == null) {
            player.displayClientMessage(Component.literal("You have not unlocked Surgebinding yet. Press [O] for Oath guidance, or wield Jezrien's Honorblade.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }

        boolean usingHonorbladeOnly = (data.getOrder() == RadiantOrder.NONE || data.getIdealLevel() < 2) && holdingHonorblade;
        float costMultiplier = usingHonorbladeOnly ? StormlightConfig.HONORBLADE_COST_MULTIPLIER.get().floatValue() : 1.0f;

        switch (surge) {
            case GRAVITATION -> castGravitation(player, data, sneaking, costMultiplier);
            case ADHESION -> castAdhesion(player, data, sneaking, costMultiplier);
            case ILLUMINATION -> castIllumination(player, data, sneaking, costMultiplier);
            case TRANSFORMATION -> castTransformation(player, data, sneaking, costMultiplier);
            case ABRASION -> toggleAbrasion(player, data);
            case PROGRESSION -> castProgression(player, data, sneaking, costMultiplier);
        }

        StormlightHandler.syncToPlayer(player);
    }

    private static void castGravitation(ServerPlayer player, StormlightData data, boolean sneaking, float mult) {
        ServerLevel level = player.serverLevel();
        float cost = Surge.GRAVITATION.getBaseCost() * mult;

        // Sneaking activates Reverse Lashing (projectile shield)
        if (sneaking) {
            if (!consumeOrWarn(player, data, cost * 1.2f)) return;
            data.setReverseLashingTicks(140); // 7 seconds
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.5f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(),
                    24, 0.8, 0.8, 0.8, 0.08);
            player.displayClientMessage(Component.literal("Reverse Lashing active — attracting incoming projectiles!")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        // Check if aiming at a living entity to Lash them skyward!
        LivingEntity target = raycastLiving(player, 12.0);
        if (target != null) {
            if (!consumeOrWarn(player, data, cost)) return;
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 70, 2));
            Vec3 launch = player.getLookAngle().scale(0.55).add(0.0, 1.15, 0.0);
            target.setDeltaMovement(launch);
            target.hurtMarked = true;
            level.playSound(null, target.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0f, 1.2f);
            level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(),
                    22, 0.4, 0.6, 0.4, 0.12);
            player.displayClientMessage(Component.literal("Lashed " + target.getName().getString() + " skyward!")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        // Basic Self-Lashing: launch cleanly along look direction!
        if (!consumeOrWarn(player, data, cost)) return;
        Vec3 look = player.getLookAngle();
        Vec3 boost = new Vec3(look.x * 1.35, Math.max(0.45, look.y * 1.25 + 0.35), look.z * 1.35);
        player.setDeltaMovement(boost);
        player.hurtMarked = true;
        player.resetFallDistance();
        data.setLashingFlightTicks(80); // 4s safe landing / reduced fall impact

        level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0f, 1.3f);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(),
                16, 0.35, 0.25, 0.35, 0.08);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(),
                18, 0.4, 0.4, 0.4, 0.09);
    }

    private static void castAdhesion(ServerPlayer player, StormlightData data, boolean sneaking, float mult) {
        ServerLevel level = player.serverLevel();
        float cost = Surge.ADHESION.getBaseCost() * mult;

        LivingEntity target = raycastLiving(player, 12.0);
        if (target != null) {
            if (!consumeOrWarn(player, data, cost)) return;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 6));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 128)); // Prevents jumping
            target.setDeltaMovement(0, -0.4, 0);
            target.hurtMarked = true;

            level.playSound(null, target.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.0f, 0.7f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.5, target.getZ(),
                    28, 0.5, 0.5, 0.5, 0.04);
            player.displayClientMessage(Component.literal("Full Lashing — bound " + target.getName().getString() + " to the ground!")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        // AoE Full Lashing binding pulse around the player
        if (!consumeOrWarn(player, data, cost)) return;
        AABB box = player.getBoundingBox().inflate(6.0);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player);
        for (LivingEntity e : nearby) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 5));
            e.setDeltaMovement(0, -0.3, 0);
            e.hurtMarked = true;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 0.5, e.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.9f);
        player.displayClientMessage(Component.literal("Adhesion surge bound " + nearby.size() + " nearby foes!")
                .withStyle(ChatFormatting.AQUA), true);
    }

    private static void castIllumination(ServerPlayer player, StormlightData data, boolean sneaking, float mult) {
        ServerLevel level = player.serverLevel();
        float cost = Surge.ILLUMINATION.getBaseCost() * mult;
        if (!consumeOrWarn(player, data, cost)) return;

        if (sneaking) {
            // Lightweaving Veil: stealth disguise + agility
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 220, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 1, false, false));
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.6f);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(),
                    24, 0.4, 0.8, 0.4, 0.05);
            player.displayClientMessage(Component.literal("Wove a Lightweaving veil around yourself!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }

        // Summon holographic Illusion Decoy in front of player
        Vec3 spawnPos = player.position().add(player.getLookAngle().scale(2.5));
        IllusionDecoyEntity decoy = ModEntities.ILLUSION_DECOY.get().create(level);
        if (decoy != null) {
            decoy.moveTo(spawnPos.x, player.getY(), spawnPos.z, player.getYRot(), player.getXRot());
            decoy.setOwnerUuid(player.getUUID());
            decoy.setCustomName(Component.literal(player.getName().getString() + " (Illusion)").withStyle(ChatFormatting.LIGHT_PURPLE));
            decoy.setCustomNameVisible(true);
            level.addFreshEntity(decoy);
            level.playSound(null, decoy.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0f, 1.2f);
            level.sendParticles(ParticleTypes.END_ROD, decoy.getX(), decoy.getY() + 1.0, decoy.getZ(),
                    28, 0.4, 0.8, 0.4, 0.06);
            player.displayClientMessage(Component.literal("Wove an Illusion Decoy to distract enemies!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    private static void castTransformation(ServerPlayer player, StormlightData data, boolean sneaking, float mult) {
        ServerLevel level = player.serverLevel();
        float cost = Surge.TRANSFORMATION.getBaseCost() * mult;

        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(6.5));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(Component.literal("Look directly at a block to Soulcast it.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Block targetBlock = resolveSoulcastTarget(state.getBlock(), sneaking);

        if (targetBlock == null) {
            player.displayClientMessage(Component.literal("That object refuses to be Soulcast.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        if (!consumeOrWarn(player, data, cost)) return;
        level.setBlockAndUpdate(pos, targetBlock.defaultBlockState());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 0.8f);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                25, 0.4, 0.4, 0.4, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                16, 0.4, 0.4, 0.4, 0.06);
        player.displayClientMessage(Component.literal("Soulcast into " + targetBlock.getName().getString() + "!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static Block resolveSoulcastTarget(Block source, boolean alternate) {
        if (source == Blocks.STONE || source == Blocks.COBBLESTONE || source == Blocks.DEEPSLATE || source == Blocks.COBBLED_DEEPSLATE) {
            return alternate ? Blocks.OAK_LOG : Blocks.IRON_ORE;
        }
        if (source == Blocks.DIRT || source == Blocks.GRASS_BLOCK || source == Blocks.COARSE_DIRT) {
            return alternate ? Blocks.STONE : Blocks.HAY_BLOCK;
        }
        if (source == Blocks.SAND || source == Blocks.RED_SAND || source == Blocks.GRAVEL) {
            return Blocks.GLASS;
        }
        if (source == Blocks.OAK_LOG || source == Blocks.SPRUCE_LOG || source == Blocks.BIRCH_LOG) {
            return Blocks.STONE;
        }
        if (source == Blocks.NETHERRACK || source == Blocks.BASALT) {
            return Blocks.GOLD_ORE;
        }
        return null;
    }

    private static void toggleAbrasion(ServerPlayer player, StormlightData data) {
        if (!data.isAbrasionActive() && !data.hasStormlight(15.0f)) {
            player.displayClientMessage(Component.literal("Not enough Stormlight for Abrasion!").withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean next = !data.isAbrasionActive();
        data.setAbrasionActive(next);
        player.serverLevel().playSound(null, player.blockPosition(),
                next ? SoundEvents.AMETHYST_BLOCK_STEP : SoundEvents.SNOW_STEP,
                SoundSource.PLAYERS, 0.9f, next ? 1.6f : 0.8f);
        player.displayClientMessage(Component.literal(next
                ? "Abrasion ON — you become effortlessly awesome and frictionless!"
                : "Abrasion OFF.").withStyle(ChatFormatting.GREEN), true);
    }

    private static void castProgression(ServerPlayer player, StormlightData data, boolean sneaking, float mult) {
        ServerLevel level = player.serverLevel();
        float cost = Surge.PROGRESSION.getBaseCost() * mult;

        LivingEntity target = raycastLiving(player, 10.0);
        if (target != null) {
            if (!consumeOrWarn(player, data, cost)) return;
            target.heal(10.0f);
            target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(),
                    22, 0.5, 0.6, 0.5, 0.06);
            player.displayClientMessage(Component.literal("Regrowth healed " + target.getName().getString() + "!")
                    .withStyle(ChatFormatting.GREEN), true);
            return;
        }

        // AoE Regrowth: heal player/allies & rapidly grow plants/crops around!
        if (!consumeOrWarn(player, data, cost)) return;
        player.heal(6.0f);
        int grown = 0;
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 2, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock growable
                    && growable.isValidBonemealTarget(level, pos, state)) {
                if (growable.isBonemealSuccess(level, level.random, pos, state)) {
                    growable.performBonemeal(level, level.random, pos, state);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            4, 0.25, 0.25, 0.25, 0.02);
                    grown++;
                }
            }
        }
        level.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.literal("Progression surged! Healed yourself and grew " + grown + " plants.")
                .withStyle(ChatFormatting.GREEN), true);
    }

    /**
     * Ongoing tick behavior for active Surges (Abrasion glide, Reverse Lashing projectile pull, Lashing fall safety).
     */
    public static void tickOngoingSurges(ServerPlayer player, StormlightData data) {
        ServerLevel level = player.serverLevel();

        // Lashing flight fall-damage protection
        if (data.getLashingFlightTicks() > 0) {
            data.setLashingFlightTicks(data.getLashingFlightTicks() - 1);
            player.resetFallDistance();
            if (player.tickCount % 3 == 0 && !player.onGround()) {
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(),
                        2, 0.2, 0.1, 0.2, 0.01);
            }
        }

        // Reverse Lashing: pull & neutralize hostile projectiles within 6 blocks
        if (data.getReverseLashingTicks() > 0) {
            data.setReverseLashingTicks(data.getReverseLashingTicks() - 1);
            AABB shield = player.getBoundingBox().inflate(6.0);
            List<Projectile> projectiles = level.getEntitiesOfClass(Projectile.class, shield,
                    p -> p.getOwner() != player && !p.onGround());
            for (Projectile proj : projectiles) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, proj.getX(), proj.getY(), proj.getZ(),
                        6, 0.15, 0.15, 0.15, 0.04);
                proj.discard();
            }
            if (player.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        3, 0.8, 0.8, 0.8, 0.02);
            }
        }

        // Edgedancer Abrasion frictionless skating
        if (data.isAbrasionActive()) {
            if (!data.hasStormlight(0.6f) || ShardplateArmorItem.isWearingAnyShardplate(player)) {
                data.setAbrasionActive(false);
                StormlightHandler.syncToPlayer(player);
                return;
            }
            data.drainStormlight(0.45f); // ~9 SL/sec
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12, 2, true, false));
            if (player.isSprinting() || player.zza > 0.1f) {
                Vec3 horiz = Vec3.directionFromRotation(0, player.getYRot()).scale(0.065);
                Vec3 vel = player.getDeltaMovement();
                double maxSpeed = 0.72;
                double nx = Math.max(-maxSpeed, Math.min(maxSpeed, vel.x + horiz.x));
                double nz = Math.max(-maxSpeed, Math.min(maxSpeed, vel.z + horiz.z));
                // Skim lightly over water while gliding
                double ny = player.isInWater() ? 0.12 : vel.y;
                player.setDeltaMovement(nx, ny, nz);
                player.hurtMarked = true;
            }
            if (player.tickCount % 3 == 0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.1, player.getZ(),
                        2, 0.25, 0.05, 0.25, 0.01);
            }
        }
    }

    private static boolean consumeOrWarn(ServerPlayer player, StormlightData data, float amount) {
        if (!data.consumeStormlight(amount)) {
            player.displayClientMessage(Component.literal(String.format("Need %.0f Stormlight! Press [R] to breathe from infused spheres.", amount))
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        return true;
    }

    private static LivingEntity raycastLiving(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.2);
        LivingEntity best = null;
        double bestDist = range * range;

        for (Entity e : player.level().getEntities(player, search, ent -> ent instanceof LivingEntity && ent.isPickable())) {
            AABB box = e.getBoundingBox().inflate(0.45);
            Optional<Vec3> clip = box.clip(eye, end);
            if (clip.isPresent()) {
                double dist = eye.distanceToSqr(clip.get());
                if (dist < bestDist) {
                    bestDist = dist;
                    best = (LivingEntity) e;
                }
            }
        }
        return best;
    }
}
