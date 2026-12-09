package com.realisticbutchery.client;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.client.particle.BloodDropletParticle;
import com.realisticbutchery.client.particle.BloodMistParticle;
import com.realisticbutchery.client.particle.FloatingFeatherParticle;
import com.realisticbutchery.client.render.AnimalHeadRenderLayer;
import com.realisticbutchery.client.render.CarcassRenderer;
import com.realisticbutchery.client.render.RealisticCampfireRenderer;
import com.realisticbutchery.registry.ModEntities;
import com.realisticbutchery.registry.ModItems;
import com.realisticbutchery.registry.ModParticles;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = RealisticButcheryMod.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CHICKEN_CARCASS.get(), ctx -> new CarcassRenderer<>(ctx, CarcassSpecies.CHICKEN));
        event.registerEntityRenderer(ModEntities.PIG_CARCASS.get(), ctx -> new CarcassRenderer<>(ctx, CarcassSpecies.PIG));
        event.registerEntityRenderer(ModEntities.COW_CARCASS.get(), ctx -> new CarcassRenderer<>(ctx, CarcassSpecies.COW));
        event.registerEntityRenderer(ModEntities.SHEEP_CARCASS.get(), ctx -> new CarcassRenderer<>(ctx, CarcassSpecies.SHEEP));
        event.registerEntityRenderer(ModEntities.UNIVERSAL_CARCASS.get(), CarcassRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityType.CAMPFIRE, RealisticCampfireRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FLOATING_FEATHER.get(), FloatingFeatherParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_DROPLET.get(), BloodDropletParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_MIST.get(), BloodMistParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new ButcherKnifeClientExtensions(), ModItems.BUTCHER_KNIFE.get());
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new AnimalHeadRenderLayer<>(playerRenderer, event.getEntityModels()));
            }
        }
        if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer standRenderer) {
            standRenderer.addLayer(new AnimalHeadRenderLayer<>(standRenderer, event.getEntityModels()));
        }
    }
}
