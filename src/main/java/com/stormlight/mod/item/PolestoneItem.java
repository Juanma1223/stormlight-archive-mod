package com.stormlight.mod.item;

import com.stormlight.mod.core.Polestone;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A cut Rosharan Polestone gemstone used for crafting Spheres and bonding Dead Shardblades.
 */
public class PolestoneItem extends Item {
    private final Polestone polestone;

    public PolestoneItem(Polestone polestone, Properties properties) {
        super(properties);
        this.polestone = polestone;
    }

    public Polestone getPolestone() {
        return polestone;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Rosharan Polestone — " + polestone.getDisplayName())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Encase in glass to craft spheres, or set in a dead Shardblade's pommel.")
                .withStyle(ChatFormatting.GRAY));
    }
}
