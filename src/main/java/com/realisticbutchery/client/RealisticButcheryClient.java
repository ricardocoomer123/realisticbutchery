package com.realisticbutchery.client;

import com.realisticbutchery.RealisticButcheryMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only mod entrypoint for registering the NeoForge configuration screen.
 */
@Mod(value = RealisticButcheryMod.MOD_ID, dist = Dist.CLIENT)
public final class RealisticButcheryClient {
    public RealisticButcheryClient(ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
