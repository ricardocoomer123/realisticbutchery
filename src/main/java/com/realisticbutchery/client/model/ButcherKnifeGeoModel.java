package com.realisticbutchery.client.model;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.item.ButcherKnifeItem;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

public class ButcherKnifeGeoModel extends DefaultedItemGeoModel<ButcherKnifeItem> {
    public ButcherKnifeGeoModel() {
        super(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "butcher_knife"));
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
    public RenderType getRenderType(ButcherKnifeItem animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
