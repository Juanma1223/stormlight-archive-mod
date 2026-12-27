package com.stormlight.mod.magic;

import com.stormlight.mod.config.StormlightConfig;
import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.core.Surge;
import com.stormlight.mod.data.ShardbladeData;
import com.stormlight.mod.data.ShardplateData;
import com.stormlight.mod.data.SphereData;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.item.ShardbladeItem;
import com.stormlight.mod.item.ShardplateArmorItem;
import com.stormlight.mod.item.SphereItem;
import com.stormlight.mod.network.SyncStormlightPayload;
import com.stormlight.mod.registry.ModAttachments;
import com.stormlight.mod.registry.ModItems;
import com.stormlight.mod.world.HighstormHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Central server-side handler for player Stormlight reserves, passive regeneration,
 * 10-heartbeat Shardblade summoning, Radiant dead-blade screaming, and Shardplate buffs/regrowth.
 */
public final class StormlightHandler {
    private StormlightHandler() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        ServerLevel level = player.serverLevel();
        int tick = player.tickCount;
        boolean dirty = false;

        // 1. Stormlight passive buffs, healing, particles & leak
        if (data.hasStormlight()) {
            // Subtle pale-white Stormlight mist rising from the skin
            if (tick % 8 == 0) {
                level.sendParticles(ParticleTypes.END_ROD,
                        player.getX() + (level.random.nextDouble() - 0.5) * 0.7,
                        player.getY() + 0.5 + level.random.nextDouble() * 1.1,
                        player.getZ() + (level.random.nextDouble() - 0.5) * 0.7,
                        1, 0.02, 0.04, 0.02, 0.01);
            }

            // Stormlight rapid healing
            if (tick % 16 == 0 && player.getHealth() < player.getMaxHealth() && data.hasStormlight(12.0f)) {
                player.heal(1.5f);
                data.drainStormlight(12.0f);
                level.sendParticles(ParticleTypes.CLOUD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        4, 0.3, 0.4, 0.3, 0.02);
                dirty = true;
            }

            // Stamina / hunger resilience + slight speed feel
            if (tick % 40 == 0 && player.getFoodData().getFoodLevel() < 18 && data.hasStormlight(4.0f)) {
                player.getFoodData().eat(1, 0.2f);
                data.drainStormlight(4.0f);
                dirty = true;
            }

            // Gradual Stormlight leak (once per second)
            if (tick % 20 == 0) {
                float baseLeak = StormlightConfig.BASE_STORMLIGHT_LEAK_PER_SECOND.get().floatValue();
                float actualLeak = baseLeak * data.getLeakEfficiencyMultiplier();
                data.drainStormlight(actualLeak);
                dirty = true;
            }
        }

        // 2. Ongoing Surge effects (Abrasion, Reverse Lashing, Lashing Flight)
        SurgeHandler.tickOngoingSurges(player, data);

        // 3. 10-Heartbeat Dead Shardblade Summon Countdown
        if (data.isSummoningBlade()) {
            int rem = data.getSummonTicksRemaining();
            int total = Math.max(1, data.getSummonTotalTicks());
            int beatInterval = Math.max(5, total / 10);

            if (rem % beatInterval == 0) {
                int beatNum = Math.min(10, Math.max(1, 10 - (rem / beatInterval) + 1));
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                        SoundSource.PLAYERS, 0.85f, 0.9f + beatNum * 0.03f);
                level.sendParticles(ParticleTypes.CLOUD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        5, 0.3, 0.3, 0.3, 0.02);
            }

            data.tickBladeSummon();
            dirty = true;

            if (!data.isSummoningBlade()) {
                completeDeadBladeSummon(player, data);
            }
        }

        // 4. Book 2 Lore: Radiant holding a Dead Shardblade hears screaming!
        if (tick % 40 == 0 && data.getOrder() != RadiantOrder.NONE && data.getIdealLevel() >= 2
                && ShardbladeItem.isHoldingDeadShardblade(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 70, 0, true, false));
            level.playSound(null, player.blockPosition(), SoundEvents.GHAST_HURT, SoundSource.PLAYERS, 0.55f, 1.8f);
            player.displayClientMessage(Component.literal("A piercing scream echoes from the dead Shardblade! Drop or dismiss it!")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
        }

        // 5. Shardplate Full-Set Buffs, Cracked Leak & Stormlight Regrowth
        tickShardplate(player, data, level, tick);

        if (dirty || tick % 20 == 0) {
            syncToPlayer(player);
        }
    }

    private static void tickShardplate(ServerPlayer player, StormlightData data, ServerLevel level, int tick) {
        if (tick % 20 != 0) return;

        int poweredPieces = ShardplateArmorItem.countPoweredPieces(player);
        if (poweredPieces >= 4) {
            // Full Shardplate grants superhuman alethi duelist prowess!
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 45, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 45, 1, true, false));
        } else if (poweredPieces >= 2) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 45, 0, true, false));
        }

        // Regrow cracked/shattered pieces & recharge gemstones using player's Stormlight or ambient leak
        for (ItemStack armor : player.getArmorSlots()) {
            if (!(armor.getItem() instanceof ShardplateArmorItem)) continue;
            ShardplateData plate = ShardplateArmorItem.getPlateData(armor);

            if (plate.isCracked()) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        3, 0.35, 0.4, 0.35, 0.02);
            }

            boolean needsRepair = plate.integrity() < plate.maxIntegrity();
            boolean needsCharge = plate.stormlightCharge() < ShardplateData.DEFAULT_MAX_CHARGE;

            if ((needsRepair || needsCharge) && data.hasStormlight(10.0f)) {
                data.drainStormlight(10.0f);
                ShardplateData updated = plate.regrow(needsRepair ? 4.5f : 0.0f, 30.0f);
                ShardplateArmorItem.setPlateData(armor, updated);
                if (needsRepair) {
                    level.sendParticles(ParticleTypes.END_ROD,
                            player.getX(), player.getY() + 1.0, player.getZ(),
                            4, 0.35, 0.5, 0.35, 0.03);
                }
            } else if (poweredPieces >= 4 && player.isSprinting()) {
                // Slow gemstone drain during intense exertion
                ShardplateArmorItem.setPlateData(armor, plate.consumeCharge(0.35f));
            }
        }
    }

    /**
     * Breathe Stormlight from infused spheres in the player's inventory.
     */
    public static void drawStormlightFromInventory(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        float needed = data.getMaxStormlight() - data.getStormlight();
        if (needed <= 1.0f) {
            player.displayClientMessage(Component.literal("You are already brimming with Stormlight!").withStyle(ChatFormatting.AQUA), true);
            return;
        }

        float drawnTotal = 0.0f;
        for (int i = 0; i < player.getInventory().getContainerSize() && needed > 1.0f; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SphereItem sphereItem && SphereItem.isInfused(stack)) {
                float drew = drawFromStackInternal(data, stack, sphereItem, needed);
                drawnTotal += drew;
                needed -= drew;
            }
        }

        if (drawnTotal > 0.5f) {
            playDrawEffects(player, drawnTotal);
            syncToPlayer(player);
        } else {
            player.displayClientMessage(Component.literal("No infused spheres in your inventory! Wait for a Highstorm to recharge dun spheres.")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static boolean drawFromSingleStack(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof SphereItem sphereItem)) return false;
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        float needed = data.getMaxStormlight() - data.getStormlight();
        if (needed <= 1.0f) {
            player.displayClientMessage(Component.literal("You are already full of Stormlight!").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        float drew = drawFromStackInternal(data, stack, sphereItem, needed);
        if (drew > 0.5f) {
            playDrawEffects(player, drew);
            syncToPlayer(player);
            return true;
        }
        return false;
    }

    private static float drawFromStackInternal(StormlightData playerData, ItemStack stack, SphereItem item, float needed) {
        SphereData sphereData = SphereItem.getSphereData(stack);
        float available = sphereData.stormlight();
        if (available <= 0.5f) return 0.0f;

        float take = Math.min(needed, available);
        float added = playerData.addStormlight(take);
        // If multiple stacked identical spheres, split one sphere out so we only drain one at a time
        if (stack.getCount() > 1) {
            // Simple & clean: scale across the stack evenly or drain per sphere
            float perSphereDrain = added / stack.getCount();
            SphereItem.setSphereData(stack, sphereData.withStormlight(available - perSphereDrain, item.getDenomination()));
        } else {
            SphereItem.setSphereData(stack, sphereData.withStormlight(available - added, item.getDenomination()));
        }
        return added;
    }

    private static void playDrawEffects(ServerPlayer player, float drawn) {
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.5f);
        level.sendParticles(ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.1, player.getZ(),
                18, 0.45, 0.5, 0.45, 0.05);
        player.displayClientMessage(Component.literal(String.format("Drew %.0f Stormlight!", drawn))
                .withStyle(ChatFormatting.AQUA), true);
    }

    public static void cycleActiveSurge(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        boolean holdingHonorblade = ShardbladeItem.isHoldingJezrienHonorblade(player);
        if (data.getAvailableSurges(holdingHonorblade).isEmpty()) {
            player.displayClientMessage(Component.literal("No Surges unlocked yet. Swear your Second Ideal or wield Jezrien's Honorblade.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        data.cycleSurge(holdingHonorblade);
        Surge current = data.getActiveSurge(holdingHonorblade);
        if (current != null) {
            player.displayClientMessage(Component.literal("Active Surge: " + current.getDisplayName()
                    + " (" + current.getDescription() + ")").withStyle(ChatFormatting.AQUA), true);
        }
        syncToPlayer(player);
    }

    /**
     * Summons or dismisses a Living Radiant Shardblade (instant) or Bonded Dead Shardblade (10 heartbeats).
     */
    public static void toggleShardblade(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        ServerLevel level = player.serverLevel();

        // 1. If already holding a summoned living or bonded dead blade, dismiss it to mist!
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof ShardbladeItem blade) {
                ShardbladeData bData = ShardbladeItem.getBladeData(stack);
                if (blade.getBladeType().isLiving() || (blade.getBladeType().isDead() && bData.isBondedTo(player.getStringUUID()))) {
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.7f);
                    level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.1, player.getZ(),
                            18, 0.35, 0.4, 0.35, 0.04);
                    player.displayClientMessage(Component.literal("Dismissed " + blade.getBladeType().getDisplayName() + " into mist.")
                            .withStyle(ChatFormatting.AQUA), true);
                    syncToPlayer(player);
                    return;
                }
            }
        }

        // 2. Living Radiant Blade (Ideal 3+) — INSTANT summon!
        if (data.canSummonLivingBlade()) {
            ShardbladeType livingType = data.getLivingBladeType();
            Item bladeItem = ModItems.getShardbladeItem(livingType);
            if (bladeItem != null) {
                ItemStack bladeStack = new ItemStack(bladeItem);
                ShardbladeItem.setBladeData(bladeStack, new ShardbladeData(
                        player.getStringUUID(), player.getName().getString(), data.getBondedBladeGem(), true));
                placeInHandOrInventory(player, bladeStack);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.7f, 1.7f);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(),
                        26, 0.4, 0.6, 0.4, 0.08);
                player.displayClientMessage(Component.literal("Your spren crystallizes instantly into " + livingType.getDisplayName() + "!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                syncToPlayer(player);
                return;
            }
        }

        // 3. Bonded Dead Shardblade — 10-Heartbeat Summon!
        if (data.hasBondedDeadBlade()) {
            if (data.isSummoningBlade()) {
                data.cancelBladeSummon();
                player.displayClientMessage(Component.literal("Cancelled Shardblade summon.").withStyle(ChatFormatting.GRAY), true);
            } else {
                int ticks = StormlightConfig.DEAD_BLADE_SUMMON_TICKS.get();
                data.startBladeSummon(ticks);
                player.displayClientMessage(Component.literal("Summoning " + data.getBondedDeadBladeType().getDisplayName()
                        + "... (10 heartbeats)").withStyle(ChatFormatting.AQUA), true);
            }
            syncToPlayer(player);
            return;
        }

        player.displayClientMessage(Component.literal("You have no bonded Shardblade (bond a Dead Blade with a Polestone, or reach the 3rd Ideal).")
                .withStyle(ChatFormatting.GRAY), true);
    }

    /**
     * Shift+[B] for Windrunners at Ideal 3+: instantaneously shifts between Sylblade and Sylspear!
     */
    public static void shiftLivingBladeForm(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        if (data.getOrder() != RadiantOrder.WINDRUNNER || data.getIdealLevel() < 3) {
            player.displayClientMessage(Component.literal("Only 3rd Ideal Windrunners can morph between Sylblade and Sylspear.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        data.toggleLivingSpearForm();
        ShardbladeType newType = data.getLivingBladeType();
        Item newBladeItem = ModItems.getShardbladeItem(newType);

        // If currently holding Sylblade/Sylspear, morph it in-place!
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof ShardbladeItem blade
                    && (blade.getBladeType() == ShardbladeType.SYLBLADE || blade.getBladeType() == ShardbladeType.SYLSPEAR)) {
                ItemStack morphed = new ItemStack(newBladeItem);
                ShardbladeItem.setBladeData(morphed, ShardbladeItem.getBladeData(stack));
                player.getInventory().setItem(i, morphed);
                break;
            }
        }

        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.5f);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(),
                18, 0.35, 0.4, 0.35, 0.05);
        player.displayClientMessage(Component.literal("Syl shifts form into " + newType.getDisplayName() + "!")
                .withStyle(ChatFormatting.AQUA), true);
        syncToPlayer(player);
    }

    private static void completeDeadBladeSummon(ServerPlayer player, StormlightData data) {
        ShardbladeType type = data.getBondedDeadBladeType();
        if (type == null) return;
        Item bladeItem = ModItems.getShardbladeItem(type);
        if (bladeItem == null) return;

        ItemStack stack = new ItemStack(bladeItem);
        ShardbladeItem.setBladeData(stack, new ShardbladeData(
                player.getStringUUID(), player.getName().getString(), data.getBondedBladeGem(), true));
        placeInHandOrInventory(player, stack);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.8f);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.1, player.getZ(),
                24, 0.4, 0.5, 0.4, 0.06);
        player.displayClientMessage(Component.literal(type.getDisplayName() + " coalesces from mist into your hand!")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
    }

    private static void placeInHandOrInventory(ServerPlayer player, ItemStack stack) {
        if (player.getMainHandItem().isEmpty()) {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack);
        } else if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
    }

    /**
     * Mitigate incoming damage on players wearing powered Shardplate and crack plate on heavy hits.
     */
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (ShardplateArmorItem.countPoweredPieces(player) <= 0) return;

        boolean shardbladeHit = false;
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            shardbladeHit = attacker.getMainHandItem().getItem() instanceof ShardbladeItem;
        }

        float dmg = event.getNewDamage();
        if (dmg > 0.5f) {
            float mitigation = ShardplateArmorItem.absorbDamage(player, dmg, shardbladeHit);
            if (mitigation > 0.0f) {
                event.setNewDamage(dmg * (1.0f - mitigation));
            }
        }
    }

    /**
     * Dropping a summoned Living Blade or Bonded Dead Blade dissolves it cleanly back into mist.
     */
    public static void onItemToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!(stack.getItem() instanceof ShardbladeItem blade)) return;
        Player player = event.getPlayer();
        ShardbladeData bData = ShardbladeItem.getBladeData(stack);

        if (blade.getBladeType().isLiving() || (blade.getBladeType().isDead() && bData.isBondedTo(player.getStringUUID()))) {
            event.setCanceled(true);
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(),
                        16, 0.3, 0.3, 0.3, 0.04);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 0.8f);
            }
            player.displayClientMessage(Component.literal(blade.getBladeType().getDisplayName() + " dissolved back into mist.")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToPlayer(player);
            HighstormHandler.syncToPlayer(player);
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToPlayer(player);
            HighstormHandler.syncToPlayer(player);
        }
    }

    public static void onPlayerChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToPlayer(player);
            HighstormHandler.syncToPlayer(player);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        StormlightData data = player.getData(ModAttachments.STORMLIGHT.get());
        PacketDistributor.sendToPlayer(player, new SyncStormlightPayload(data));
    }
}
