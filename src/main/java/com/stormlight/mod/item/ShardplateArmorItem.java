package com.stormlight.mod.item;

import com.stormlight.mod.data.ShardplateData;
import com.stormlight.mod.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Stormlight-powered Shardplate armor piece.
 * Grants immense protection, superhuman strength, speed, and chasm-leaping agility when powered.
 * Cracks under heavy blows (especially Shardblade strikes) and regrows using Stormlight.
 */
public class ShardplateArmorItem extends ArmorItem {
    public ShardplateArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties.stacksTo(1));
    }

    public static ShardplateData getPlateData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SHARDPLATE_DATA.get(), ShardplateData.FULL);
    }

    public static void setPlateData(ItemStack stack, ShardplateData data) {
        stack.set(ModDataComponents.SHARDPLATE_DATA.get(), data);
    }

    public static boolean isWearingAnyShardplate(Player player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (armor.getItem() instanceof ShardplateArmorItem) return true;
        }
        return false;
    }

    public static int countPoweredPieces(Player player) {
        int count = 0;
        for (ItemStack armor : player.getArmorSlots()) {
            if (armor.getItem() instanceof ShardplateArmorItem && getPlateData(armor).isPowered()) {
                count++;
            }
        }
        return count;
    }

    public static boolean isWearingFullPoweredPlate(Player player) {
        return countPoweredPieces(player) >= 4;
    }

    /**
     * Absorbs incoming damage into a worn Shardplate piece, cracking or shattering it on heavy blows.
     * Returns the fraction of damage mitigated (0.0 to 0.70).
     */
    public static float absorbDamage(Player player, float incomingDamage, boolean shardbladeStrike) {
        EquipmentSlot[] slots = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
        ItemStack chosen = ItemStack.EMPTY;
        for (EquipmentSlot slot : slots) {
            ItemStack candidate = player.getItemBySlot(slot);
            if (candidate.getItem() instanceof ShardplateArmorItem && getPlateData(candidate).isPowered()) {
                chosen = candidate;
                break;
            }
        }
        if (chosen.isEmpty()) return 0.0f;

        ShardplateData before = getPlateData(chosen);
        float integrityLoss = incomingDamage * (shardbladeStrike ? 3.2f : 1.1f);
        ShardplateData after = before.damage(integrityLoss);
        setPlateData(chosen, after);

        if (player.level() instanceof ServerLevel level) {
            if (!before.isShattered() && after.isShattered()) {
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4f, 0.7f);
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.7, 0.5, 0.12);
                player.displayClientMessage(Component.literal("A piece of your Shardplate SHATTERED! Feed it Stormlight to regrow.")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            } else if (!before.isCracked() && after.isCracked()) {
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1f, 0.9f);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 14, 0.4, 0.5, 0.4, 0.06);
                player.displayClientMessage(Component.literal("Your Shardplate cracked and is leaking Stormlight!")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
        }

        // Powered Shardplate mitigates massive damage (slightly less vs Shardblades)
        return shardbladeStrike ? 0.45f : 0.65f;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        ShardplateData data = getPlateData(stack);
        return data.integrity() < data.maxIntegrity();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * getPlateData(stack).integrityRatio());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        ShardplateData data = getPlateData(stack);
        if (data.isShattered()) return 0x808080;
        if (data.isCracked()) return 0xFF9933;
        return 0x5CE1FF;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false; // Uses Stormlight integrity instead of vanilla durability breaking
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ShardplateData data = getPlateData(stack);
        String status = data.isShattered() ? "SHATTERED" : (data.isCracked() ? "CRACKED" : "INTACT");
        ChatFormatting statusColor = data.isShattered() ? ChatFormatting.RED
                : (data.isCracked() ? ChatFormatting.YELLOW : ChatFormatting.AQUA);

        tooltip.add(Component.literal(String.format("Plate Integrity: %.0f%% [%s]",
                data.integrityRatio() * 100.0f, status)).withStyle(statusColor));
        tooltip.add(Component.literal(String.format("Gemstone Charge: %.0f / %.0f",
                data.stormlightCharge(), ShardplateData.DEFAULT_MAX_CHARGE)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Full powered set grants Strength, Speed & Chasm-Leap Jump Boost")
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.literal("Damaged plate regrows automatically from your Stormlight or infused spheres.")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Note: Dead Shardplate interferes with Radiant Surgebinding.")
                .withStyle(ChatFormatting.DARK_RED));
    }
}
