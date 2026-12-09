package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassDeathAnimation;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.client.ClientButcheryGestureController;
import com.realisticbutchery.client.model.CarcassGeoModel;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.entity.SheepCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtil;

import java.util.List;

/**
 * Unified GeckoLib renderer for all RealisticButchery carcasses, supporting live bone OBB matrix
 * caching, progressive ground blood pools, 3D catenary Lead rope dragging, bone-tracked
 * surgical cut gashes, preparation zone halos, sheep wool DyeColor tinting, and slash trails.
 */
public class CarcassRenderer<T extends AbstractCarcassEntity> extends GeoEntityRenderer<T> {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final ResourceLocation TEX_CUT_GUIDE =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/cut_guide.png");
    private static final ResourceLocation TEX_PART_HIGHLIGHT =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/part_highlight.png");
    private static final ResourceLocation TEX_SLASH_TRAIL =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/slash_trail.png");
    private static final ResourceLocation TEX_BLOOD_POOL =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/blood_pool.png");

    private final CarcassSpecies fixedSpecies;

    public CarcassRenderer(EntityRendererProvider.Context context) {
        this(context, null);
    }

    public CarcassRenderer(EntityRendererProvider.Context context, CarcassSpecies species) {
        super(context, new CarcassGeoModel<>(species));
        this.fixedSpecies = species;
        this.shadowRadius = species != null ? species.shadowRadius : 0.45F;
    }

    private CarcassSpecies resolveSpecies(T animatable) {
        return animatable != null ? animatable.getSpecies() : this.fixedSpecies;
    }

    @Override
    protected void applyRotations(
            T animatable,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTick,
            float nativeScale
    ) {
        float lerpedYaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - lerpedYaw));
        float totalScale = animatable.getVisualTotalScale();
        if (totalScale != 1.0F) {
            poseStack.scale(totalScale, totalScale, totalScale);
        }
    }

    @Override
    public int getPackedOverlay(T animatable, float u, float partialTick) {
        boolean hurtFlash = !animatable.isSettled() && animatable.getDeathTicks() < 5;
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(hurtFlash));
    }

    @Override
    public void render(
            T entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        CarcassSpecies sp = resolveSpecies(entity);
        this.shadowRadius = sp.shadowRadius * entity.getVisualTotalScale();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        CarcassOrganRenderer.renderOrgans(entity, partialTick, poseStack, bufferSource, packedLight);

        if (sp.tissueType.hasBloodPool && entity.getBloodLevel() > 0.02F) {
            renderGroundBloodPool(entity, sp, partialTick, poseStack, bufferSource, packedLight);
        }

        if (entity.getLeashHolderId() != -1
                && entity.level() != null
                && entity.level().getEntity(entity.getLeashHolderId()) instanceof Player holder) {
            renderLeadRope(entity, sp, holder, partialTick, poseStack, bufferSource, packedLight);
        }

        if (entity.isReadyForButchery() && entity.isPrepared()) {
            PartSpec targeted = ClientButcheryGestureController.getHighlightedPart(entity.getId());
            float cutProgress = ClientButcheryGestureController.getCutProgressForEntity(entity.getId(), partialTick);
            if (targeted != null && entity.isPartUnlocked(targeted) && cutProgress > 0.02F) {
                renderVolumetricCutGuide(entity, targeted, cutProgress, partialTick, poseStack, bufferSource);
            }
        } else if (entity.isReadyForButchery() && !entity.isPrepared() && sp.prepType == CarcassSpecies.PrepType.HIDE) {
            renderLiveSkinningDetails(entity, sp, partialTick, poseStack, bufferSource, packedLight);
        }

        List<ClientButcheryGestureController.SlashTrail> trails = ClientButcheryGestureController.getTrailsForCarcass(entity.getId());
        if (!trails.isEmpty()) {
            renderSlashTrails(entity, sp, trails, partialTick, poseStack, bufferSource);
        }
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            T animatable,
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
        CarcassSpecies sp = resolveSpecies(animatable);
        String name = bone.getName();
        bone.setHidden(shouldHideBone(animatable, sp, name));
        boolean concealedRib = isConcealedUniversalRib(animatable, sp, name);
        boolean tracked = !isReRender && isTrackedBone(sp, name);
        boolean isInternal = !sp.legacyDedicated && isInternalAnatomyBone(name);

        int effectiveColour = colour;
        if (animatable instanceof SheepCarcassEntity && name.startsWith("wool_")) {
            int dyeArgb = 0xFF000000 | (Sheep.getColor(animatable.getWoolColor()) & 0x00FFFFFF);
            effectiveColour = multiplyArgb(effectiveColour, dyeArgb);
        } else if (animatable instanceof UniversalCarcassEntity universal && !isInternal && universal.getTintColor() != 0xFFFFFFFF) {
            effectiveColour = multiplyArgb(effectiveColour, 0xFF000000 | (universal.getTintColor() & 0x00FFFFFF));
        }
        if (animatable.isSinged()) {
            effectiveColour = multiplyArgb(effectiveColour, 0xFFB8A28E);
        }

        boolean mirrorPrep = CarcassDeathAnimation.shouldMirrorPrepX(animatable, partialTick);
        int prepLiftSide = mirrorPrep ? -1 : 1;
        if (tracked && (!bone.isHidden() || concealedRib) && this.entityRenderTranslations != null) {
            poseStack.pushPose();
            RenderUtil.translateMatrixToBone(poseStack, bone);
            RenderUtil.translateToPivotPoint(poseStack, bone);
            RenderUtil.rotateMatrixAroundBone(poseStack, bone);
            RenderUtil.scaleMatrixForBone(poseStack, bone);
            Matrix4f boneToEntity = RenderUtil.invertAndMultiplyMatrices(
                    new Matrix4f(poseStack.last().pose()),
                    this.entityRenderTranslations
            );
            poseStack.popPose();

            Vector3f localPoint = name.equals("body")
                    ? new Vector3f(sp.bodyUpperFlankOffsetX * prepLiftSide, 0.0F, 0.0F)
                    : new Vector3f(0.0F, 0.0F, 0.0F);
            boneToEntity.transformPosition(localPoint);
            ClientButcheryGestureController.recordLiveBoneLocalOffset(
                    animatable.getId(), name, localPoint.x(), localPoint.y(), localPoint.z());
            ClientButcheryGestureController.recordLiveBonePose(animatable.getId(), name, boneToEntity);
        }

        boolean pushedDeform = false;
        if (!bone.isHidden()) {
            float prepStretch = ClientButcheryGestureController.getPrepStretchForEntity(animatable.getId(), name, partialTick);
            if (prepStretch > 0.002F) {
                poseStack.pushPose();
                float px = bone.getPivotX() * PIXEL;
                float py = bone.getPivotY() * PIXEL;
                float pz = bone.getPivotZ() * PIXEL;
                switch (sp.prepType) {
                    case HIDE, SHELL -> {
                        float peelEase = prepStretch * prepStretch * (3.0F - 2.0F * prepStretch);
                        float tensionShake = (prepStretch > 0.72F && prepStretch < 0.98F)
                                ? Mth.sin(prepStretch * 48.0F) * 0.010F
                                : 0.0F;
                        poseStack.translate(px, py, pz);
                        poseStack.translate(
                                (0.08F * peelEase + tensionShake) * prepLiftSide,
                                0.055F * peelEase,
                                0.0F
                        );
                        poseStack.mulPose(Axis.ZP.rotationDegrees(prepLiftSide * 42.0F * peelEase));
                        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F * peelEase));
                        poseStack.scale(
                                1.0F + 0.14F * peelEase,
                                1.0F - 0.16F * peelEase,
                                1.0F + 0.08F * peelEase
                        );
                        poseStack.translate(-px, -py, -pz);
                    }
                    case WOOL -> {
                        float snipFlutter = Mth.sin(prepStretch * Mth.PI * 8.0F) * 0.04F * prepStretch;
                        poseStack.translate(
                                0.06F * prepStretch * prepLiftSide + snipFlutter,
                                0.05F * prepStretch,
                                0.0F
                        );
                        poseStack.scale(
                                1.0F + 0.20F * prepStretch,
                                1.0F + 0.10F * prepStretch,
                                1.0F - 0.10F * prepStretch
                        );
                    }
                    case MUSHROOMS, PUMPKIN -> {
                        float pryWiggle = Mth.sin(prepStretch * Mth.PI * 6.0F) * 14.0F * prepStretch;
                        poseStack.translate(px, py, pz);
                        poseStack.translate(0.04F * prepStretch * prepLiftSide, 0.06F * prepStretch, 0.0F);
                        poseStack.mulPose(Axis.YP.rotationDegrees(pryWiggle));
                        poseStack.translate(-px, -py, -pz);
                    }
                    default -> {
                        poseStack.translate(0.11F * prepStretch * sp.massScale * prepLiftSide, 0.035F * prepStretch, 0.0F);
                        poseStack.scale(1.0F + 0.35F * prepStretch, 1.0F - 0.10F * prepStretch, 1.0F - 0.10F * prepStretch);
                    }
                }
                pushedDeform = true;
            } else if (name.equals("body")) {
                float c = ClientButcheryGestureController.getCutProgressForEntity(animatable.getId(), partialTick);
                float prepRock = (sp.prepType == CarcassSpecies.PrepType.HIDE || sp.prepType == CarcassSpecies.PrepType.SHELL)
                        ? ClientButcheryGestureController.getPrepProgressForEntity(animatable.getId(), partialTick)
                        : 0.0F;
                if (c > 0.005F || prepRock > 0.01F) {
                    poseStack.pushPose();
                    if (prepRock > 0.01F) {
                        float px = bone.getPivotX() * PIXEL;
                        float py = bone.getPivotY() * PIXEL;
                        float pz = bone.getPivotZ() * PIXEL;
                        poseStack.translate(px, py, pz);
                        poseStack.mulPose(Axis.ZP.rotationDegrees(prepLiftSide * 3.5F * prepRock));
                        poseStack.translate(-px, -py, -pz);
                    }
                    if (c > 0.005F) {
                        poseStack.scale(1.0F - 0.11F * c, 1.0F + 0.05F * c, 1.0F + 0.05F * c);
                    }
                    pushedDeform = true;
                }
            } else {
                float limbCut = ClientButcheryGestureController.getLimbFlexForEntity(animatable.getId(), name, partialTick);
                if (limbCut > 0.005F) {
                    poseStack.pushPose();
                    float px = bone.getPivotX() * PIXEL;
                    float py = bone.getPivotY() * PIXEL;
                    float pz = bone.getPivotZ() * PIXEL;
                    poseStack.translate(px, py, pz);
                    applyLimbFlexAndSeparation(poseStack, name, limbCut);
                    poseStack.translate(-px, -py, -pz);
                    pushedDeform = true;
                }
            }
        }

        RenderType activeRenderType = renderType;
        VertexConsumer activeBuffer = buffer;
        int activeLight = packedLight;
        if (!sp.legacyDedicated && !isReRender) {
            if (isInternal) {
                TissueType tissue = sp.tissueType;
                boolean glowCore = tissue.emissiveInterior && ("body_core".equals(name) || "core_inner".equals(name));
                activeRenderType = glowCore
                        ? RenderType.entityTranslucentEmissive(tissue.tissueTexture)
                        : RenderType.entityCutoutNoCull(tissue.tissueTexture);
                activeBuffer = bufferSource.getBuffer(activeRenderType);
                if (glowCore) {
                    activeLight = LightTexture.FULL_BRIGHT;
                }
            } else {
                activeRenderType = getGeoModel().getRenderType(animatable, getTextureLocation(animatable));
                activeBuffer = bufferSource.getBuffer(activeRenderType);
                if (isVanillaGlowingSpecies(sp)) {
                    activeLight = LightTexture.FULL_BRIGHT;
                }
            }
        }

        super.renderRecursively(poseStack, animatable, bone, activeRenderType, bufferSource, activeBuffer,
                isReRender, partialTick, activeLight, packedOverlay, effectiveColour);

        if (!isReRender && (!bone.isHidden() || concealedRib) && animatable.isReadyForButchery()) {
            maybeRenderFullMeshBoneGlow(poseStack, animatable, bone, bufferSource, partialTick, packedOverlay, concealedRib);
        }

        if (pushedDeform) {
            poseStack.popPose();
        }
    }

    private static boolean isInternalAnatomyBone(String name) {
        return "body_core".equals(name)
                || "core_inner".equals(name)
                || "ribs_left".equals(name)
                || "ribs_right".equals(name)
                || "gunpowder_left".equals(name)
                || "gunpowder_right".equals(name)
                || "loin_back".equals(name)
                || "exposed_ribs_left".equals(name)
                || "exposed_ribs_right".equals(name)
                || "exposed_spine".equals(name)
                || name.startsWith("stump_");
    }

    private void maybeRenderFullMeshBoneGlow(
            PoseStack poseStack,
            T animatable,
            GeoBone bone,
            MultiBufferSource bufferSource,
            float partialTick,
            int packedOverlay,
            boolean allowConcealedRibGlow
    ) {
        String name = bone.getName();
        boolean isHighlighted = false;
        boolean cuttingStage = animatable.isPrepared();
        float progress = 0.0F;

        if (cuttingStage) {
            CarcassSpecies sp = resolveSpecies(animatable);
            PartSpec targeted = ClientButcheryGestureController.getHighlightedPart(animatable.getId());
            if (targeted != null && animatable.isPartUnlocked(targeted)) {
                boolean matchesBodyCube = targeted.isBody && (
                        "body_core".equals(name)
                                || "core_inner".equals(name)
                                || "exposed_ribs_left".equals(name)
                                || "exposed_ribs_right".equals(name)
                                || "exposed_spine".equals(name)
                                || (!sp.legacyDedicated && "body_outer".equals(name) && isUniversalBodyOuterVisible(animatable, sp))
                );
                if (name.equals(targeted.boneName) || matchesBodyCube) {
                    isHighlighted = true;
                    progress = ClientButcheryGestureController.getCutProgressForEntity(animatable.getId(), partialTick);
                }
            }
        } else {
            PrepZoneSpec zone = ClientButcheryGestureController.getHighlightedPrepZone(animatable.getId());
            if (zone != null && animatable.hasPrepZone(zone) && name.equals(zone.boneName)) {
                isHighlighted = true;
                progress = ClientButcheryGestureController.getPrepStretchForEntity(animatable.getId(), zone.boneName, partialTick);
            }
        }

        if (!isHighlighted) {
            return;
        }

        float pulse = 0.5F + 0.5F * Mth.sin((animatable.tickCount + partialTick) * 0.25F);
        float baseAlpha = 0.20F + 0.45F * pulse;
        float alpha = Mth.clamp(baseAlpha + 0.16F * progress, 0.20F, 0.82F);

        float r;
        float g;
        float b;
        if (cuttingStage) {
            // Warm golden-white glow shifting toward vibrant crimson as cutProgress advances 0.0 -> 1.0
            r = 1.00F;
            g = Mth.lerp(progress, 0.90F, 0.14F);
            b = Mth.lerp(progress, 0.58F, 0.12F);
        } else {
            r = 1.00F;
            g = Mth.lerp(progress, 0.92F, 0.72F);
            b = Mth.lerp(progress, 0.62F, 0.22F);
        }

        int glowArgb = (Mth.clamp(Math.round(alpha * 255.0F), 1, 255) << 24)
                | (Mth.clamp(Math.round(r * 255.0F), 0, 255) << 16)
                | (Mth.clamp(Math.round(g * 255.0F), 0, 255) << 8)
                | Mth.clamp(Math.round(b * 255.0F), 0, 255);

        ResourceLocation glowTex = name.startsWith("tuft_")
                ? getTextureLocation(animatable)
                : TEX_PART_HIGHLIGHT;
        VertexConsumer glowBuffer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(glowTex));
        renderGlowingBoneSubtree(
                poseStack,
                animatable,
                bone,
                glowBuffer,
                OverlayTexture.NO_OVERLAY,
                glowArgb,
                allowConcealedRibGlow ? 1.06F : 1.035F,
                allowConcealedRibGlow
        );
    }

    private void renderGlowingBoneSubtree(
            PoseStack poseStack,
            T animatable,
            GeoBone bone,
            VertexConsumer glowBuffer,
            int packedOverlay,
            int glowArgb,
            float inflateScale,
            boolean forceRootVisible
    ) {
        if ((bone.isHidden() && !forceRootVisible) || "v_hat_rim".equals(bone.getName())) {
            return;
        }
        poseStack.pushPose();
        RenderUtil.translateMatrixToBone(poseStack, bone);
        RenderUtil.translateToPivotPoint(poseStack, bone);
        RenderUtil.rotateMatrixAroundBone(poseStack, bone);
        RenderUtil.scaleMatrixForBone(poseStack, bone);
        if (inflateScale > 1.001F) {
            poseStack.scale(inflateScale, inflateScale, inflateScale);
        }
        RenderUtil.translateAwayFromPivotPoint(poseStack, bone);

        renderCubesOfBone(poseStack, bone, glowBuffer, LightTexture.FULL_BRIGHT, packedOverlay, glowArgb);
        if (!bone.isHidingChildren()) {
            for (GeoBone child : bone.getChildBones()) {
                child.setHidden(shouldHideBone(animatable, resolveSpecies(animatable), child.getName()));
                if (!child.isHidden()) {
                    renderGlowingBoneSubtree(poseStack, animatable, child, glowBuffer, packedOverlay, glowArgb, 1.0F, false);
                }
            }
        }
        poseStack.popPose();
    }

    private boolean isTrackedBone(CarcassSpecies sp, String name) {
        return "body".equals(name)
                || sp.getPartByBoneName(name) != null
                || sp.getPrepZoneByBoneName(name) != null;
    }

    private static void applyLimbFlexAndSeparation(PoseStack poseStack, String name, float cut) {
        switch (name) {
            case "head", "head_left", "head_right" -> {
                poseStack.translate(0.0F, 0.0F, -0.036F * cut);
                poseStack.mulPose(Axis.XP.rotationDegrees(11.0F * cut));
            }
            case "wing_left", "arm_left", "fin_left", "rods_left", "tentacles_left" -> {
                poseStack.translate(-0.032F * cut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-15.0F * cut));
            }
            case "wing_right", "arm_right", "fin_right", "rods_right", "tentacles_right" -> {
                poseStack.translate(0.032F * cut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(15.0F * cut));
            }
            case "leg_left", "leg_front_left", "leg_back_left" -> {
                poseStack.translate(-0.026F * cut, -0.018F * cut, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(10.0F * cut));
                poseStack.mulPose(Axis.ZP.rotationDegrees(-12.0F * cut));
            }
            case "leg_right", "leg_front_right", "leg_back_right" -> {
                poseStack.translate(0.026F * cut, -0.018F * cut, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-10.0F * cut));
                poseStack.mulPose(Axis.ZP.rotationDegrees(12.0F * cut));
            }
            case "ribs_left", "breast_left", "gunpowder_left" -> {
                poseStack.translate(-0.042F * cut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-14.0F * cut));
            }
            case "ribs_right", "breast_right", "gunpowder_right" -> {
                poseStack.translate(0.042F * cut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(14.0F * cut));
            }
            case "loin_back", "tail", "abdomen" -> {
                poseStack.translate(0.0F, 0.042F * cut, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-8.0F * cut));
            }
            default -> {
            }
        }
    }

    private static int multiplyArgb(int a, int b) {
        int aa = ((a >>> 24) & 0xFF) * ((b >>> 24) & 0xFF) / 255;
        int rr = ((a >>> 16) & 0xFF) * ((b >>> 16) & 0xFF) / 255;
        int gg = ((a >>> 8) & 0xFF) * ((b >>> 8) & 0xFF) / 255;
        int bb = (a & 0xFF) * (b & 0xFF) / 255;
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    private static boolean isVanillaGlowingSpecies(CarcassSpecies sp) {
        return switch (sp.id) {
            case "allay", "vex", "blaze", "magma_cube", "glow_squid" -> true;
            default -> false;
        };
    }

    private static boolean isUniversalBodyOuterVisible(AbstractCarcassEntity carcass, CarcassSpecies sp) {
        PartSpec leftRibs = sp.getPartByBoneName("ribs_left");
        if (leftRibs == null) leftRibs = sp.getPartByBoneName("gunpowder_left");
        PartSpec rightRibs = sp.getPartByBoneName("ribs_right");
        if (rightRibs == null) rightRibs = sp.getPartByBoneName("gunpowder_right");
        if (leftRibs != null || rightRibs != null) {
            if (sp.prepType == CarcassSpecies.PrepType.HIDE && carcass.isPrepared()) {
                return false;
            }
            boolean leftSevered = leftRibs != null && !carcass.hasPart(leftRibs);
            boolean rightSevered = rightRibs != null && !carcass.hasPart(rightRibs);
            return !(leftSevered || rightSevered);
        }
        // Non-ribbed mobs keep their authentic 1:1 vanilla torso visible until final body harvest
        return true;
    }

    private static boolean isConcealedUniversalRib(AbstractCarcassEntity carcass, CarcassSpecies sp, String name) {
        if (sp.legacyDedicated || !isUniversalBodyOuterVisible(carcass, sp)) {
            return false;
        }
        if (!"ribs_left".equals(name) && !"ribs_right".equals(name)
                && !"gunpowder_left".equals(name) && !"gunpowder_right".equals(name)) {
            return false;
        }
        PartSpec part = sp.getPartByBoneName(name);
        return part != null && carcass.hasPart(part);
    }

    private boolean shouldHideBone(AbstractCarcassEntity carcass, CarcassSpecies sp, String name) {
        boolean prepared = carcass.isPrepared();
        int prepMask = carcass.getPrepMask();

        switch (name) {
            case "body_feathered", "body_hide", "wool_body" -> {
                return prepared;
            }
            case "body_outer" -> {
                return !sp.legacyDedicated && !isUniversalBodyOuterVisible(carcass, sp);
            }
            case "body_raw", "body_core", "core_inner" -> {
                return sp.legacyDedicated ? !prepared : isUniversalBodyOuterVisible(carcass, sp);
            }
            case "exposed_ribs_left" -> {
                PartSpec leftRibs = sp.getPartByBoneName("ribs_left");
                if (leftRibs == null) leftRibs = sp.getPartByBoneName("gunpowder_left");
                if (leftRibs == null) leftRibs = sp.getPartByBoneName("breast_left");
                return !prepared || (!sp.legacyDedicated && isUniversalBodyOuterVisible(carcass, sp)) || (leftRibs != null && carcass.hasPart(leftRibs));
            }
            case "exposed_ribs_right" -> {
                PartSpec rightRibs = sp.getPartByBoneName("ribs_right");
                if (rightRibs == null) rightRibs = sp.getPartByBoneName("gunpowder_right");
                if (rightRibs == null) rightRibs = sp.getPartByBoneName("breast_right");
                return !prepared || (!sp.legacyDedicated && isUniversalBodyOuterVisible(carcass, sp)) || (rightRibs != null && carcass.hasPart(rightRibs));
            }
            case "exposed_spine" -> {
                PartSpec loin = sp.getPartByBoneName("loin_back");
                return !prepared || (loin != null && !loin.isBody && carcass.hasPart(loin));
            }
            case "wool_head" -> {
                PartSpec head = sp.getPart(0);
                return prepared || (head != null && !carcass.hasPart(head));
            }
            case "wool_leg_fl" -> {
                PartSpec p = sp.getPart(1);
                return prepared || (p != null && !carcass.hasPart(p));
            }
            case "wool_leg_fr" -> {
                PartSpec p = sp.getPart(2);
                return prepared || (p != null && !carcass.hasPart(p));
            }
            case "wool_leg_bl" -> {
                PartSpec p = sp.getPart(3);
                return prepared || (p != null && !carcass.hasPart(p));
            }
            case "wool_leg_br" -> {
                PartSpec p = sp.getPart(4);
                return prepared || (p != null && !carcass.hasPart(p));
            }
            case "feather_tufts", "prep_zones" -> {
                return prepared || prepMask == 0;
            }
            case "v_hat", "v_hat_rim" -> {
                if ("villager".equals(sp.id) || "wandering_trader".equals(sp.id)) {
                    return (prepMask & 1) == 0;
                }
            }
            case "v_jacket" -> {
                if ("villager".equals(sp.id) || "wandering_trader".equals(sp.id)) {
                    return Integer.bitCount(prepMask & sp.allPrepMask()) <= 2;
                }
            }
            default -> {
            }
        }

        PrepZoneSpec zone = sp.getPrepZoneByBoneName(name);
        if (zone != null) {
            return !carcass.hasPrepZone(zone);
        }

        PartSpec part = sp.getPartByBoneName(name);
        if (part != null && !part.isBody) {
            if (!sp.legacyDedicated && ("ribs_left".equals(name) || "ribs_right".equals(name)
                    || "gunpowder_left".equals(name) || "gunpowder_right".equals(name))) {
                return isUniversalBodyOuterVisible(carcass, sp) || !carcass.hasPart(part);
            }
            return (part.isTorsoCut && !prepared) || !carcass.hasPart(part);
        }

        PartSpec stumpOwner = sp.getPartByStumpName(name);
        if (stumpOwner != null) {
            return carcass.hasPart(stumpOwner);
        }

        return false;
    }

    private void renderGroundBloodPool(
            T entity,
            CarcassSpecies sp,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        float blood = entity.getBloodLevel();
        float fadeIn = Mth.clamp((entity.tickCount + partialTick) / 12.0F, 0.0F, 1.0F);
        float alpha = Mth.clamp(blood * 1.15F, 0.25F, 0.94F) * fadeIn;
        float radius = (0.32F + 0.52F * blood) * sp.massScale * entity.getVisualTotalScale();

        int tint = sp.tissueType.poolTintArgb;
        float tr = ((tint >>> 16) & 0xFF) / 255.0F;
        float tg = ((tint >>> 8) & 0xFF) / 255.0F;
        float tb = (tint & 0xFF) / 255.0F;

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.012D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(Math.floorMod(entity.getDeathSeed(), 360)));

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEX_BLOOD_POOL));
        PoseStack.Pose pose = poseStack.last();
        drawTintedQuad(pose, consumer,
                -radius, 0.0F, radius,
                radius, 0.0F, radius,
                radius, 0.0F, -radius,
                -radius, 0.0F, -radius,
                0.0F, 1.0F, 0.0F,
                tr, tg, tb, alpha,
                tr, tg, tb, packedLight);
        if (blood > 0.45F) {
            float coreRad = radius * 0.62F;
            float coreAlpha = Mth.clamp((blood - 0.35F) * 0.78F, 0.20F, 0.82F) * fadeIn;
            poseStack.translate(0.0D, 0.002D, 0.0D);
            drawTintedQuad(poseStack.last(), consumer,
                    -coreRad, 0.0F, coreRad,
                    coreRad, 0.0F, coreRad,
                    coreRad, 0.0F, -coreRad,
                    -coreRad, 0.0F, -coreRad,
                    0.0F, 1.0F, 0.0F,
                    tr * 0.68F, tg * 0.58F, tb * 0.58F, coreAlpha,
                    tr * 0.68F, tg * 0.58F, tb * 0.58F, packedLight);
        }
        poseStack.popPose();
    }

    private void renderLeadRope(
            T entity,
            CarcassSpecies sp,
            Player holder,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        double cx = Mth.lerp(partialTick, entity.xo, entity.getX());
        double cy = Mth.lerp(partialTick, entity.yo, entity.getY());
        double cz = Mth.lerp(partialTick, entity.zo, entity.getZ());

        PartSpec headPart = sp.getPart(0);
        Vec3 startLocal = (headPart != null && entity.hasPart(headPart))
                ? ClientButcheryGestureController.getLivePartLocalOffset(entity, headPart)
                : CarcassDeathAnimation.getNeckLocalOffset(entity, partialTick);
        if (startLocal == null) {
            PartSpec anchorPart = (headPart != null && entity.hasPart(headPart)) ? headPart : sp.getBodyPart();
            startLocal = ClientButcheryGestureController.getLivePartLocalOffset(entity, anchorPart);
        }
        Vec3 endWorld = holder.getRopeHoldPosition(partialTick);
        Vec3 endLocal = endWorld.subtract(cx, cy, cz);

        double dist = startLocal.distanceTo(endLocal);
        double slack = Math.max(0.0D, 1.9D - dist) * 0.18D + 0.08D;

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.leash());
        PoseStack.Pose pose = poseStack.last();
        int segments = 24;
        float halfW = 0.025F;

        for (int i = 0; i <= segments; i++) {
            float u = (float) i / (float) segments;
            float rx = (float) Mth.lerp(u, startLocal.x, endLocal.x);
            float ry = (float) Mth.lerp(u, startLocal.y, endLocal.y) - (float) (4.0D * slack * u * (1.0F - u));
            float rz = (float) Mth.lerp(u, startLocal.z, endLocal.z);

            boolean even = (i & 1) == 0;
            float r = even ? 0.50F : 0.35F;
            float g = even ? 0.40F : 0.28F;
            float b = even ? 0.30F : 0.21F;

            consumer.addVertex(pose, rx - halfW, ry, rz).setColor(r, g, b, 1.0F).setLight(packedLight);
            consumer.addVertex(pose, rx + halfW, ry, rz).setColor(r, g, b, 1.0F).setLight(packedLight);
        }
        for (int i = 0; i <= segments; i++) {
            float u = (float) i / (float) segments;
            float rx = (float) Mth.lerp(u, startLocal.x, endLocal.x);
            float ry = (float) Mth.lerp(u, startLocal.y, endLocal.y) - (float) (4.0D * slack * u * (1.0F - u));
            float rz = (float) Mth.lerp(u, startLocal.z, endLocal.z);

            boolean even = (i & 1) == 0;
            float r = even ? 0.50F : 0.35F;
            float g = even ? 0.40F : 0.28F;
            float b = even ? 0.30F : 0.21F;

            consumer.addVertex(pose, rx, ry - halfW, rz).setColor(r, g, b, 1.0F).setLight(packedLight);
            consumer.addVertex(pose, rx, ry + halfW, rz).setColor(r, g, b, 1.0F).setLight(packedLight);
        }
    }

    private void renderVolumetricCutGuide(
            T entity,
            PartSpec part,
            float cutProgress,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        long timeTicks = entity.level() != null ? entity.level().getGameTime() : 0L;
        float time = (float) timeTicks + partialTick;
        boolean locked = ClientButcheryGestureController.isLockedOnEntity(entity.getId());
        float baseAlpha = Mth.lerp(cutProgress, locked ? 0.76F : 0.66F, 1.00F);
        float pulse = Math.min(1.0F, baseAlpha + 0.18F * Mth.sin(time * 0.28F) * (1.0F - cutProgress * 0.55F));

        // Soft white-gold (hover) -> vibrant crimson (cutting)
        float rBot = Mth.lerp(cutProgress, 1.00F, 0.78F);
        float gBot = Mth.lerp(cutProgress, 0.94F, 0.04F);
        float bBot = Mth.lerp(cutProgress, 0.72F, 0.06F);
        float rTop = Mth.lerp(cutProgress, 1.00F, 0.98F);
        float gTop = Mth.lerp(cutProgress, 0.97F, 0.18F);
        float bTop = Mth.lerp(cutProgress, 0.86F, 0.18F);

        ClientButcheryGestureController.LiveBonePose livePose =
                ClientButcheryGestureController.getLiveBonePose(entity.getId(), part.boneName);

        poseStack.pushPose();
        if (livePose != null) {
            poseStack.mulPose(livePose.localToEntity());
            if ("head".equals(part.boneName)) {
                poseStack.translate(0.0F, part.boneBoxCenterY * 0.35F, -0.02F);
            } else if (part.boneName.startsWith("wing_") || part.boneName.startsWith("ribs_") || part.boneName.startsWith("breast_")) {
                poseStack.translate(part.boneBoxCenterX * 0.25F, 0.0F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            } else if ("loin_back".equals(part.boneName) || part.isBody) {
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            } else {
                // Limbs: align slice seam horizontally across leg joint pivot
                poseStack.translate(0.0F, -0.015F, 0.0F);
            }
        } else {
            Vec3 liveOffset = ClientButcheryGestureController.getLivePartLocalOffset(entity, part);
            poseStack.translate(liveOffset.x, liveOffset.y + 0.008D, liveOffset.z);
            applyRotations(entity, poseStack, time, entity.getYRot(), partialTick, 1.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(part.guideYawDeg));
            poseStack.mulPose(Axis.ZP.rotationDegrees(part.guideRollDeg));
        }

        float hw = (part.guideWidthPx * 0.44F) * PIXEL;
        float hh = (part.guideHeightPx * Mth.lerp(cutProgress, 0.22F, 0.36F)) * PIXEL;
        float slabHalf = Mth.lerp(cutProgress, 0.003F, 0.012F);
        float ribbonH = Mth.lerp(cutProgress, 0.005F, 0.014F);

        VertexConsumer guideConsumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_CUT_GUIDE));
        PoseStack.Pose pose = poseStack.last();
        int fullLight = LightTexture.FULL_BRIGHT;

        // Twin vertical blade-seam glow planes at the bone's joint pivot
        drawTintedQuad(pose, guideConsumer, -hw, -hh, slabHalf, hw, -hh, slabHalf, hw, hh, slabHalf, -hw, hh, slabHalf,
                0, 0, 1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, fullLight);
        drawTintedQuad(pose, guideConsumer, hw, -hh, -slabHalf, -hw, -hh, -slabHalf, -hw, hh, -slabHalf, hw, hh, -slabHalf,
                0, 0, -1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, fullLight);

        // Glowing cut-seam ribbon ring across the joint cross-section
        float discD = Math.max(0.055F, Math.min(part.boneHalfW, part.boneHalfD) + 0.025F);
        drawTintedQuad(pose, guideConsumer, -hw, 0.0F, -discD, hw, 0.0F, -discD, hw, 0.0F, discD, -hw, 0.0F, discD,
                0, 1, 0, rBot, gBot, bBot, Math.min(1.0F, pulse * 0.78F), rTop, gTop, bTop, fullLight);
        drawTintedQuad(pose, guideConsumer, -hw, hh - ribbonH, -slabHalf * 1.4F, hw, hh - ribbonH, -slabHalf * 1.4F,
                hw, hh + ribbonH, slabHalf * 1.4F, -hw, hh + ribbonH, slabHalf * 1.4F,
                0, 1, 0, rBot, gBot, bBot, Math.min(1.0F, pulse + 0.14F), rTop, gTop, bTop, fullLight);

        // Deep glistening dark-crimson widening gash slit
        if (cutProgress > 0.03F) {
            float slitHalfW = hw * Mth.clamp(0.45F + cutProgress * 0.58F, 0.0F, 1.0F);
            float slitHalfZ = slabHalf * (0.55F + cutProgress * 0.65F);
            float slitAlpha = Math.min(0.96F, 0.35F + 0.65F * cutProgress);
            drawTintedQuad(pose, guideConsumer,
                    -slitHalfW, hh + 0.002F, -slitHalfZ,
                    slitHalfW, hh + 0.002F, -slitHalfZ,
                    slitHalfW, hh + 0.002F, slitHalfZ,
                    -slitHalfW, hh + 0.002F, slitHalfZ,
                    0, 1, 0, 0.24F, 0.01F, 0.02F, slitAlpha, 0.55F, 0.04F, 0.05F, fullLight);
        }

        poseStack.popPose();
    }

    /**
     * Renders hyper-realistic live skinning details on HIDE carcasses (Villagers, Cow, and all
     * skinnable animals): a fading incision guide, a growing wet crimson incision slit, a 4-segment
     * curved 3D hide peel flap (outer coat + glistening inner subcutaneous tissue), and 5 stretching
     * connective-tissue fascia strands that snap sequentially under tension.
     */
    private void renderLiveSkinningDetails(
            T entity,
            CarcassSpecies sp,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        PrepZoneSpec zone = ClientButcheryGestureController.getHighlightedPrepZone(entity.getId());
        if (zone == null || !entity.hasPrepZone(zone)) {
            return;
        }
        ClientButcheryGestureController.LiveBonePose livePose =
                ClientButcheryGestureController.getLiveBonePose(entity.getId(), zone.boneName);
        if (livePose == null) {
            return;
        }

        float progress = ClientButcheryGestureController.getPrepStretchForEntity(entity.getId(), zone.boneName, partialTick);
        long timeTicks = entity.level() != null ? entity.level().getGameTime() : 0L;
        float time = (float) timeTicks + partialTick;
        boolean locked = ClientButcheryGestureController.isLockedOnEntity(entity.getId());

        // Compute true outward sky-facing axis & horizontal seam axis in bone-local coordinates
        Vector3f upLocal = livePose.entityToLocal().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
        if (upLocal.lengthSquared() < 1.0E-4F) {
            upLocal.set(0.0F, 1.0F, 0.0F);
        } else {
            upLocal.normalize();
        }
        Vector3f axisCand = Math.abs(upLocal.z()) < 0.85F ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f tangLocal = new Vector3f(upLocal).cross(axisCand).normalize();
        Vector3f bitangLocal = new Vector3f(tangLocal).cross(upLocal).normalize();

        float halfSeam = Mth.clamp(Math.max(zone.boneHalfW, zone.boneHalfD) * 0.85F, 0.055F, 0.145F);
        float flapWidth = Mth.clamp(Math.min(zone.boneHalfW, zone.boneHalfD) * 1.45F, 0.065F, 0.155F);

        poseStack.pushPose();
        poseStack.mulPose(livePose.localToEntity());

        VertexConsumer fxConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEX_CUT_GUIDE));
        PoseStack.Pose pose = poseStack.last();

        // 1. Subtle dotted incision guide before/just as blade scores skin
        if (progress < 0.20F) {
            float guideAlpha = (1.0F - Mth.clamp(progress / 0.20F, 0.0F, 1.0F)) * (locked ? 0.62F : 0.44F);
            guideAlpha *= (0.78F + 0.22F * Mth.sin(time * 0.26F));
            for (int d = -2; d <= 2; d++) {
                float s0 = (d - 0.30F) * (halfSeam * 0.38F);
                float s1 = (d + 0.30F) * (halfSeam * 0.38F);
                Vector3f p0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, -0.008F, s0);
                Vector3f p1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, 0.008F, s0);
                Vector3f p2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, 0.008F, s1);
                Vector3f p3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, -0.008F, s1);
                drawTintedQuad(pose, fxConsumer,
                        p0.x(), p0.y(), p0.z(),
                        p1.x(), p1.y(), p1.z(),
                        p2.x(), p2.y(), p2.z(),
                        p3.x(), p3.y(), p3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        0.98F, 0.92F, 0.72F, guideAlpha,
                        0.98F, 0.92F, 0.72F, LightTexture.FULL_BRIGHT);
            }
        }

        // 2. Exposed wet striated muscle bed + retreating fat/silver-skin membrane scraped away
        if (progress > 0.12F) {
            float bedReveal = Mth.clamp((progress - 0.12F) / 0.88F, 0.0F, 1.0F);
            float bedEase = bedReveal * bedReveal * (3.0F - 2.0F * bedReveal);
            float bedWidth = flapWidth * (0.14F + 0.96F * bedEase);
            float bedHalfL = halfSeam * (0.85F + 0.15F * bedEase);

            Vector3f m0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, -flapWidth * 0.12F, -bedHalfL);
            Vector3f m1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, bedWidth, -bedHalfL);
            Vector3f m2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, bedWidth, bedHalfL);
            Vector3f m3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, -flapWidth * 0.12F, bedHalfL);
            drawTintedQuad(pose, fxConsumer,
                    m0.x(), m0.y(), m0.z(),
                    m1.x(), m1.y(), m1.z(),
                    m2.x(), m2.y(), m2.z(),
                    m3.x(), m3.y(), m3.z(),
                    upLocal.x(), upLocal.y(), upLocal.z(),
                    0.58F, 0.10F, 0.12F, 0.95F,
                    0.78F, 0.22F, 0.24F, LightTexture.FULL_BRIGHT);

            // Subcutaneous cream fat / silver-skin membrane layer visibly scraped back during Stage 2
            if (progress > 0.14F && progress < 0.56F) {
                float scrapeShrink = 1.0F - Mth.clamp((progress - 0.18F) / 0.36F, 0.0F, 1.0F);
                float memWidth = bedWidth * (0.28F + 0.72F * scrapeShrink);
                float memStartB = bedWidth - memWidth;
                float memAlpha = Mth.clamp(scrapeShrink * 1.15F, 0.0F, 0.88F);
                Vector3f f0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, memStartB, -bedHalfL * 0.96F);
                Vector3f f1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, bedWidth, -bedHalfL * 0.96F);
                Vector3f f2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, bedWidth, bedHalfL * 0.96F);
                Vector3f f3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, memStartB, bedHalfL * 0.96F);
                drawTintedQuad(pose, fxConsumer,
                        f0.x(), f0.y(), f0.z(),
                        f1.x(), f1.y(), f1.z(),
                        f2.x(), f2.y(), f2.z(),
                        f3.x(), f3.y(), f3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        0.96F, 0.86F, 0.70F, memAlpha,
                        0.92F, 0.74F, 0.60F, packedLight);
            }
        }

        // 3. Growing glistening bleeding incision slit along zone seam
        if (progress > 0.02F) {
            float slitGrow = Mth.clamp(progress / 0.55F, 0.05F, 1.0F);
            float slitHalfL = halfSeam * slitGrow;
            float slitHalfW = Mth.lerp(progress, 0.004F, 0.024F);
            Vector3f c0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, -slitHalfW, -slitHalfL);
            Vector3f c1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, slitHalfW, -slitHalfL);
            Vector3f c2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, slitHalfW, slitHalfL);
            Vector3f c3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, -slitHalfW, slitHalfL);
            drawTintedQuad(pose, fxConsumer,
                    c0.x(), c0.y(), c0.z(),
                    c1.x(), c1.y(), c1.z(),
                    c2.x(), c2.y(), c2.z(),
                    c3.x(), c3.y(), c3.z(),
                    upLocal.x(), upLocal.y(), upLocal.z(),
                    0.34F, 0.02F, 0.03F, 0.95F,
                    0.72F, 0.06F, 0.07F, LightTexture.FULL_BRIGHT);
        }

        // 4. Curved 6-segment 3D curling hide flap + dermal cut rim + 8 stretching connective-tissue fascia strands
        if (progress > 0.08F) {
            float peel = Mth.clamp((progress - 0.08F) / 0.92F, 0.0F, 1.0F);
            float peelEase = peel * peel * (3.0F - 2.0F * peel);
            float[] coatRgb = resolveSkinFlapColor(entity, sp);

            int segs = 6;
            float segLen = (flapWidth * 1.18F) / (float) segs;
            float[] ptsU = new float[segs + 1];
            float[] ptsB = new float[segs + 1];
            ptsU[0] = 0.0125F;
            ptsB[0] = -flapWidth * 0.14F;

            for (int i = 0; i < segs; i++) {
                float theta = peelEase * (0.28F + i * 0.34F);
                ptsU[i + 1] = ptsU[i] + Mth.sin(theta) * segLen * 1.12F;
                ptsB[i + 1] = ptsB[i] + Mth.cos(theta) * segLen;

                float su0 = ptsU[i];
                float sb0 = ptsB[i];
                float su1 = ptsU[i + 1];
                float sb1 = ptsB[i + 1];

                // Outer face (coat/cloth)
                Vector3f o0 = pointOnFrame(upLocal, bitangLocal, tangLocal, su0, sb0, -halfSeam);
                Vector3f o1 = pointOnFrame(upLocal, bitangLocal, tangLocal, su0, sb0, halfSeam);
                Vector3f o2 = pointOnFrame(upLocal, bitangLocal, tangLocal, su1, sb1, halfSeam);
                Vector3f o3 = pointOnFrame(upLocal, bitangLocal, tangLocal, su1, sb1, -halfSeam);
                float shade = 1.0F - i * 0.045F;
                drawTintedQuad(pose, fxConsumer,
                        o0.x(), o0.y(), o0.z(),
                        o1.x(), o1.y(), o1.z(),
                        o2.x(), o2.y(), o2.z(),
                        o3.x(), o3.y(), o3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        coatRgb[0] * shade, coatRgb[1] * shade, coatRgb[2] * shade, 0.97F,
                        coatRgb[0] * 0.85F, coatRgb[1] * 0.85F, coatRgb[2] * 0.85F, packedLight);

                // Underside face (glistening wet rose/crimson dermis + fat marbling)
                Vector3f in0 = pointOnFrame(upLocal, bitangLocal, tangLocal, su0 - 0.002F, sb0, halfSeam);
                Vector3f in1 = pointOnFrame(upLocal, bitangLocal, tangLocal, su0 - 0.002F, sb0, -halfSeam);
                Vector3f in2 = pointOnFrame(upLocal, bitangLocal, tangLocal, su1 - 0.002F, sb1, -halfSeam);
                Vector3f in3 = pointOnFrame(upLocal, bitangLocal, tangLocal, su1 - 0.002F, sb1, halfSeam);
                drawTintedQuad(pose, fxConsumer,
                        in0.x(), in0.y(), in0.z(),
                        in1.x(), in1.y(), in1.z(),
                        in2.x(), in2.y(), in2.z(),
                        in3.x(), in3.y(), in3.z(),
                        -upLocal.x(), -upLocal.y(), -upLocal.z(),
                        0.78F, 0.26F, 0.28F, 0.97F,
                        0.92F, 0.56F, 0.54F, LightTexture.FULL_BRIGHT);
            }

            // 8 stretching translucent fascia & fat strands snapping as progress crosses thresholds
            int strands = 8;
            for (int sIdx = 0; sIdx < strands; sIdx++) {
                float breakAt = 0.22F + sIdx * 0.085F;
                if (progress >= breakAt) {
                    continue;
                }
                float tension = Mth.clamp((progress - 0.10F) / Math.max(0.08F, breakAt - 0.10F), 0.0F, 1.0F);
                float vib = Mth.sin(time * 30.0F + sIdx * 1.7F) * 0.0028F * tension;
                float tPos = (-0.84F + 0.24F * sIdx) * halfSeam;
                float wHalf = 0.0034F * (1.0F - 0.35F * tension);

                float bedU = 0.011F;
                float bedB = (sIdx % 2 == 0) ? 0.008F : -0.008F;
                float flapU = ptsU[1] * 0.45F + ptsU[2] * 0.55F;
                float flapB = ptsB[1] * 0.45F + ptsB[2] * 0.55F + vib;

                Vector3f st0 = pointOnFrame(upLocal, bitangLocal, tangLocal, bedU, bedB, tPos - wHalf);
                Vector3f st1 = pointOnFrame(upLocal, bitangLocal, tangLocal, bedU, bedB, tPos + wHalf);
                Vector3f st2 = pointOnFrame(upLocal, bitangLocal, tangLocal, flapU, flapB, tPos + wHalf * 0.7F);
                Vector3f st3 = pointOnFrame(upLocal, bitangLocal, tangLocal, flapU, flapB, tPos - wHalf * 0.7F);
                float strandAlpha = 0.88F - 0.25F * tension;
                float fatTint = (sIdx % 3 == 0) ? 0.98F : 0.94F;
                drawTintedQuad(pose, fxConsumer,
                        st0.x(), st0.y(), st0.z(),
                        st1.x(), st1.y(), st1.z(),
                        st2.x(), st2.y(), st2.z(),
                        st3.x(), st3.y(), st3.z(),
                        tangLocal.x(), tangLocal.y(), tangLocal.z(),
                        fatTint, 0.82F, 0.72F, strandAlpha,
                        0.98F, 0.90F, 0.84F, packedLight);
                drawTintedQuad(pose, fxConsumer,
                        st1.x(), st1.y(), st1.z(),
                        st0.x(), st0.y(), st0.z(),
                        st3.x(), st3.y(), st3.z(),
                        st2.x(), st2.y(), st2.z(),
                        -tangLocal.x(), -tangLocal.y(), -tangLocal.z(),
                        fatTint, 0.82F, 0.72F, strandAlpha,
                        0.98F, 0.90F, 0.84F, packedLight);
            }
        }

        poseStack.popPose();
    }

    private static Vector3f pointOnFrame(Vector3f up, Vector3f bitang, Vector3f tang, float u, float b, float t) {
        return new Vector3f(
                up.x() * u + bitang.x() * b + tang.x() * t,
                up.y() * u + bitang.y() * b + tang.y() * t,
                up.z() * u + bitang.z() * b + tang.z() * t
        );
    }

    private static float[] resolveSkinFlapColor(AbstractCarcassEntity entity, CarcassSpecies sp) {
        if ("villager".equals(sp.id) || "wandering_trader".equals(sp.id)) {
            if ("wandering_trader".equals(sp.id)) {
                return new float[]{0.20F, 0.34F, 0.64F};
            }
            if (entity instanceof UniversalCarcassEntity u) {
                String prof = u.getVillagerProfessionId().getPath();
                return switch (prof) {
                    case "butcher" -> new float[]{0.82F, 0.80F, 0.78F};
                    case "librarian" -> new float[]{0.56F, 0.18F, 0.18F};
                    case "cleric" -> new float[]{0.44F, 0.22F, 0.54F};
                    case "nitwit" -> new float[]{0.26F, 0.54F, 0.28F};
                    default -> new float[]{0.56F, 0.42F, 0.30F};
                };
            }
            return new float[]{0.56F, 0.42F, 0.30F};
        }
        if (entity instanceof UniversalCarcassEntity u) {
            String tex = u.getVariantTextureString();
            if ("fox".equals(sp.id) && tex.contains("snow")) {
                return new float[]{0.90F, 0.92F, 0.94F};
            }
            if ("horse".equals(sp.id)) {
                if (tex.contains("white")) return new float[]{0.92F, 0.91F, 0.89F};
                if (tex.contains("creamy")) return new float[]{0.76F, 0.64F, 0.44F};
                if (tex.contains("black")) return new float[]{0.18F, 0.17F, 0.18F};
                if (tex.contains("gray")) return new float[]{0.55F, 0.56F, 0.57F};
                if (tex.contains("chestnut")) return new float[]{0.48F, 0.24F, 0.16F};
            }
        }
        return switch (sp.id) {
            case "polar_bear" -> new float[]{0.88F, 0.89F, 0.90F};
            case "fox" -> new float[]{0.82F, 0.42F, 0.18F};
            case "wolf" -> new float[]{0.68F, 0.68F, 0.68F};
            case "panda" -> new float[]{0.85F, 0.85F, 0.85F};
            case "hoglin", "ravager" -> new float[]{0.44F, 0.34F, 0.32F};
            case "cow", "horse", "donkey", "mule" -> new float[]{0.42F, 0.28F, 0.20F};
            default -> new float[]{0.58F, 0.45F, 0.34F};
        };
    }

    private void renderSlashTrails(
            T entity,
            CarcassSpecies sp,
            List<ClientButcheryGestureController.SlashTrail> trails,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        long timeTicks = entity.level() != null ? entity.level().getGameTime() : 0L;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_SLASH_TRAIL));

        for (ClientButcheryGestureController.SlashTrail trail : trails) {
            float age = (float) (timeTicks - trail.startTick()) + partialTick;
            float u = Mth.clamp(age / 8.0F, 0.0F, 1.0F);
            if (u >= 1.0F) {
                continue;
            }
            float alpha = (1.0F - u) * (1.0F - u * 0.4F);
            float scale = (0.32F + u * 0.24F) * sp.cutGuideScale;
            PartSpec part = trail.part();

            poseStack.pushPose();
            Vec3 liveOffset = ClientButcheryGestureController.getLivePartLocalOffset(entity, part);
            poseStack.translate(liveOffset.x, liveOffset.y + 0.04D, liveOffset.z);
            applyRotations(entity, poseStack, age, entity.getYRot(), partialTick, 1.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-68.0F));
            poseStack.mulPose(Axis.ZP.rotation(-trail.swipeAngleRad()));

            PoseStack.Pose pose = poseStack.last();
            float hs = scale;
            drawTintedQuad(pose, consumer, -hs, -hs * 0.45F, 0.0F, hs, -hs * 0.45F, 0.0F, hs, hs * 0.45F, 0.0F, -hs, hs * 0.45F, 0.0F,
                    0, 0, 1, 1.0F, 0.96F, 0.96F, alpha, 0.92F, 0.14F, 0.14F, LightTexture.FULL_BRIGHT);
            poseStack.popPose();
        }
    }

    private static void drawTintedQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float rBot, float gBot, float bBot, float alpha,
            float rTop, float gTop, float bTop,
            int light
    ) {
        consumer.addVertex(pose, x0, y0, z0).setColor(rBot, gBot, bBot, alpha).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x1, y1, z1).setColor(rBot, gBot, bBot, alpha).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x2, y2, z2).setColor(rTop, gTop, bTop, alpha).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x3, y3, z3).setColor(rTop, gTop, bTop, alpha).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
