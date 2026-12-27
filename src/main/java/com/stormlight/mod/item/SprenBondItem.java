package com.stormlight.mod.item;

import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.magic.OathHandler;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Spren-attuning focus (Honorspren Ribbon, Cryptic Pattern, Cultivationspren Vine).
 * Attracts the corresponding spren to begin the Nahel Bond and guide the player to the First Ideal.
 */
public class SprenBondItem extends Item {
    private final RadiantOrder order;

    public SprenBondItem(RadiantOrder order, Properties properties) {
        super(properties);
        this.order = order;
    }

    public RadiantOrder getOrder() {
        return order;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            StormlightData data = serverPlayer.getData(ModAttachments.STORMLIGHT.get());
            if (data.getOrder() == order) {
                OathHandler.sendOathGuidance(serverPlayer);
                return InteractionResultHolder.success(stack);
            }
            if (data.getOrder() != RadiantOrder.NONE && data.getIdealLevel() >= 1) {
                serverPlayer.sendSystemMessage(Component.literal("You are already bonded to a " + data.getOrder().getSprenName()
                        + " (" + data.getOrder().getDisplayName() + ").").withStyle(ChatFormatting.YELLOW));
                return InteractionResultHolder.fail(stack);
            }

            data.setOrder(order);
            data.setIdealLevel(0);
            StormlightHandler.syncToPlayer(serverPlayer);

            ServerLevel serverLevel = serverPlayer.serverLevel();
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    serverPlayer.getX(), serverPlayer.getY() + 1.4, serverPlayer.getZ(),
                    28, 0.6, 0.7, 0.6, 0.06);
            serverLevel.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.3f);

            serverPlayer.sendSystemMessage(Component.literal("A " + order.getSprenName()
                    + " dances around you, drawn by your spiritweb!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            OathHandler.sendOathGuidance(serverPlayer);

            if (!serverPlayer.isCreative()) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Attracts a " + order.getSprenName() + " (" + order.getDisplayName() + " Order)")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click to begin your Nahel Bond, then speak the Immortal Words in chat.")
                .withStyle(ChatFormatting.GRAY));
    }
}
