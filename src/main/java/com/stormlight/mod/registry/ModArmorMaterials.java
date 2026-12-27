package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.core.Polestone;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, StormlightMod.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SHARDPLATE =
            ARMOR_MATERIALS.register("shardplate", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 4);
                        map.put(ArmorItem.Type.LEGGINGS, 7);
                        map.put(ArmorItem.Type.CHESTPLATE, 9);
                        map.put(ArmorItem.Type.HELMET, 4);
                        map.put(ArmorItem.Type.BODY, 12);
                    }),
                    20,
                    SoundEvents.ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.of(ModItems.POLESTONE_ITEMS.get(Polestone.EMERALD).get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "shardplate"))),
                    4.0F,
                    0.25F
            ));

    private ModArmorMaterials() {}
}
