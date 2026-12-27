package com.stormlight.mod.world;

import com.stormlight.mod.core.ShardbladeType;
import com.stormlight.mod.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.event.LootTableLoadEvent;

/**
 * Injects rare Dead Shardblades, Shardplate pieces, and Jezrien's Honorblade into high-tier dungeon chests.
 */
public final class ModLootHandler {
    private ModLootHandler() {}

    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation id = event.getName();

        boolean highTierChest = id.equals(BuiltInLootTables.ANCIENT_CITY.location())
                || id.equals(BuiltInLootTables.END_CITY_TREASURE.location())
                || id.equals(BuiltInLootTables.BASTION_TREASURE.location())
                || id.equals(BuiltInLootTables.STRONGHOLD_CORRIDOR.location());

        if (!highTierChest) return;

        LootPool shardPool = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(0.14f))
                .add(LootItem.lootTableItem(ModItems.SHARDBLADES.get(ShardbladeType.ALETHI_BLADE).get()).setWeight(4))
                .add(LootItem.lootTableItem(ModItems.SHARDBLADES.get(ShardbladeType.OATHBRINGER).get()).setWeight(2))
                .add(LootItem.lootTableItem(ModItems.SHARDBLADES.get(ShardbladeType.SUNRAISER).get()).setWeight(2))
                .add(LootItem.lootTableItem(ModItems.SHARDBLADES.get(ShardbladeType.JEZRIEN_HONORBLADE).get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.SHARDPLATE_HELM.get()).setWeight(3))
                .add(LootItem.lootTableItem(ModItems.SHARDPLATE_CUIRASS.get()).setWeight(3))
                .add(LootItem.lootTableItem(ModItems.SHARDPLATE_GREAVES.get()).setWeight(3))
                .add(LootItem.lootTableItem(ModItems.SHARDPLATE_SABATONS.get()).setWeight(3))
                .build();

        event.getTable().addPool(shardPool);
    }
}
