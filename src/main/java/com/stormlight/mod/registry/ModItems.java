package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.core.Polestone;
import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.core.SphereDenomination;
import com.stormlight.mod.item.PolestoneItem;
import com.stormlight.mod.item.ShardbladeItem;
import com.stormlight.mod.item.ShardplateArmorItem;
import com.stormlight.mod.item.SphereItem;
import com.stormlight.mod.item.SprenBondItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StormlightMod.MODID);

    // Block items
    public static final DeferredItem<BlockItem> SPHERE_LANTERN =
            ITEMS.registerSimpleBlockItem("sphere_lantern", ModBlocks.SPHERE_LANTERN);
    public static final DeferredItem<BlockItem> POLESTONE_ORE =
            ITEMS.registerSimpleBlockItem("polestone_ore", ModBlocks.POLESTONE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_POLESTONE_ORE =
            ITEMS.registerSimpleBlockItem("deepslate_polestone_ore", ModBlocks.DEEPSLATE_POLESTONE_ORE);

    // Ten Rosharan Polestones
    public static final Map<Polestone, DeferredItem<PolestoneItem>> POLESTONE_ITEMS = new EnumMap<>(Polestone.class);

    static {
        for (Polestone p : Polestone.values()) {
            POLESTONE_ITEMS.put(p, ITEMS.register(p.getId() + "_polestone",
                    () -> new PolestoneItem(p, new Item.Properties())));
        }
    }

    // Rosharan Spheres (Chip, Mark, Broam)
    public static final DeferredItem<SphereItem> SPHERE_CHIP = ITEMS.register("sphere_chip",
            () -> new SphereItem(SphereDenomination.CHIP, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<SphereItem> SPHERE_MARK = ITEMS.register("sphere_mark",
            () -> new SphereItem(SphereDenomination.MARK, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<SphereItem> SPHERE_BROAM = ITEMS.register("sphere_broam",
            () -> new SphereItem(SphereDenomination.BROAM, new Item.Properties().stacksTo(16)));

    // Spren-attuning focuses (for attracting Honorspren, Cryptics, Cultivationspren)
    public static final DeferredItem<SprenBondItem> HONORSPREN_RIBBON = ITEMS.register("honorspren_ribbon",
            () -> new SprenBondItem(RadiantOrder.WINDRUNNER, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SprenBondItem> CRYPTIC_PATTERN = ITEMS.register("cryptic_pattern",
            () -> new SprenBondItem(RadiantOrder.LIGHTWEAVER, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SprenBondItem> CULTIVATIONSPREN_VINE = ITEMS.register("cultivationspren_vine",
            () -> new SprenBondItem(RadiantOrder.EDGEDANCER, new Item.Properties().stacksTo(1)));

    // 3D Shardblades, Living Radiant Blades & Jezrien's Honorblade
    public static final Map<ShardbladeType, DeferredItem<ShardbladeItem>> SHARDBLADES = new EnumMap<>(ShardbladeType.class);

    static {
        for (ShardbladeType type : ShardbladeType.values()) {
            SHARDBLADES.put(type, ITEMS.register(type.getId(),
                    () -> new ShardbladeItem(type, new Item.Properties())));
        }
    }

    // Shardplate Armor Set
    public static final DeferredItem<ShardplateArmorItem> SHARDPLATE_HELM = ITEMS.register("shardplate_helm",
            () -> new ShardplateArmorItem(ModArmorMaterials.SHARDPLATE, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final DeferredItem<ShardplateArmorItem> SHARDPLATE_CUIRASS = ITEMS.register("shardplate_cuirass",
            () -> new ShardplateArmorItem(ModArmorMaterials.SHARDPLATE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final DeferredItem<ShardplateArmorItem> SHARDPLATE_GREAVES = ITEMS.register("shardplate_greaves",
            () -> new ShardplateArmorItem(ModArmorMaterials.SHARDPLATE, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final DeferredItem<ShardplateArmorItem> SHARDPLATE_SABATONS = ITEMS.register("shardplate_sabatons",
            () -> new ShardplateArmorItem(ModArmorMaterials.SHARDPLATE, ArmorItem.Type.BOOTS, new Item.Properties()));

    public static Item getShardbladeItem(ShardbladeType type) {
        if (type == null) return null;
        DeferredItem<ShardbladeItem> holder = SHARDBLADES.get(type);
        return holder != null ? holder.get() : null;
    }

    private ModItems() {}
}
