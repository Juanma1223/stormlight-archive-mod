package com.stormlight.mod.item;

import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.SphereDenomination;
import com.stormlight.mod.data.SphereData;
import com.stormlight.mod.magic.StormlightHandler;
import com.stormlight.mod.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Rosharan Sphere (Chip, Mark, or Broam) containing one of the Ten Polestones.
 * Holds Stormlight when infused by a Highstorm, and can be inhaled by right-clicking or pressing R.
 */
public class SphereItem extends Item {
    private final SphereDenomination denomination;

    public SphereItem(SphereDenomination denomination, Properties properties) {
        super(properties);
        this.denomination = denomination;
    }

    public SphereDenomination getDenomination() {
        return denomination;
    }

    public static SphereData getSphereData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SPHERE_DATA.get(), SphereData.dun(Polestone.DIAMOND));
    }

    public static void setSphereData(ItemStack stack, SphereData data) {
        stack.set(ModDataComponents.SPHERE_DATA.get(), data);
    }

    public static boolean isInfused(ItemStack stack) {
        return stack.getItem() instanceof SphereItem && getSphereData(stack).isInfused();
    }

    public static ItemStack createSphere(Item item, Polestone polestone, boolean infused) {
        ItemStack stack = new ItemStack(item);
        if (item instanceof SphereItem sphereItem) {
            setSphereData(stack, infused
                    ? SphereData.infused(polestone, sphereItem.getDenomination())
                    : SphereData.dun(polestone));
        }
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        SphereData data = getSphereData(stack);
        String state = data.isInfused() ? "Infused " : "Dun ";
        return Component.literal(state + data.polestone().getDisplayName() + " " + denomination.getDisplayName());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSphereData(stack).isInfused();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        SphereData data = getSphereData(stack);
        return data.isInfused() && data.stormlight() < denomination.getMaxStormlight();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * getSphereData(stack).getFillRatio(denomination));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return getSphereData(stack).polestone().getInfusedColor();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (isInfused(stack)) {
                boolean drew = StormlightHandler.drawFromSingleStack(serverPlayer, stack);
                if (drew) {
                    return InteractionResultHolder.success(stack);
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SphereData data = getSphereData(stack);
        if (data.isInfused()) {
            tooltip.add(Component.literal(String.format("Stormlight: %.0f / %.0f",
                    data.stormlight(), denomination.getMaxStormlight())).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Right-click or press [R] to breathe in Stormlight")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Dun — No Stormlight").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.literal("Leave exposed outdoors or in a Sphere Lantern during a Highstorm to infuse.")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
