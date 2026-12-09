package com.realisticbutchery.client.compat.sable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.client.compat.sable.SableClientButcheryController.PartHighlightInfo;
import com.realisticbutchery.client.compat.sable.SableClientButcheryController.TorsoAnatomyInfo;
import com.realisticbutchery.client.render.CarcassOrganRenderer;
import dev.leo.sableplayerragdoll.mob.block.MobPartRole;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Renders the sculpted RealisticButchery GeckoLib {@link BakedGeoModel} torso subtree directly
 * inside Sable's physics ragdoll torso SubLevel, plus mesh-conforming limb highlight glow,
 * volumetric cut seam guides, 3D curling hide peel flaps, limb stumps, exposed ribcage/spine,
 * and live XPBD organs — without mutating shared cached {@link GeoBone} instances.
 */
public final class SableGeckoTorsoRenderer {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final ResourceLocation TEX_PART_HIGHLIGHT =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/part_highlight.png");
    private static final ResourceLocation TEX_CUT_GUIDE =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/cut_guide.png");

    private SableGeckoTorsoRenderer() {
    }

    /**
     * Attempts to render the full sculpted GeckoLib torso subtree on a Sable ragdoll torso part.
     *
     * @return {@code true} if the GeckoLib torso rendered cleanly and vanilla replay should be skipped
     */
    public static boolean tryRenderTorso(
            MobRagdollPartBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        TorsoAnatomyInfo anatomy = SableClientButcheryController.getTorsoAnatomyInfo(blockEntity, partialTick);
        if (anatomy == null) {
            return false;
        }
        CarcassSpecies sp = anatomy.species();
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(
                ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "geo/" + sp.geoModelId + ".geo.json"));
        if (model == null) {
            return false;
        }
        GeoBone bodyBone = model.getBone("body").orElse(null);
        if (bodyBone == null) {
            return false;
        }

        // Capture inverse of SubLevel block-origin PoseStack before aligning to GeckoLib model space
        Matrix4f blockOriginPose = new Matrix4f(poseStack.last().pose());
        if (Math.abs(blockOriginPose.determinant()) < 1.0E-8F) {
            return false;
        }
        Matrix4f blockOriginInv = new Matrix4f(blockOriginPose).invert();

        float[] mid = computeMidBounds(blockEntity);
        float s = sanitizeScale(blockEntity.renderScale());
        Quaternionf renderCorrection = inverseOrIdentity(new Quaternionf(
                blockEntity.renderQx(), blockEntity.renderQy(), blockEntity.renderQz(), blockEntity.renderQw()));

        ResourceLocation outerTex = resolveOuterTexture(blockEntity, anatomy);
        Map<String, Matrix4f> localGeoPoses = new HashMap<>();

        poseStack.pushPose();
        // Match MobRagdollPartBlockEntityRenderer.renderReplay alignment, then bridge EntityModel -> GeckoLib (+Y up)
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(-s, -s, s);
        poseStack.mulPose(renderCorrection);
        poseStack.translate(-mid[0] * PIXEL, -mid[1] * PIXEL, -mid[2] * PIXEL);
        poseStack.translate(0.0F, 1.5F, 0.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        Matrix4f geckoRootPose = new Matrix4f(poseStack.last().pose());
        Matrix4f geckoRootInv = Math.abs(geckoRootPose.determinant()) >= 1.0E-8F
                ? new Matrix4f(geckoRootPose).invert()
                : null;

        Minecraft mc = Minecraft.getInstance();
        long gameTime = mc.level != null ? mc.level.getGameTime() : 0L;

        renderTorsoBoneRecursive(
                poseStack, bodyBone, anatomy, outerTex, bufferSource,
                packedLight, partialTick, gameTime, blockOriginInv, geckoRootInv, localGeoPoses
        );

        // Live 3D skinning details (incision guide, muscle bed, fat scrape, curling 6-segment flap, fascia strands)
        if (!anatomy.prepared() && sp.prepType == CarcassSpecies.PrepType.HIDE && anatomy.targetedPrepBoneName() != null) {
            Matrix4f prepGeoPose = localGeoPoses.get(anatomy.targetedPrepBoneName());
            PrepZoneSpec zone = sp.getPrepZoneByBoneName(anatomy.targetedPrepBoneName());
            if (prepGeoPose != null && zone != null && Math.abs(prepGeoPose.determinant()) >= 1.0E-8F) {
                float p = SableClientButcheryController.getPrepStretchForBone(anatomy.sessionId(), zone.boneName, partialTick);
                renderLiveSkinningDetailsGeo(poseStack, prepGeoPose, zone, anatomy, p, gameTime + partialTick, bufferSource, packedLight);
            }
        }

        // Volumetric cut guide & widening gash slit on targeted torso cut (ribs / loin / body)
        if (anatomy.prepared() && anatomy.cutProgress() > 0.02F && anatomy.targetedCutBoneName() != null) {
            PartSpec cutPart = sp.getPartByBoneName(anatomy.targetedCutBoneName());
            Matrix4f partGeoPose = localGeoPoses.get(anatomy.targetedCutBoneName());
            if (partGeoPose == null && cutPart != null && cutPart.isBody) {
                partGeoPose = localGeoPoses.get("body_core");
            }
            if (cutPart != null && partGeoPose != null) {
                renderVolumetricCutGuideGeo(poseStack, partGeoPose, cutPart, anatomy.cutProgress(),
                        anatomy.isCameraLocked(), gameTime + partialTick, bufferSource);
            }
        }

        poseStack.popPose();

        // Live XPBD soft-body organs & tubular intestine coils when ribs/loin are opened
        if (anatomy.opened() && anatomy.organState() != null && anatomy.organState().initialized) {
            renderLiveXpbdOrgans(blockEntity, anatomy, partialTick, poseStack, bufferSource, packedLight);
        }

        return true;
    }

    /**
     * Renders an inflated mesh-conforming emissive highlight pass directly onto a Sable limb's
     * vanilla {@link EntityModel} geometry while hovering or cutting that limb.
     */
    public static void renderLimbMeshGlow(
            @Nullable MobRagdollPartBlockEntity blockEntity,
            EntityModel<?> model,
            float partialTick,
            PoseStack poseStack,
            @Nullable MultiBufferSource bufferSource
    ) {
        if (blockEntity == null || bufferSource == null || model == null || blockEntity.role() == MobPartRole.TORSO) {
            return;
        }
        PartHighlightInfo hi = SableClientButcheryController.getRenderHighlightInfo(blockEntity, partialTick);
        if (hi == null || hi.isPrep()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long gt = mc.level != null ? mc.level.getGameTime() : 0L;
        float pulse = 0.5F + 0.5F * Mth.sin((gt + partialTick) * 0.25F);
        float p = hi.progress();
        float alpha = Mth.clamp(0.20F + 0.45F * pulse + 0.16F * p, 0.20F, 0.82F);
        float r = 1.00F;
        float g = Mth.lerp(p, 0.90F, 0.14F);
        float b = Mth.lerp(p, 0.58F, 0.12F);
        int glowArgb = packArgb(alpha, r, g, b);

        float[] mid = computeMidBounds(blockEntity);
        poseStack.pushPose();
        poseStack.translate(mid[0] * PIXEL, mid[1] * PIXEL, mid[2] * PIXEL);
        poseStack.scale(1.038F, 1.038F, 1.038F);
        poseStack.translate(-mid[0] * PIXEL, -mid[1] * PIXEL, -mid[2] * PIXEL);

        VertexConsumer glowVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_PART_HIGHLIGHT));
        model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowArgb);
        poseStack.popPose();
    }

    /**
     * Renders a compact glowing seam cut guide & gash slit on a non-torso Sable limb during active cutting.
     */
    public static void renderLimbCutGuide(
            @Nullable MobRagdollPartBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            @Nullable MultiBufferSource bufferSource
    ) {
        if (blockEntity == null || bufferSource == null || blockEntity.role() == MobPartRole.TORSO) {
            return;
        }
        PartHighlightInfo hi = SableClientButcheryController.getRenderHighlightInfo(blockEntity, partialTick);
        if (hi == null || !hi.isCut() || hi.progress() <= 0.02F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long gt = mc.level != null ? mc.level.getGameTime() : 0L;
        float p = hi.progress();
        float pulse = Math.min(1.0F, 0.74F + 0.18F * Mth.sin((gt + partialTick) * 0.28F) * (1.0F - p * 0.55F));

        float rBot = Mth.lerp(p, 1.00F, 0.78F);
        float gBot = Mth.lerp(p, 0.94F, 0.04F);
        float bBot = Mth.lerp(p, 0.72F, 0.06F);
        float rTop = Mth.lerp(p, 1.00F, 0.98F);
        float gTop = Mth.lerp(p, 0.97F, 0.18F);
        float bTop = Mth.lerp(p, 0.86F, 0.18F);

        float hw = Math.max(0.08F, blockEntity.xSize() * 0.62F);
        float hh = Mth.lerp(p, 0.035F, 0.080F);
        float slabHalf = Mth.lerp(p, 0.004F, 0.015F);
        float discD = Math.max(0.06F, Math.min(blockEntity.xSize(), blockEntity.zSize()) * 0.55F);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F + blockEntity.ySize() * 0.20F, 0.5F);
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_CUT_GUIDE));
        int full = LightTexture.FULL_BRIGHT;

        drawTintedQuad(pose, vc, -hw, -hh, slabHalf, hw, -hh, slabHalf, hw, hh, slabHalf, -hw, hh, slabHalf,
                0, 0, 1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, full);
        drawTintedQuad(pose, vc, hw, -hh, -slabHalf, -hw, -hh, -slabHalf, -hw, hh, -slabHalf, hw, hh, -slabHalf,
                0, 0, -1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, full);
        drawTintedQuad(pose, vc, -hw, 0.0F, -discD, hw, 0.0F, -discD, hw, 0.0F, discD, -hw, 0.0F, discD,
                0, 1, 0, rBot, gBot, bBot, pulse * 0.78F, rTop, gTop, bTop, full);
        float slitW = hw * Mth.clamp(0.45F + p * 0.58F, 0.0F, 1.0F);
        float slitZ = slabHalf * (0.65F + p * 0.65F);
        drawTintedQuad(pose, vc, -slitW, hh + 0.003F, -slitZ, slitW, hh + 0.003F, -slitZ,
                slitW, hh + 0.003F, slitZ, -slitW, hh + 0.003F, slitZ,
                0, 1, 0, 0.24F, 0.01F, 0.02F, 0.94F, 0.55F, 0.04F, 0.05F, full);
        poseStack.popPose();
    }

    private static void renderTorsoBoneRecursive(
            PoseStack poseStack,
            GeoBone bone,
            TorsoAnatomyInfo anatomy,
            ResourceLocation outerTex,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            long gameTime,
            Matrix4f blockOriginInv,
            @Nullable Matrix4f geckoRootInv,
            Map<String, Matrix4f> localGeoPoses
    ) {
        CarcassSpecies sp = anatomy.species();
        String name = bone.getName();
        if (isOuterLimbBone(sp, name)) {
            return;
        }

        boolean hidden = shouldHideTorsoBone(anatomy, sp, name);
        boolean concealedRib = isConcealedUniversalRib(anatomy, sp, name);

        poseStack.pushPose();
        RenderUtil.translateMatrixToBone(poseStack, bone);
        RenderUtil.translateToPivotPoint(poseStack, bone);
        RenderUtil.rotateMatrixAroundBone(poseStack, bone);
        RenderUtil.scaleMatrixForBone(poseStack, bone);

        if (!hidden || concealedRib) {
            Matrix4f boneToBlockOrigin = new Matrix4f(blockOriginInv).mul(poseStack.last().pose());
            SableClientButcheryController.recordLiveTorsoBonePose(anatomy.sessionId(), name, boneToBlockOrigin);
            if (geckoRootInv != null) {
                localGeoPoses.put(name, new Matrix4f(geckoRootInv).mul(poseStack.last().pose()));
            }
        }

        if (!hidden) {
            applyTorsoBoneDeformation(poseStack, anatomy, sp, bone, partialTick);
        }

        RenderUtil.translateAwayFromPivotPoint(poseStack, bone);

        if (!hidden) {
            RenderTextureResult texRes = resolveBoneRenderType(sp, name, outerTex, bufferSource, packedLight);
            int tintArgb = resolveBoneTint(anatomy, sp, name);
            renderGeoCubes(poseStack, bone, texRes.consumer(), texRes.light(), OverlayTexture.NO_OVERLAY, tintArgb);
        }

        if (!hidden || concealedRib) {
            maybeRenderBoneGlow(poseStack, anatomy, sp, bone, bufferSource, partialTick, gameTime, concealedRib);
        }

        if (!bone.isHidingChildren()) {
            for (GeoBone child : bone.getChildBones()) {
                renderTorsoBoneRecursive(
                        poseStack, child, anatomy, outerTex, bufferSource,
                        packedLight, partialTick, gameTime, blockOriginInv, geckoRootInv, localGeoPoses
                );
            }
        }

        poseStack.popPose();
    }

    private static void applyTorsoBoneDeformation(
            PoseStack poseStack,
            TorsoAnatomyInfo anatomy,
            CarcassSpecies sp,
            GeoBone bone,
            float partialTick
    ) {
        String name = bone.getName();
        float prepStretch = SableClientButcheryController.getPrepStretchForBone(anatomy.sessionId(), name, partialTick);
        if (prepStretch > 0.002F) {
            float peelEase = prepStretch * prepStretch * (3.0F - 2.0F * prepStretch);
            switch (sp.prepType) {
                case HIDE, SHELL -> {
                    float tensionShake = (prepStretch > 0.72F && prepStretch < 0.98F)
                            ? Mth.sin(prepStretch * 48.0F) * 0.010F
                            : 0.0F;
                    poseStack.translate(0.08F * peelEase + tensionShake, 0.055F * peelEase, 0.0F);
                    poseStack.mulPose(Axis.ZP.rotationDegrees(42.0F * peelEase));
                    poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F * peelEase));
                    poseStack.scale(1.0F + 0.14F * peelEase, 1.0F - 0.16F * peelEase, 1.0F + 0.08F * peelEase);
                }
                case WOOL -> {
                    float snipFlutter = Mth.sin(prepStretch * Mth.PI * 8.0F) * 0.04F * prepStretch;
                    poseStack.translate(0.06F * prepStretch + snipFlutter, 0.05F * prepStretch, 0.0F);
                    poseStack.scale(1.0F + 0.20F * prepStretch, 1.0F + 0.10F * prepStretch, 1.0F - 0.10F * prepStretch);
                }
                case MUSHROOMS, PUMPKIN -> {
                    float pryWiggle = Mth.sin(prepStretch * Mth.PI * 6.0F) * 14.0F * prepStretch;
                    poseStack.translate(0.04F * prepStretch, 0.06F * prepStretch, 0.0F);
                    poseStack.mulPose(Axis.YP.rotationDegrees(pryWiggle));
                }
                default -> {
                    poseStack.translate(0.11F * prepStretch * sp.massScale, 0.035F * prepStretch, 0.0F);
                    poseStack.scale(1.0F + 0.35F * prepStretch, 1.0F - 0.10F * prepStretch, 1.0F - 0.10F * prepStretch);
                }
            }
            return;
        }

        if ("body".equals(name)) {
            float cut = anatomy.isCuttingNow() ? anatomy.cutProgress() : 0.0F;
            float prepRock = (anatomy.isSkinningNow() && (sp.prepType == CarcassSpecies.PrepType.HIDE || sp.prepType == CarcassSpecies.PrepType.SHELL))
                    ? anatomy.skinProgress()
                    : 0.0F;
            if (prepRock > 0.01F) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(3.5F * prepRock));
            }
            if (cut > 0.005F) {
                poseStack.scale(1.0F - 0.11F * cut, 1.0F + 0.05F * cut, 1.0F + 0.05F * cut);
            }
            return;
        }

        float limbCut = SableClientButcheryController.getCutProgressForBone(anatomy.sessionId(), name, partialTick);
        if (limbCut > 0.005F) {
            if ("ribs_left".equals(name) || "breast_left".equals(name) || "gunpowder_left".equals(name)) {
                poseStack.translate(-0.042F * limbCut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-14.0F * limbCut));
            } else if ("ribs_right".equals(name) || "breast_right".equals(name) || "gunpowder_right".equals(name)) {
                poseStack.translate(0.042F * limbCut, 0.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(14.0F * limbCut));
            } else if ("loin_back".equals(name)) {
                poseStack.translate(0.0F, 0.042F * limbCut, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-8.0F * limbCut));
            }
        }
    }

    private static void maybeRenderBoneGlow(
            PoseStack poseStack,
            TorsoAnatomyInfo anatomy,
            CarcassSpecies sp,
            GeoBone bone,
            MultiBufferSource bufferSource,
            float partialTick,
            long gameTime,
            boolean concealedRib
    ) {
        String name = bone.getName();
        boolean isHighlighted = false;
        boolean cuttingStage = anatomy.prepared();
        float progress = 0.0F;

        if (cuttingStage) {
            String targetCut = anatomy.targetedCutBoneName();
            PartSpec targeted = targetCut != null ? sp.getPartByBoneName(targetCut) : null;
            if (targeted != null && (!targeted.isBody || !anatomy.hasRemainingOuterParts())) {
                boolean matchesBodyCube = targeted.isBody && (
                        "body_core".equals(name)
                                || "core_inner".equals(name)
                                || "exposed_ribs_left".equals(name)
                                || "exposed_ribs_right".equals(name)
                                || "exposed_spine".equals(name)
                                || (!sp.legacyDedicated && "body_outer".equals(name) && isUniversalBodyOuterVisible(anatomy, sp))
                );
                if (name.equals(targeted.boneName) || matchesBodyCube) {
                    isHighlighted = true;
                    progress = anatomy.cutProgress();
                }
            }
        } else {
            String targetPrep = anatomy.targetedPrepBoneName();
            if (targetPrep != null && name.equals(targetPrep)) {
                isHighlighted = true;
                progress = SableClientButcheryController.getPrepStretchForBone(anatomy.sessionId(), name, partialTick);
            }
        }

        if (!isHighlighted || "v_hat_rim".equals(name)) {
            return;
        }

        float pulse = 0.5F + 0.5F * Mth.sin((gameTime + partialTick) * 0.25F);
        float baseAlpha = 0.20F + 0.45F * pulse;
        float alpha = Mth.clamp(baseAlpha + 0.16F * progress, 0.20F, 0.82F);
        float r = 1.00F;
        float g = cuttingStage ? Mth.lerp(progress, 0.90F, 0.14F) : Mth.lerp(progress, 0.92F, 0.72F);
        float b = cuttingStage ? Mth.lerp(progress, 0.58F, 0.12F) : Mth.lerp(progress, 0.62F, 0.22F);
        int glowArgb = packArgb(alpha, r, g, b);

        VertexConsumer glowVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_PART_HIGHLIGHT));
        float inflate = concealedRib ? 1.06F : 1.035F;

        poseStack.pushPose();
        RenderUtil.translateToPivotPoint(poseStack, bone);
        if (inflate > 1.001F) {
            poseStack.scale(inflate, inflate, inflate);
        }
        RenderUtil.translateAwayFromPivotPoint(poseStack, bone);
        renderGeoCubes(poseStack, bone, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowArgb);
        poseStack.popPose();
    }

    private static void renderGeoCubes(
            PoseStack poseStack,
            GeoBone bone,
            VertexConsumer buffer,
            int packedLight,
            int packedOverlay,
            int colorArgb
    ) {
        float a = ((colorArgb >>> 24) & 0xFF) / 255.0F;
        float r = ((colorArgb >>> 16) & 0xFF) / 255.0F;
        float g = ((colorArgb >>> 8) & 0xFF) / 255.0F;
        float b = (colorArgb & 0xFF) / 255.0F;

        for (GeoCube cube : bone.getCubes()) {
            poseStack.pushPose();
            RenderUtil.translateToPivotPoint(poseStack, cube);
            RenderUtil.rotateMatrixAroundCube(poseStack, cube);
            RenderUtil.translateAwayFromPivotPoint(poseStack, cube);

            PoseStack.Pose pose = poseStack.last();
            Matrix4f posMat = pose.pose();
            Vector3f normal = new Vector3f();
            Vector4f vtx = new Vector4f();

            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                normal.set(quad.normal());
                RenderUtil.fixInvertedFlatCube(cube, normal);
                pose.normal().transform(normal);
                if (normal.lengthSquared() > 1.0E-6F) {
                    normal.normalize();
                }

                for (GeoVertex vertex : quad.vertices()) {
                    Vector3f vp = vertex.position();
                    vtx.set(vp.x(), vp.y(), vp.z(), 1.0F);
                    posMat.transform(vtx);
                    buffer.addVertex(vtx.x(), vtx.y(), vtx.z())
                            .setColor(r, g, b, a)
                            .setUv(vertex.texU(), vertex.texV())
                            .setOverlay(packedOverlay)
                            .setLight(packedLight)
                            .setNormal(normal.x(), normal.y(), normal.z());
                }
            }

            poseStack.popPose();
        }
    }

    private static void renderVolumetricCutGuideGeo(
            PoseStack poseStack,
            Matrix4f partGeoPose,
            PartSpec part,
            float cutProgress,
            boolean locked,
            float time,
            MultiBufferSource bufferSource
    ) {
        float baseAlpha = Mth.lerp(cutProgress, locked ? 0.76F : 0.66F, 1.00F);
        float pulse = Math.min(1.0F, baseAlpha + 0.18F * Mth.sin(time * 0.28F) * (1.0F - cutProgress * 0.55F));

        float rBot = Mth.lerp(cutProgress, 1.00F, 0.78F);
        float gBot = Mth.lerp(cutProgress, 0.94F, 0.04F);
        float bBot = Mth.lerp(cutProgress, 0.72F, 0.06F);
        float rTop = Mth.lerp(cutProgress, 1.00F, 0.98F);
        float gTop = Mth.lerp(cutProgress, 0.97F, 0.18F);
        float bTop = Mth.lerp(cutProgress, 0.86F, 0.18F);

        poseStack.pushPose();
        poseStack.mulPose(partGeoPose);
        if (part.boneName.startsWith("ribs_") || part.boneName.startsWith("breast_")) {
            poseStack.translate(part.boneBoxCenterX * 0.25F, 0.0F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        } else if ("loin_back".equals(part.boneName) || part.isBody) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }

        float hw = (part.guideWidthPx * 0.44F) * PIXEL;
        float hh = (part.guideHeightPx * Mth.lerp(cutProgress, 0.22F, 0.36F)) * PIXEL;
        float slabHalf = Mth.lerp(cutProgress, 0.003F, 0.012F);
        float ribbonH = Mth.lerp(cutProgress, 0.005F, 0.014F);
        float discD = Math.max(0.055F, Math.min(part.boneHalfW, part.boneHalfD) + 0.025F);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_CUT_GUIDE));
        PoseStack.Pose pose = poseStack.last();
        int full = LightTexture.FULL_BRIGHT;

        drawTintedQuad(pose, vc, -hw, -hh, slabHalf, hw, -hh, slabHalf, hw, hh, slabHalf, -hw, hh, slabHalf,
                0, 0, 1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, full);
        drawTintedQuad(pose, vc, hw, -hh, -slabHalf, -hw, -hh, -slabHalf, -hw, hh, -slabHalf, hw, hh, -slabHalf,
                0, 0, -1, rBot, gBot, bBot, pulse, rTop, gTop, bTop, full);
        drawTintedQuad(pose, vc, -hw, 0.0F, -discD, hw, 0.0F, -discD, hw, 0.0F, discD, -hw, 0.0F, discD,
                0, 1, 0, rBot, gBot, bBot, Math.min(1.0F, pulse * 0.78F), rTop, gTop, bTop, full);
        drawTintedQuad(pose, vc, -hw, hh - ribbonH, -slabHalf * 1.4F, hw, hh - ribbonH, -slabHalf * 1.4F,
                hw, hh + ribbonH, slabHalf * 1.4F, -hw, hh + ribbonH, slabHalf * 1.4F,
                0, 1, 0, rBot, gBot, bBot, Math.min(1.0F, pulse + 0.14F), rTop, gTop, bTop, full);

        if (cutProgress > 0.03F) {
            float slitHalfW = hw * Mth.clamp(0.45F + cutProgress * 0.58F, 0.0F, 1.0F);
            float slitHalfZ = slabHalf * (0.55F + cutProgress * 0.65F);
            float slitAlpha = Math.min(0.96F, 0.35F + 0.65F * cutProgress);
            drawTintedQuad(pose, vc,
                    -slitHalfW, hh + 0.002F, -slitHalfZ,
                    slitHalfW, hh + 0.002F, -slitHalfZ,
                    slitHalfW, hh + 0.002F, slitHalfZ,
                    -slitHalfW, hh + 0.002F, slitHalfZ,
                    0, 1, 0, 0.24F, 0.01F, 0.02F, slitAlpha, 0.55F, 0.04F, 0.05F, full);
        }

        poseStack.popPose();
    }

    private static void renderLiveSkinningDetailsGeo(
            PoseStack poseStack,
            Matrix4f boneGeoPose,
            PrepZoneSpec zone,
            TorsoAnatomyInfo anatomy,
            float progress,
            float time,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        Vector3f upLocal = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f tangLocal = new Vector3f(0.0F, 0.0F, 1.0F);
        Vector3f bitangLocal = new Vector3f(1.0F, 0.0F, 0.0F);

        float halfSeam = Mth.clamp(Math.max(zone.boneHalfW, zone.boneHalfD) * 0.85F, 0.055F, 0.145F);
        float flapWidth = Mth.clamp(Math.min(zone.boneHalfW, zone.boneHalfD) * 1.45F, 0.065F, 0.155F);

        poseStack.pushPose();
        poseStack.mulPose(boneGeoPose);

        VertexConsumer fxConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEX_CUT_GUIDE));
        PoseStack.Pose pose = poseStack.last();

        if (progress < 0.20F) {
            float guideAlpha = (1.0F - Mth.clamp(progress / 0.20F, 0.0F, 1.0F)) * (anatomy.isCameraLocked() ? 0.62F : 0.44F);
            guideAlpha *= (0.78F + 0.22F * Mth.sin(time * 0.26F));
            for (int d = -2; d <= 2; d++) {
                float s0 = (d - 0.30F) * (halfSeam * 0.38F);
                float s1 = (d + 0.30F) * (halfSeam * 0.38F);
                Vector3f p0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, -0.008F, s0);
                Vector3f p1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, 0.008F, s0);
                Vector3f p2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, 0.008F, s1);
                Vector3f p3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.014F, -0.008F, s1);
                drawTintedQuad(pose, fxConsumer, p0.x(), p0.y(), p0.z(), p1.x(), p1.y(), p1.z(),
                        p2.x(), p2.y(), p2.z(), p3.x(), p3.y(), p3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        0.98F, 0.92F, 0.72F, guideAlpha, 0.98F, 0.92F, 0.72F, LightTexture.FULL_BRIGHT);
            }
        }

        if (progress > 0.12F) {
            float bedReveal = Mth.clamp((progress - 0.12F) / 0.88F, 0.0F, 1.0F);
            float bedEase = bedReveal * bedReveal * (3.0F - 2.0F * bedReveal);
            float bedWidth = flapWidth * (0.14F + 0.96F * bedEase);
            float bedHalfL = halfSeam * (0.85F + 0.15F * bedEase);

            Vector3f m0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, -flapWidth * 0.12F, -bedHalfL);
            Vector3f m1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, bedWidth, -bedHalfL);
            Vector3f m2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, bedWidth, bedHalfL);
            Vector3f m3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0085F, -flapWidth * 0.12F, bedHalfL);
            drawTintedQuad(pose, fxConsumer, m0.x(), m0.y(), m0.z(), m1.x(), m1.y(), m1.z(),
                    m2.x(), m2.y(), m2.z(), m3.x(), m3.y(), m3.z(),
                    upLocal.x(), upLocal.y(), upLocal.z(),
                    0.58F, 0.10F, 0.12F, 0.95F, 0.78F, 0.22F, 0.24F, LightTexture.FULL_BRIGHT);

            if (progress > 0.14F && progress < 0.56F) {
                float scrapeShrink = 1.0F - Mth.clamp((progress - 0.18F) / 0.36F, 0.0F, 1.0F);
                float memWidth = bedWidth * (0.28F + 0.72F * scrapeShrink);
                float memStartB = bedWidth - memWidth;
                float memAlpha = Mth.clamp(scrapeShrink * 1.15F, 0.0F, 0.88F);
                Vector3f f0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, memStartB, -bedHalfL * 0.96F);
                Vector3f f1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, bedWidth, -bedHalfL * 0.96F);
                Vector3f f2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, bedWidth, bedHalfL * 0.96F);
                Vector3f f3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0102F, memStartB, bedHalfL * 0.96F);
                drawTintedQuad(pose, fxConsumer, f0.x(), f0.y(), f0.z(), f1.x(), f1.y(), f1.z(),
                        f2.x(), f2.y(), f2.z(), f3.x(), f3.y(), f3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        0.96F, 0.86F, 0.70F, memAlpha, 0.92F, 0.74F, 0.60F, packedLight);
            }
        }

        if (progress > 0.02F) {
            float slitGrow = Mth.clamp(progress / 0.55F, 0.05F, 1.0F);
            float slitHalfL = halfSeam * slitGrow;
            float slitHalfW = Mth.lerp(progress, 0.004F, 0.024F);
            Vector3f c0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, -slitHalfW, -slitHalfL);
            Vector3f c1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, slitHalfW, -slitHalfL);
            Vector3f c2 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, slitHalfW, slitHalfL);
            Vector3f c3 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.0105F, -slitHalfW, slitHalfL);
            drawTintedQuad(pose, fxConsumer, c0.x(), c0.y(), c0.z(), c1.x(), c1.y(), c1.z(),
                    c2.x(), c2.y(), c2.z(), c3.x(), c3.y(), c3.z(),
                    upLocal.x(), upLocal.y(), upLocal.z(),
                    0.34F, 0.02F, 0.03F, 0.95F, 0.72F, 0.06F, 0.07F, LightTexture.FULL_BRIGHT);
        }

        if (progress > 0.08F) {
            float peel = Mth.clamp((progress - 0.08F) / 0.92F, 0.0F, 1.0F);
            float peelEase = peel * peel * (3.0F - 2.0F * peel);
            float[] coatRgb = resolveSkinFlapColor(anatomy);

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

                Vector3f o0 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i], ptsB[i], -halfSeam);
                Vector3f o1 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i], ptsB[i], halfSeam);
                Vector3f o2 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i + 1], ptsB[i + 1], halfSeam);
                Vector3f o3 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i + 1], ptsB[i + 1], -halfSeam);
                float shade = 1.0F - i * 0.045F;
                drawTintedQuad(pose, fxConsumer, o0.x(), o0.y(), o0.z(), o1.x(), o1.y(), o1.z(),
                        o2.x(), o2.y(), o2.z(), o3.x(), o3.y(), o3.z(),
                        upLocal.x(), upLocal.y(), upLocal.z(),
                        coatRgb[0] * shade, coatRgb[1] * shade, coatRgb[2] * shade, 0.97F,
                        coatRgb[0] * 0.85F, coatRgb[1] * 0.85F, coatRgb[2] * 0.85F, packedLight);

                Vector3f in0 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i] - 0.002F, ptsB[i], halfSeam);
                Vector3f in1 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i] - 0.002F, ptsB[i], -halfSeam);
                Vector3f in2 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i + 1] - 0.002F, ptsB[i + 1], -halfSeam);
                Vector3f in3 = pointOnFrame(upLocal, bitangLocal, tangLocal, ptsU[i + 1] - 0.002F, ptsB[i + 1], halfSeam);
                drawTintedQuad(pose, fxConsumer, in0.x(), in0.y(), in0.z(), in1.x(), in1.y(), in1.z(),
                        in2.x(), in2.y(), in2.z(), in3.x(), in3.y(), in3.z(),
                        -upLocal.x(), -upLocal.y(), -upLocal.z(),
                        0.78F, 0.26F, 0.28F, 0.97F, 0.92F, 0.56F, 0.54F, LightTexture.FULL_BRIGHT);
            }

            for (int sIdx = 0; sIdx < 8; sIdx++) {
                float breakAt = 0.22F + sIdx * 0.085F;
                if (progress >= breakAt) {
                    continue;
                }
                float tension = Mth.clamp((progress - 0.10F) / Math.max(0.08F, breakAt - 0.10F), 0.0F, 1.0F);
                float vib = Mth.sin(time * 30.0F + sIdx * 1.7F) * 0.0028F * tension;
                float tPos = (-0.84F + 0.24F * sIdx) * halfSeam;
                float wHalf = 0.0034F * (1.0F - 0.35F * tension);

                float bedB = (sIdx % 2 == 0) ? 0.008F : -0.008F;
                float flapU = ptsU[1] * 0.45F + ptsU[2] * 0.55F;
                float flapB = ptsB[1] * 0.45F + ptsB[2] * 0.55F + vib;

                Vector3f st0 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.011F, bedB, tPos - wHalf);
                Vector3f st1 = pointOnFrame(upLocal, bitangLocal, tangLocal, 0.011F, bedB, tPos + wHalf);
                Vector3f st2 = pointOnFrame(upLocal, bitangLocal, tangLocal, flapU, flapB, tPos + wHalf * 0.7F);
                Vector3f st3 = pointOnFrame(upLocal, bitangLocal, tangLocal, flapU, flapB, tPos - wHalf * 0.7F);
                float strandAlpha = 0.88F - 0.25F * tension;
                float fatTint = (sIdx % 3 == 0) ? 0.98F : 0.94F;
                drawTintedQuad(pose, fxConsumer, st0.x(), st0.y(), st0.z(), st1.x(), st1.y(), st1.z(),
                        st2.x(), st2.y(), st2.z(), st3.x(), st3.y(), st3.z(),
                        tangLocal.x(), tangLocal.y(), tangLocal.z(),
                        fatTint, 0.82F, 0.72F, strandAlpha, 0.98F, 0.90F, 0.84F, packedLight);
                drawTintedQuad(pose, fxConsumer, st1.x(), st1.y(), st1.z(), st0.x(), st0.y(), st0.z(),
                        st3.x(), st3.y(), st3.z(), st2.x(), st2.y(), st2.z(),
                        -tangLocal.x(), -tangLocal.y(), -tangLocal.z(),
                        fatTint, 0.82F, 0.72F, strandAlpha, 0.98F, 0.90F, 0.84F, packedLight);
            }
        }

        poseStack.popPose();
    }

    private static void renderLiveXpbdOrgans(
            MobRagdollPartBlockEntity blockEntity,
            TorsoAnatomyInfo anatomy,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
        if (container == null) {
            return;
        }
        SubLevel sub = container.getSubLevel(anatomy.torsoSubLevelId());
        if (!(sub instanceof ClientSubLevel cSub) || cSub.isRemoved()) {
            return;
        }
        BlockPos bp = blockEntity.getBlockPos();
        Vec3 origin = new Vec3(bp.getX(), bp.getY(), bp.getZ());
        Vec3 p0 = cSub.logicalPose().transformPosition(origin);
        Vec3 px = cSub.logicalPose().transformPosition(origin.add(1.0D, 0.0D, 0.0D)).subtract(p0);
        Vec3 py = cSub.logicalPose().transformPosition(origin.add(0.0D, 1.0D, 0.0D)).subtract(p0);
        Vec3 pz = cSub.logicalPose().transformPosition(origin.add(0.0D, 0.0D, 1.0D)).subtract(p0);

        Matrix4f localToWorld = new Matrix4f(
                (float) px.x, (float) px.y, (float) px.z, 0.0F,
                (float) py.x, (float) py.y, (float) py.z, 0.0F,
                (float) pz.x, (float) pz.y, (float) pz.z, 0.0F,
                (float) p0.x, (float) p0.y, (float) p0.z, 1.0F
        );
        if (Math.abs(localToWorld.determinant()) < 1.0E-8F) {
            return;
        }
        Matrix4f worldToLocal = new Matrix4f(localToWorld).invert();
        CarcassOrganRenderer.renderOrganStateInLocalSpace(
                anatomy.organState(),
                anatomy.species().tissueType,
                worldToLocal,
                partialTick,
                poseStack,
                bufferSource,
                packedLight
        );
    }

    private static boolean isOuterLimbBone(CarcassSpecies sp, String name) {
        if ("head".equals(name) || name.startsWith("head_")
                || "v_arms".equals(name) || "v_hat".equals(name) || "v_hat_rim".equals(name) || "v_nose".equals(name)
                || name.startsWith("leg_") || name.startsWith("arm_")
                || name.startsWith("wing_") || name.startsWith("fin_")
                || name.startsWith("rods_") || name.startsWith("tentacles_")
                || "tail".equals(name) || "abdomen".equals(name)
                || "wool_head".equals(name) || name.startsWith("wool_leg_")) {
            return true;
        }
        PartSpec part = sp.getPartByBoneName(name);
        return part != null && !part.isTorsoCut && !part.isBody;
    }

    private static boolean shouldHideTorsoBone(TorsoAnatomyInfo anatomy, CarcassSpecies sp, String name) {
        boolean prepared = anatomy.prepared();
        int prepMask = anatomy.prepMask();
        int partsMask = anatomy.partsMask();

        switch (name) {
            case "body_feathered", "body_hide", "wool_body" -> {
                return prepared;
            }
            case "body_outer" -> {
                return !sp.legacyDedicated && !isUniversalBodyOuterVisible(anatomy, sp);
            }
            case "body_raw", "body_core", "core_inner" -> {
                return sp.legacyDedicated ? !prepared : isUniversalBodyOuterVisible(anatomy, sp);
            }
            case "exposed_ribs_left" -> {
                return !prepared || (!sp.legacyDedicated && isUniversalBodyOuterVisible(anatomy, sp))
                        || hasAnyPartIntact(sp, partsMask, "ribs_left", "gunpowder_left", "breast_left");
            }
            case "exposed_ribs_right" -> {
                return !prepared || (!sp.legacyDedicated && isUniversalBodyOuterVisible(anatomy, sp))
                        || hasAnyPartIntact(sp, partsMask, "ribs_right", "gunpowder_right", "breast_right");
            }
            case "exposed_spine" -> {
                PartSpec loin = sp.getPartByBoneName("loin_back");
                return !prepared || (loin != null && !loin.isBody && (partsMask & loin.bit) != 0);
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
            return (prepMask & zone.bit) == 0;
        }

        PartSpec part = sp.getPartByBoneName(name);
        if (part != null && !part.isBody) {
            if (!sp.legacyDedicated && ("ribs_left".equals(name) || "ribs_right".equals(name)
                    || "gunpowder_left".equals(name) || "gunpowder_right".equals(name))) {
                return isUniversalBodyOuterVisible(anatomy, sp) || (partsMask & part.bit) == 0;
            }
            return (part.isTorsoCut && !prepared) || (partsMask & part.bit) == 0;
        }

        PartSpec stumpOwner = sp.getPartByStumpName(name);
        if (stumpOwner != null) {
            return (partsMask & stumpOwner.bit) != 0;
        }

        return false;
    }

    private static boolean isUniversalBodyOuterVisible(TorsoAnatomyInfo anatomy, CarcassSpecies sp) {
        PartSpec leftRibs = sp.getPartByBoneName("ribs_left");
        if (leftRibs == null) leftRibs = sp.getPartByBoneName("gunpowder_left");
        PartSpec rightRibs = sp.getPartByBoneName("ribs_right");
        if (rightRibs == null) rightRibs = sp.getPartByBoneName("gunpowder_right");
        if (leftRibs != null || rightRibs != null) {
            if (sp.prepType == CarcassSpecies.PrepType.HIDE && anatomy.prepared()) {
                return false;
            }
            boolean leftSevered = leftRibs != null && (anatomy.partsMask() & leftRibs.bit) == 0;
            boolean rightSevered = rightRibs != null && (anatomy.partsMask() & rightRibs.bit) == 0;
            return !(leftSevered || rightSevered);
        }
        return true;
    }

    private static boolean isConcealedUniversalRib(TorsoAnatomyInfo anatomy, CarcassSpecies sp, String name) {
        if (sp.legacyDedicated || !isUniversalBodyOuterVisible(anatomy, sp)) {
            return false;
        }
        if (!"ribs_left".equals(name) && !"ribs_right".equals(name)
                && !"gunpowder_left".equals(name) && !"gunpowder_right".equals(name)) {
            return false;
        }
        PartSpec part = sp.getPartByBoneName(name);
        return part != null && (anatomy.partsMask() & part.bit) != 0;
    }

    private static boolean hasAnyPartIntact(CarcassSpecies sp, int partsMask, String... boneNames) {
        for (String name : boneNames) {
            PartSpec p = sp.getPartByBoneName(name);
            if (p != null && (partsMask & p.bit) != 0) {
                return true;
            }
        }
        return false;
    }

    private static ResourceLocation resolveOuterTexture(MobRagdollPartBlockEntity blockEntity, TorsoAnatomyInfo anatomy) {
        CarcassSpecies sp = anatomy.species();
        if (sp.legacyDedicated) {
            if (sp.hasPrepStage()) {
                int total = sp.prepZones().size();
                int stage = Mth.clamp(total - Integer.bitCount(anatomy.prepMask() & sp.allPrepMask()), 0, total);
                return ResourceLocation.fromNamespaceAndPath(
                        RealisticButcheryMod.MOD_ID, "textures/entity/" + sp.id + "_carcass_" + stage + ".png");
            }
            return ResourceLocation.fromNamespaceAndPath(
                    RealisticButcheryMod.MOD_ID, "textures/entity/" + sp.id + "_carcass.png");
        }
        return SableClientButcheryController.resolveSkinnedTexture(blockEntity, blockEntity.texture());
    }

    private record RenderTextureResult(VertexConsumer consumer, int light) {
    }

    private static RenderTextureResult resolveBoneRenderType(
            CarcassSpecies sp,
            String boneName,
            ResourceLocation outerTex,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        if (!sp.legacyDedicated && isInternalAnatomyBone(boneName)) {
            TissueType tissue = sp.tissueType;
            boolean glowCore = tissue.emissiveInterior && ("body_core".equals(boneName) || "core_inner".equals(boneName));
            RenderType rt = glowCore
                    ? RenderType.entityTranslucentEmissive(tissue.tissueTexture)
                    : RenderType.entityCutoutNoCull(tissue.tissueTexture);
            return new RenderTextureResult(bufferSource.getBuffer(rt), glowCore ? LightTexture.FULL_BRIGHT : packedLight);
        }
        RenderType rt = "slime".equals(sp.id)
                ? RenderType.entityTranslucent(outerTex)
                : RenderType.entityCutoutNoCull(outerTex);
        int light = isVanillaGlowingSpecies(sp) ? LightTexture.FULL_BRIGHT : packedLight;
        return new RenderTextureResult(bufferSource.getBuffer(rt), light);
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

    private static int resolveBoneTint(TorsoAnatomyInfo anatomy, CarcassSpecies sp, String name) {
        int colour = 0xFFFFFFFF;
        if ("sheep".equals(sp.id) && name.startsWith("wool_")) {
            int dyeArgb = 0xFF000000 | (Sheep.getColor(anatomy.woolColor()) & 0x00FFFFFF);
            colour = multiplyArgb(colour, dyeArgb);
        }
        if (anatomy.onFire()) {
            colour = multiplyArgb(colour, 0xFFB8A28E);
        }
        return colour;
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

    private static float[] computeMidBounds(MobRagdollPartBlockEntity be) {
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
        for (MobRagdollPartBlockEntity.Quad q : be.quads()) {
            for (MobRagdollPartBlockEntity.Vertex v : q.vertices()) {
                minX = Math.min(minX, v.x());
                minY = Math.min(minY, v.y());
                minZ = Math.min(minZ, v.z());
                maxX = Math.max(maxX, v.x());
                maxY = Math.max(maxY, v.y());
                maxZ = Math.max(maxZ, v.z());
            }
        }
        if (!Float.isFinite(minX)) {
            return new float[]{0.0F, 0.0F, 0.0F};
        }
        return new float[]{(minX + maxX) * 0.5F, (minY + maxY) * 0.5F, (minZ + maxZ) * 0.5F};
    }

    private static float sanitizeScale(float raw) {
        if (!Float.isFinite(raw) || raw <= 0.0F) {
            return 1.0F;
        }
        return Mth.clamp(raw, 0.05F, 4.0F);
    }

    private static Quaternionf inverseOrIdentity(Quaternionf q) {
        if (!Float.isFinite(q.x()) || !Float.isFinite(q.y()) || !Float.isFinite(q.z()) || !Float.isFinite(q.w())
                || q.lengthSquared() < 1.0E-6F) {
            return new Quaternionf();
        }
        return q.normalize().invert();
    }

    private static int packArgb(float alpha, float r, float g, float b) {
        return (Mth.clamp(Math.round(alpha * 255.0F), 1, 255) << 24)
                | (Mth.clamp(Math.round(r * 255.0F), 0, 255) << 16)
                | (Mth.clamp(Math.round(g * 255.0F), 0, 255) << 8)
                | Mth.clamp(Math.round(b * 255.0F), 0, 255);
    }

    private static Vector3f pointOnFrame(Vector3f up, Vector3f bitang, Vector3f tang, float u, float b, float t) {
        return new Vector3f(
                up.x() * u + bitang.x() * b + tang.x() * t,
                up.y() * u + bitang.y() * b + tang.y() * t,
                up.z() * u + bitang.z() * b + tang.z() * t
        );
    }

    private static float[] resolveSkinFlapColor(TorsoAnatomyInfo anatomy) {
        CarcassSpecies sp = anatomy.species();
        if ("villager".equals(sp.id) || "wandering_trader".equals(sp.id)) {
            if ("wandering_trader".equals(sp.id)) {
                return new float[]{0.20F, 0.34F, 0.64F};
            }
            if (anatomy.villagerProfession() != null) {
                return switch (anatomy.villagerProfession().getPath()) {
                    case "butcher" -> new float[]{0.82F, 0.80F, 0.78F};
                    case "librarian" -> new float[]{0.56F, 0.18F, 0.18F};
                    case "cleric" -> new float[]{0.44F, 0.22F, 0.54F};
                    case "nitwit" -> new float[]{0.26F, 0.54F, 0.28F};
                    default -> new float[]{0.56F, 0.42F, 0.30F};
                };
            }
            return new float[]{0.56F, 0.42F, 0.30F};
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
