package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.client.model.ButcherKnifeGeoModel;
import com.realisticbutchery.item.ButcherKnifeItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class ButcherKnifeGeoRenderer extends GeoItemRenderer<ButcherKnifeItem> {
    private static final ResourceLocation TEX_BLADE_BLOOD =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/blade_blood.png");

    public ButcherKnifeGeoRenderer() {
        super(new ButcherKnifeGeoModel());
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            ButcherKnifeItem animatable,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);

        if (!isReRender) {
            if (this.renderPerspective == ItemDisplayContext.GUI || this.renderPerspective == ItemDisplayContext.FIXED) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(38.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
                poseStack.translate(0.0F, 0.06F, 0.28F);
            } else if (this.renderPerspective == ItemDisplayContext.GROUND) {
                poseStack.translate(0.0F, 0.14F, 0.28F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            }
        }
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            ButcherKnifeItem animatable,
            GeoBone bone,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);

        if (!isReRender && bone.getName().equals("blade") && this.currentItemStack != null) {
            float blood = ButcherKnifeItem.getBloodiness(this.currentItemStack);
            if (blood > 0.01F) {
                renderBladeBloodSheen(poseStack, bufferSource, blood, packedLight, packedOverlay);
            }
        }
    }

    private static void renderBladeBloodSheen(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float blood,
            int packedLight,
            int packedOverlay
    ) {
        VertexConsumer bloodConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEX_BLADE_BLOOD));
        PoseStack.Pose pose = poseStack.last();
        float alpha = Math.min(0.85F, 0.78F * blood);

        float xSide = 0.022F;
        float yTop = -0.105F;
        float yBot = -0.212F;
        float zFront = -0.795F;
        float zBack = -0.165F;

        // Right face crimson sheen
        addBloodQuad(pose, bloodConsumer,
                xSide, yBot, zFront,
                xSide, yBot, zBack,
                xSide, yTop, zBack,
                xSide, yTop, zFront,
                1.0F, 0.0F, 0.0F, alpha, packedLight, packedOverlay);

        // Left face crimson sheen
        addBloodQuad(pose, bloodConsumer,
                -xSide, yBot, zBack,
                -xSide, yBot, zFront,
                -xSide, yTop, zFront,
                -xSide, yTop, zBack,
                -1.0F, 0.0F, 0.0F, alpha, packedLight, packedOverlay);
    }

    private static void addBloodQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float alpha,
            int light,
            int overlay
    ) {
        consumer.addVertex(pose, x0, y0, z0).setColor(0.82F, 0.08F, 0.10F, alpha).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x1, y1, z1).setColor(0.82F, 0.08F, 0.10F, alpha).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x2, y2, z2).setColor(0.68F, 0.04F, 0.06F, alpha).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x3, y3, z3).setColor(0.68F, 0.04F, 0.06F, alpha).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
