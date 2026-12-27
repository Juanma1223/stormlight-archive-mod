package com.stormlight.mod.registry;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.block.SphereLanternBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StormlightMod.MODID);

    public static final DeferredBlock<SphereLanternBlock> SPHERE_LANTERN = BLOCKS.register(
            "sphere_lantern",
            () -> new SphereLanternBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(SphereLanternBlock.INFUSED) ? 15 : 0))
    );

    public static final DeferredBlock<Block> POLESTONE_ORE = BLOCKS.register(
            "polestone_ore",
            () -> new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0f, 3.0f)
                    .sound(SoundType.STONE))
    );

    public static final DeferredBlock<Block> DEEPSLATE_POLESTONE_ORE = BLOCKS.register(
            "deepslate_polestone_ore",
            () -> new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5f, 3.0f)
                    .sound(SoundType.DEEPSLATE))
    );

    private ModBlocks() {}
}
