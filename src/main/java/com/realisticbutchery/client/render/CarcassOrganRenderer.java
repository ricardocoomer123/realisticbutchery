package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.client.physics.OrganPhysicsSimulation;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders live XPBD soft-body internal organs (heart, liver, lungs, stomach) and segmented
 * 3D tubular intestine chains spilling out of opened {@link AbstractCarcassEntity} torsos.
 */
public final class CarcassOrganRenderer {
    public static final ResourceLocation TEX_ORGAN_TISSUE =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/organ_tissue.png");

    private static final int TUBE_SIDES = 6;

    private CarcassOrganRenderer() {
    }

    public static void renderOrgans(
            AbstractCarcassEntity entity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        OrganPhysicsSimulation.OrganState state = OrganPhysicsSimulation.getState(entity.getId());
        if (state == null || !state.initialized) {
            return;
        }
        double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
        double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
        renderOrganState(state, entity.getSpecies().tissueType, ex, ey, ez, null, partialTick, poseStack, bufferSource, packedLight);
    }

    public static void renderOrganStateInLocalSpace(
            OrganPhysicsSimulation.OrganState state,
            TissueType tissue,
            Matrix4f worldToLocal,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        if (state == null || !state.initialized || worldToLocal == null) {
            return;
        }
        renderOrganState(state, tissue, 0.0D, 0.0D, 0.0D, worldToLocal, partialTick, poseStack, bufferSource, packedLight);
    }

    private static void renderOrganState(
            OrganPhysicsSimulation.OrganState state,
            TissueType tissue,
            double ex,
            double ey,
            double ez,
            @javax.annotation.Nullable Matrix4f worldToLocal,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        boolean glow = tissue.emissiveInterior;
        int light = glow ? LightTexture.FULL_BRIGHT : packedLight;

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_ORGAN_TISSUE));
        PoseStack.Pose pose = poseStack.last();

        float baseTintR = 1.0F;
        float baseTintG = 1.0F;
        float baseTintB = 1.0F;
        switch (tissue) {
            case ROTTEN_UNDEAD -> {
                baseTintR = 0.55F;
                baseTintG = 0.72F;
                baseTintB = 0.40F;
            }
            case ENDER_VOID -> {
                baseTintR = 0.72F;
                baseTintG = 0.34F;
                baseTintB = 0.98F;
            }
            case SCULK_SOUL -> {
                baseTintR = 0.18F;
                baseTintG = 0.75F;
                baseTintB = 0.85F;
            }
            case SLIME_GEL -> {
                baseTintR = 0.52F;
                baseTintG = 0.92F;
                baseTintB = 0.44F;
            }
            case ARTHROPOD_CHITIN -> {
                baseTintR = 0.62F;
                baseTintG = 0.85F;
                baseTintB = 0.34F;
            }
            case SEA_FISH -> {
                baseTintR = 0.98F;
                baseTintG = 0.62F;
                baseTintB = 0.66F;
            }
            default -> {
            }
        }

        // 1. Render soft tethered visceral organs
        Vector3f pos = new Vector3f();
        for (OrganPhysicsSimulation.SoftOrgan organ : state.organs) {
            pos.set(
                    Mth.lerp(partialTick, organ.prevPos.x(), organ.currPos.x()) - (float) ex,
                    Mth.lerp(partialTick, organ.prevPos.y(), organ.currPos.y()) - (float) ey,
                    Mth.lerp(partialTick, organ.prevPos.z(), organ.currPos.z()) - (float) ez
            );
            if (worldToLocal != null) {
                worldToLocal.transformPosition(pos);
            }
            float r = Mth.clamp(organ.kind.tintR * baseTintR, 0.05F, 1.0F);
            float g = Mth.clamp(organ.kind.tintG * baseTintG, 0.05F, 1.0F);
            float b = Mth.clamp(organ.kind.tintB * baseTintB, 0.05F, 1.0F);

            float rx = organ.radius * organ.pulseScale;
            float ry = organ.radius * (organ.kind == OrganPhysicsSimulation.OrganKind.LUNG_LEFT
                    || organ.kind == OrganPhysicsSimulation.OrganKind.LUNG_RIGHT ? 1.25F : 0.88F) * organ.pulseScale;
            float rz = organ.radius * (organ.kind == OrganPhysicsSimulation.OrganKind.STOMACH ? 1.32F : 1.05F) * organ.pulseScale;
            drawOrganPod(pose, consumer, pos.x(), pos.y(), pos.z(), rx, ry, rz, r, g, b, light);
        }

        // 2. Render continuous 6-sided tubular XPBD intestine coils
        Vector3f[] pts = new Vector3f[OrganPhysicsSimulation.INTESTINE_NODES];
        for (int i = 0; i < pts.length; i++) {
            pts[i] = new Vector3f();
        }
        Vector3f tangent = new Vector3f();
        Vector3f normal = new Vector3f();
        Vector3f binormal = new Vector3f();
        Vector3f[] prevRing = new Vector3f[TUBE_SIDES];
        Vector3f[] currRing = new Vector3f[TUBE_SIDES];
        for (int k = 0; k < TUBE_SIDES; k++) {
            prevRing[k] = new Vector3f();
            currRing[k] = new Vector3f();
        }

        for (OrganPhysicsSimulation.IntestineChain chain : state.chains) {
            for (int i = 0; i < OrganPhysicsSimulation.INTESTINE_NODES; i++) {
                pts[i].set(
                        Mth.lerp(partialTick, chain.prevPos[i].x(), chain.currPos[i].x()) - (float) ex,
                        Mth.lerp(partialTick, chain.prevPos[i].y(), chain.currPos[i].y()) - (float) ey,
                        Mth.lerp(partialTick, chain.prevPos[i].z(), chain.currPos[i].z()) - (float) ez
                );
                if (worldToLocal != null) {
                    worldToLocal.transformPosition(pts[i]);
                }
            }

            float gutR = Mth.clamp(0.86F * baseTintR, 0.08F, 1.0F);
            float gutG = Mth.clamp(0.56F * baseTintG, 0.06F, 1.0F);
            float gutB = Mth.clamp(0.54F * baseTintB, 0.06F, 1.0F);

            for (int i = 0; i < OrganPhysicsSimulation.INTESTINE_NODES; i++) {
                if (i == 0) {
                    tangent.set(pts[1]).sub(pts[0]);
                } else if (i == OrganPhysicsSimulation.INTESTINE_NODES - 1) {
                    tangent.set(pts[i]).sub(pts[i - 1]);
                } else {
                    tangent.set(pts[i + 1]).sub(pts[i - 1]);
                }
                if (tangent.lengthSquared() < 1.0E-6F) {
                    tangent.set(0.0F, 1.0F, 0.0F);
                } else {
                    tangent.normalize();
                }

                if (i == 0) {
                    Vector3f ref = Math.abs(tangent.y()) < 0.85F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
                    normal.set(tangent).cross(ref).normalize();
                } else {
                    // Parallel transport frame projection to avoid twisting
                    float proj = normal.dot(tangent);
                    normal.sub(tangent.x() * proj, tangent.y() * proj, tangent.z() * proj);
                    if (normal.lengthSquared() < 1.0E-5F) {
                        Vector3f ref = Math.abs(tangent.y()) < 0.85F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
                        normal.set(tangent).cross(ref);
                    }
                    normal.normalize();
                }
                binormal.set(tangent).cross(normal).normalize();

                float u = (float) i / (float) (OrganPhysicsSimulation.INTESTINE_NODES - 1);
                float wave = 0.88F + 0.14F * Mth.sin(u * Mth.PI * 5.0F + state.ageTicks * 0.25F);
                float radius = chain.tubeRadius * (1.05F - 0.35F * u) * wave;

                for (int k = 0; k < TUBE_SIDES; k++) {
                    float angle = k * (Mth.TWO_PI / TUBE_SIDES);
                    float ca = Mth.cos(angle);
                    float sa = Mth.sin(angle);
                    currRing[k].set(
                            pts[i].x() + (normal.x() * ca + binormal.x() * sa) * radius,
                            pts[i].y() + (normal.y() * ca + binormal.y() * sa) * radius,
                            pts[i].z() + (normal.z() * ca + binormal.z() * sa) * radius
                    );
                }

                if (i > 0) {
                    float rootShade = 0.65F + 0.35F * Math.min(1.0F, u * 2.4F);
                    float r0 = gutR * rootShade;
                    float g0 = gutG * rootShade;
                    float b0 = gutB * rootShade;
                    float v0 = (i - 1) / (float) (OrganPhysicsSimulation.INTESTINE_NODES - 1);
                    float v1 = u;

                    for (int k = 0; k < TUBE_SIDES; k++) {
                        int kn = (k + 1) % TUBE_SIDES;
                        Vector3f a0 = prevRing[k];
                        Vector3f b0p = prevRing[kn];
                        Vector3f c0 = currRing[kn];
                        Vector3f d0 = currRing[k];

                        float nx = (a0.x() + b0p.x()) * 0.5F - pts[i - 1].x();
                        float ny = (a0.y() + b0p.y()) * 0.5F - pts[i - 1].y();
                        float nz = (a0.z() + b0p.z()) * 0.5F - pts[i - 1].z();
                        float nLen = Mth.sqrt(nx * nx + ny * ny + nz * nz);
                        if (nLen > 1.0E-4F) {
                            nx /= nLen;
                            ny /= nLen;
                            nz /= nLen;
                        } else {
                            nx = 0.0F;
                            ny = 1.0F;
                            nz = 0.0F;
                        }

                        float u0 = (float) k / TUBE_SIDES;
                        float u1 = (float) (k + 1) / TUBE_SIDES;
                        consumer.addVertex(pose, a0.x(), a0.y(), a0.z()).setColor(r0, g0, b0, 1.0F).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                        consumer.addVertex(pose, b0p.x(), b0p.y(), b0p.z()).setColor(r0, g0, b0, 1.0F).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                        consumer.addVertex(pose, c0.x(), c0.y(), c0.z()).setColor(r0, g0, b0, 1.0F).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                        consumer.addVertex(pose, d0.x(), d0.y(), d0.z()).setColor(r0, g0, b0, 1.0F).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                    }
                }

                for (int k = 0; k < TUBE_SIDES; k++) {
                    prevRing[k].set(currRing[k]);
                }
            }
        }
    }

    private static void drawOrganPod(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float cx, float cy, float cz,
            float rx, float ry, float rz,
            float r, float g, float b,
            int light
    ) {
        // Tapered chamfered hexagonal organ pod (top, bottom, +4 angled side facets)
        float midR = 1.0F;
        float capR = 0.56F;
        float[][] ring = {
                {0.0F, 1.0F},
                {0.866F, 0.5F},
                {0.866F, -0.5F},
                {0.0F, -1.0F},
                {-0.866F, -0.5F},
                {-0.866F, 0.5F}
        };

        // Side faces (lower to mid, mid to upper)
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            float ax = ring[i][0];
            float az = ring[i][1];
            float bx = ring[j][0];
            float bz = ring[j][1];
            float nx = (ax + bx) * 0.5F;
            float nz = (az + bz) * 0.5F;

            // Upper belt
            quad(pose, consumer,
                    cx + ax * rx * midR, cy + ry * 0.25F, cz + az * rz * midR,
                    cx + bx * rx * midR, cy + ry * 0.25F, cz + bz * rz * midR,
                    cx + bx * rx * capR, cy + ry * 0.85F, cz + bz * rz * capR,
                    cx + ax * rx * capR, cy + ry * 0.85F, cz + az * rz * capR,
                    nx * 0.85F, 0.52F, nz * 0.85F, r, g, b, light);

            // Lower belt
            quad(pose, consumer,
                    cx + ax * rx * capR, cy - ry * 0.85F, cz + az * rz * capR,
                    cx + bx * rx * capR, cy - ry * 0.85F, cz + bz * rz * capR,
                    cx + bx * rx * midR, cy + ry * 0.25F, cz + bz * rz * midR,
                    cx + ax * rx * midR, cy + ry * 0.25F, cz + az * rz * midR,
                    nx * 0.90F, -0.42F, nz * 0.90F, r * 0.85F, g * 0.82F, b * 0.82F, light);
        }

        // Top & bottom caps
        quad(pose, consumer,
                cx - rx * capR * 0.5F, cy + ry * 0.85F, cz + rz * capR * 0.7F,
                cx + rx * capR * 0.5F, cy + ry * 0.85F, cz + rz * capR * 0.7F,
                cx + rx * capR * 0.5F, cy + ry * 0.85F, cz - rz * capR * 0.7F,
                cx - rx * capR * 0.5F, cy + ry * 0.85F, cz - rz * capR * 0.7F,
                0.0F, 1.0F, 0.0F, Math.min(1.0F, r * 1.12F), Math.min(1.0F, g * 1.12F), Math.min(1.0F, b * 1.12F), light);
        quad(pose, consumer,
                cx - rx * capR * 0.5F, cy - ry * 0.85F, cz - rz * capR * 0.7F,
                cx + rx * capR * 0.5F, cy - ry * 0.85F, cz - rz * capR * 0.7F,
                cx + rx * capR * 0.5F, cy - ry * 0.85F, cz + rz * capR * 0.7F,
                cx - rx * capR * 0.5F, cy - ry * 0.85F, cz + rz * capR * 0.7F,
                0.0F, -1.0F, 0.0F, r * 0.65F, g * 0.65F, b * 0.65F, light);
    }

    private static void quad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float r, float g, float b,
            int light
    ) {
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, 1.0F).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, 1.0F).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, 1.0F).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x3, y3, z3).setColor(r, g, b, 1.0F).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
