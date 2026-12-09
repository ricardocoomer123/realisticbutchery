package com.realisticbutchery.client.model;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.client.ProceduralDeathAnimator;
import com.realisticbutchery.client.render.DynamicSkinnedTextureCompositor;
import com.realisticbutchery.client.render.VillagerCarcassTextureCompositor;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Parameterized GeckoLib model for any {@link AbstractCarcassEntity}, supporting both
 * dedicated core 4 farm animals and all 78 remaining Minecraft 1.21.1 mobs via dynamic
 * geometry, shared rig animation, and variant vanilla texture resolution.
 */
public class CarcassGeoModel<T extends AbstractCarcassEntity> extends DefaultedEntityGeoModel<T> {
    private final CarcassSpecies fixedSpecies;
    private final ResourceLocation singleTexture;
    private final ResourceLocation[] stageTextures;

    public CarcassGeoModel(CarcassSpecies species) {
        super(ResourceLocation.fromNamespaceAndPath(
                RealisticButcheryMod.MOD_ID,
                species != null ? species.geoModelId : "humanoid_carcass"
        ));
        this.fixedSpecies = species;
        if (species != null && species.legacyDedicated) {
            this.singleTexture = ResourceLocation.fromNamespaceAndPath(
                    RealisticButcheryMod.MOD_ID,
                    "textures/entity/" + species.id + "_carcass.png"
            );
            if (species.hasPrepStage()) {
                int count = species.prepZones().size() + 1;
                this.stageTextures = new ResourceLocation[count];
                for (int i = 0; i < count; i++) {
                    this.stageTextures[i] = ResourceLocation.fromNamespaceAndPath(
                            RealisticButcheryMod.MOD_ID,
                            "textures/entity/" + species.id + "_carcass_" + i + ".png"
                    );
                }
            } else {
                this.stageTextures = null;
            }
        } else {
            this.singleTexture = null;
            this.stageTextures = null;
        }
    }

    @Override
    public ResourceLocation getModelResource(T animatable) {
        String geoId = (animatable instanceof UniversalCarcassEntity universal)
                ? universal.getResolvedGeoModelId()
                : (animatable != null ? animatable.getSpecies() : this.fixedSpecies).geoModelId;
        return ResourceLocation.fromNamespaceAndPath(
                RealisticButcheryMod.MOD_ID,
                "geo/" + geoId + ".geo.json"
        );
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        CarcassSpecies sp = animatable != null ? animatable.getSpecies() : this.fixedSpecies;
        return ResourceLocation.fromNamespaceAndPath(
                RealisticButcheryMod.MOD_ID,
                "animations/" + sp.animationId + ".animation.json"
        );
    }

    @Override
    public ResourceLocation buildFormattedModelPath(ResourceLocation basePath) {
        return basePath.withPath("geo/" + basePath.getPath() + ".geo.json");
    }

    @Override
    public ResourceLocation buildFormattedAnimationPath(ResourceLocation basePath) {
        return basePath.withPath("animations/" + basePath.getPath() + ".animation.json");
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        if (animatable instanceof UniversalCarcassEntity universal) {
            CarcassSpecies sp = universal.getSpecies();
            String spId = sp.id;
            if (sp.prepType == CarcassSpecies.PrepType.HIDE) {
                return DynamicSkinnedTextureCompositor.getOrBuildTexture(universal);
            }
            if ("villager".equals(spId) || "zombie_villager".equals(spId)) {
                return VillagerCarcassTextureCompositor.getOrBuildTexture(universal);
            }
            return universal.getResolvedVanillaTexture();
        }
        if (this.stageTextures != null && animatable != null) {
            int stage = Mth.clamp(animatable.getPrepStage(), 0, this.stageTextures.length - 1);
            return this.stageTextures[stage];
        }
        return this.singleTexture != null ? this.singleTexture : animatable.getSpecies().defaultTexture;
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture) {
        if (animatable != null && "slime".equals(animatable.getSpecies().id)) {
            return RenderType.entityTranslucent(texture);
        }
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        ProceduralDeathAnimator.apply(this, animatable, animationState.getPartialTick());
    }
}
