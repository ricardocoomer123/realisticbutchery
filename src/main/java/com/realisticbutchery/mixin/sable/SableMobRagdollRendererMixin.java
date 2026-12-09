package com.realisticbutchery.mixin.sable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realisticbutchery.client.compat.sable.SableClientButcheryController;
import com.realisticbutchery.client.compat.sable.SableGeckoTorsoRenderer;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import dev.leo.sableplayerragdoll.mob.client.MobRagdollPartBlockEntityRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobRagdollPartBlockEntityRenderer.class, remap = false)
public abstract class SableMobRagdollRendererMixin {
    @Unique
    private static final ThreadLocal<Boolean> realisticbutchery$skipVillagerLayer =
            ThreadLocal.withInitial(() -> Boolean.FALSE);
    @Unique
    private static final ThreadLocal<MobRagdollPartBlockEntity> realisticbutchery$currentPart =
            new ThreadLocal<>();
    @Unique
    private static final ThreadLocal<Float> realisticbutchery$currentPartialTick =
            ThreadLocal.withInitial(() -> 0.0F);
    @Unique
    private static final ThreadLocal<MultiBufferSource> realisticbutchery$currentBufferSource =
            new ThreadLocal<>();

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/mob/block/entity/MobRagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"),
            require = 0
    )
    private void realisticbutchery$onPartRendered(
            MobRagdollPartBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        SableClientButcheryController.onPartRendered(blockEntity);
        realisticbutchery$skipVillagerLayer.set(SableClientButcheryController.isVillagerFlayed(blockEntity));
        realisticbutchery$currentPart.set(blockEntity);
        realisticbutchery$currentPartialTick.set(partialTick);
        realisticbutchery$currentBufferSource.set(bufferSource);
    }

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/mob/block/entity/MobRagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN"),
            require = 0
    )
    private void realisticbutchery$onPartRenderExit(
            MobRagdollPartBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        realisticbutchery$skipVillagerLayer.set(Boolean.FALSE);
        realisticbutchery$currentPart.remove();
        realisticbutchery$currentPartialTick.remove();
        realisticbutchery$currentBufferSource.remove();
        SableGeckoTorsoRenderer.renderLimbCutGuide(blockEntity, partialTick, poseStack, bufferSource);
    }

    @Inject(method = "renderReplay", at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticbutchery$replaceTorsoWithGeckoModel(
            MobRagdollPartBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SableGeckoTorsoRenderer.tryRenderTorso(blockEntity, partialTick, poseStack, bufferSource, packedLight)) {
            cir.setReturnValue(true);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(
            method = "renderReplay",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"
            ),
            require = 0
    )
    private void realisticbutchery$renderModelAndLimbGlow(
            EntityModel model,
            PoseStack poseStack,
            VertexConsumer buffer,
            int packedLight,
            int packedOverlay
    ) {
        model.renderToBuffer(poseStack, buffer, packedLight, packedOverlay);
        SableGeckoTorsoRenderer.renderLimbMeshGlow(
                realisticbutchery$currentPart.get(),
                model,
                realisticbutchery$currentPartialTick.get(),
                poseStack,
                realisticbutchery$currentBufferSource.get()
        );
    }

    @Inject(method = "createFallbackEntity", at = @At("RETURN"), require = 0)
    private static void realisticbutchery$applySyncedVillagerAndSheep(
            MobRagdollPartBlockEntity blockEntity,
            Minecraft minecraft,
            ResourceLocation entityTypeId,
            CallbackInfoReturnable<LivingEntity> cir
    ) {
        LivingEntity living = cir.getReturnValue();
        if (living != null) {
            SableClientButcheryController.applySyncedVillagerData(blockEntity, living);
        }
    }

    @Redirect(
            method = "renderReplay",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/leo/sableplayerragdoll/mob/block/entity/MobRagdollPartBlockEntity;texture()Lnet/minecraft/resources/ResourceLocation;"
            ),
            require = 0
    )
    private ResourceLocation realisticbutchery$resolveSkinnedTexture(MobRagdollPartBlockEntity blockEntity) {
        return SableClientButcheryController.resolveSkinnedTexture(blockEntity, blockEntity.texture());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(
            method = "renderReplay",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"
            ),
            require = 0
    )
    private void realisticbutchery$skipFlayedVillagerRobes(
            RenderLayer layer,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            Entity entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (realisticbutchery$skipVillagerLayer.get() && layer instanceof VillagerProfessionLayer) {
            return;
        }
        layer.render(poseStack, bufferSource, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
    }
}
