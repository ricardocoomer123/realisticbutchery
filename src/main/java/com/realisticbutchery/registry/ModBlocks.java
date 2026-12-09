package com.realisticbutchery.registry;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.block.WholeRoastChickenBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RealisticButcheryMod.MOD_ID);

    public static final DeferredBlock<WholeRoastChickenBlock> WHOLE_ROAST_CHICKEN = BLOCKS.register(
            "whole_roast_chicken",
            () -> new WholeRoastChickenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion())
    );

    private ModBlocks() {
    }
}
