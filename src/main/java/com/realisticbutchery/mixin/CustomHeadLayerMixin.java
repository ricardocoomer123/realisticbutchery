package com.realisticbutchery.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticbutchery.item.AnimalHeadItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses vanilla flat-item / shrunk-head rendering in {@link CustomHeadLayer}
 * when wearing a RealisticButchery {@link AnimalHeadItem}, so {@code AnimalHeadRenderLayer}
 * replaces the head cleanly at 1:1 in-game animal size.
 */
@Mixin(CustomHeadLayer.class)
public class CustomHeadLayerMixin {
    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void realisticbutchery$skipDefaultItemHead(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            LivingEntity livingEntity,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (livingEntity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof AnimalHeadItem) {
            ci.cancel();
        }
    }
}
