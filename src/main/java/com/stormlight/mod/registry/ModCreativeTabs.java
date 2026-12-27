package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.item.SphereItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StormlightMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STORMLIGHT_TAB =
            CREATIVE_TABS.register("stormlight_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stormlight"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> SphereItem.createSphere(ModItems.SPHERE_BROAM.get(), Polestone.SAPPHIRE, true))
                    .displayItems((params, output) -> {
                        // 3D Shardblades & Honorblade
                        for (ShardbladeType type : ShardbladeType.values()) {
                            output.accept(ModItems.SHARDBLADES.get(type).get());
                        }
                        // Shardplate
                        output.accept(ModItems.SHARDPLATE_HELM.get());
                        output.accept(ModItems.SHARDPLATE_CUIRASS.get());
                        output.accept(ModItems.SHARDPLATE_GREAVES.get());
                        output.accept(ModItems.SHARDPLATE_SABATONS.get());

                        // Spren Bond Focuses
                        output.accept(ModItems.HONORSPREN_RIBBON.get());
                        output.accept(ModItems.CRYPTIC_PATTERN.get());
                        output.accept(ModItems.CULTIVATIONSPREN_VINE.get());

                        // Blocks
                        output.accept(ModItems.SPHERE_LANTERN.get());
                        output.accept(ModItems.POLESTONE_ORE.get());
                        output.accept(ModItems.DEEPSLATE_POLESTONE_ORE.get());

                        // Infused Broams, Marks, Chips (selected iconic polestones + all polestones)
                        for (Polestone p : Polestone.values()) {
                            output.accept(SphereItem.createSphere(ModItems.SPHERE_BROAM.get(), p, true));
                        }
                        for (Polestone p : Polestone.values()) {
                            output.accept(SphereItem.createSphere(ModItems.SPHERE_MARK.get(), p, true));
                        }
                        output.accept(SphereItem.createSphere(ModItems.SPHERE_CHIP.get(), Polestone.DIAMOND, true));
                        output.accept(SphereItem.createSphere(ModItems.SPHERE_BROAM.get(), Polestone.DIAMOND, false));
                        output.accept(SphereItem.createSphere(ModItems.SPHERE_MARK.get(), Polestone.EMERALD, false));

                        // Cut Polestones
                        for (Polestone p : Polestone.values()) {
                            output.accept(ModItems.POLESTONE_ITEMS.get(p).get());
                        }
                    })
                    .build());

    private ModCreativeTabs() {}
}
