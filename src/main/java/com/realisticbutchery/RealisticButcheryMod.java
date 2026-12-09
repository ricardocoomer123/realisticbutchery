package com.realisticbutchery;

import com.realisticbutchery.config.ButcheryClientConfig;
import com.realisticbutchery.network.ModNetworking;
import com.realisticbutchery.registry.ModBlocks;
import com.realisticbutchery.registry.ModCreativeTabs;
import com.realisticbutchery.registry.ModEntities;
import com.realisticbutchery.registry.ModGameRules;
import com.realisticbutchery.registry.ModItems;
import com.realisticbutchery.registry.ModParticles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(RealisticButcheryMod.MOD_ID)
public class RealisticButcheryMod {
    public static final String MOD_ID = "realisticbutchery";

    public RealisticButcheryMod(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModGameRules.init();

        modContainer.registerConfig(ModConfig.Type.CLIENT, ButcheryClientConfig.SPEC);
        modEventBus.addListener(ModNetworking::registerPayloads);
    }
}
