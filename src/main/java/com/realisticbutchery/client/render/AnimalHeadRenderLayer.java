package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.item.AnimalHeadItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the actual vanilla animal head {@link ModelPart}s at exact 1:1 in-game animal size
 * directly onto players (and armor stands) wearing an {@link AnimalHeadItem}.
 */
public class AnimalHeadRenderLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel>
        extends RenderLayer<T, M> {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final float INV_PLAYER_SCALE = 1.0F / 0.9375F;

    private static final ResourceLocation TEX_COW =
            ResourceLocation.withDefaultNamespace("textures/entity/cow/cow.png");
    private static final ResourceLocation TEX_PIG =
            ResourceLocation.withDefaultNamespace("textures/entity/pig/pig.png");
    private static final ResourceLocation TEX_SHEEP =
            ResourceLocation.withDefaultNamespace("textures/entity/sheep/sheep.png");
    private static final ResourceLocation TEX_SHEEP_FUR =
            ResourceLocation.withDefaultNamespace("textures/entity/sheep/sheep_fur.png");
    private static final ResourceLocation TEX_CHICKEN =
            ResourceLocation.withDefaultNamespace("textures/entity/chicken.png");

    private final ModelPart cowHead;
    private final ModelPart pigHead;
    private final ModelPart sheepHead;
    private final ModelPart sheepFurHead;
    private final ModelPart chickenHead;
    private final ModelPart chickenBeak;
    private final ModelPart chickenWattle;

    public AnimalHeadRenderLayer(RenderLayerParent<T, M> renderer, EntityModelSet modelSet) {
        super(renderer);
        this.cowHead = modelSet.bakeLayer(ModelLayers.COW).getChild("head");
        this.pigHead = modelSet.bakeLayer(ModelLayers.PIG).getChild("head");
        this.sheepHead = modelSet.bakeLayer(ModelLayers.SHEEP).getChild("head");
        this.sheepFurHead = modelSet.bakeLayer(ModelLayers.SHEEP_FUR).getChild("head");
        ModelPart chickenRoot = modelSet.bakeLayer(ModelLayers.CHICKEN);
        this.chickenHead = chickenRoot.getChild("head");
        this.chickenBeak = chickenRoot.getChild("beak");
        this.chickenWattle = chickenRoot.getChild("red_thing");
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        ItemStack headStack = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (!(headStack.getItem() instanceof AnimalHeadItem headItem) || entity.isInvisible()) {
            return;
        }

        poseStack.pushPose();
        this.getParentModel().getHead().translateAndRotate(poseStack);
        if (entity instanceof Player) {
            poseStack.scale(INV_PLAYER_SCALE, INV_PLAYER_SCALE, INV_PLAYER_SCALE);
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);

        CarcassSpecies sp = headItem.getSpecies();
        if (sp == CarcassSpecies.COW) {
            resetPart(this.cowHead);
            poseStack.translate(0.0F, -4.0F * PIXEL, 2.5F * PIXEL);
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_COW));
            this.cowHead.render(poseStack, vc, packedLight, overlay);
        } else if (sp == CarcassSpecies.PIG) {
            resetPart(this.pigHead);
            poseStack.translate(0.0F, -4.0F * PIXEL, 4.0F * PIXEL);
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_PIG));
            this.pigHead.render(poseStack, vc, packedLight, overlay);
        } else if (sp == CarcassSpecies.SHEEP) {
            resetPart(this.sheepHead);
            resetPart(this.sheepFurHead);
            poseStack.translate(0.0F, -2.2F * PIXEL, 2.0F * PIXEL);
            VertexConsumer skinVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_SHEEP));
            this.sheepHead.render(poseStack, skinVc, packedLight, overlay);

            int woolArgb = 0xFF000000 | (Sheep.getColor(AnimalHeadItem.getWoolColor(headStack)) & 0x00FFFFFF);
            VertexConsumer furVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_SHEEP_FUR));
            this.sheepFurHead.render(poseStack, furVc, packedLight, overlay, woolArgb);
        } else if (sp == CarcassSpecies.CHICKEN) {
            resetPart(this.chickenHead);
            resetPart(this.chickenBeak);
            resetPart(this.chickenWattle);
            poseStack.translate(0.0F, 0.0F, 0.5F * PIXEL);
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_CHICKEN));
            this.chickenHead.render(poseStack, vc, packedLight, overlay);
            this.chickenBeak.render(poseStack, vc, packedLight, overlay);
            this.chickenWattle.render(poseStack, vc, packedLight, overlay);
        }

        poseStack.popPose();
    }

    private static void resetPart(ModelPart part) {
        part.setPos(0.0F, 0.0F, 0.0F);
        part.setRotation(0.0F, 0.0F, 0.0F);
    }
}
