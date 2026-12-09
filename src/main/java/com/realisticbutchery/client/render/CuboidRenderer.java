package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction;

/**
 * Zero-dependency procedural cuboid mesh builder in 1/16th block (pixel) units
 * for Minecraft 1.21.1 VertexConsumer.
 */
public final class CuboidRenderer {
    private static final float PIXEL = 1.0F / 16.0F;

    private CuboidRenderer() {
    }

    public static void renderBox(
            PoseStack poseStack,
            VertexConsumer consumer,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            int packedLight,
            int packedOverlay
    ) {
        renderTintedBox(poseStack, consumer, x1, y1, z1, x2, y2, z2, 1.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
    }

    public static void renderTintedBox(
            PoseStack poseStack,
            VertexConsumer consumer,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float r, float g, float b, float a,
            int packedLight,
            int packedOverlay
    ) {
        for (Direction dir : Direction.values()) {
            renderFace(poseStack, consumer, dir, x1, y1, z1, x2, y2, z2, r, g, b, a, packedLight, packedOverlay);
        }
    }

    public static void renderFace(
            PoseStack poseStack,
            VertexConsumer consumer,
            Direction face,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float r, float g, float b, float a,
            int packedLight,
            int packedOverlay
    ) {
        PoseStack.Pose pose = poseStack.last();
        float minX = x1 * PIXEL;
        float minY = y1 * PIXEL;
        float minZ = z1 * PIXEL;
        float maxX = x2 * PIXEL;
        float maxY = y2 * PIXEL;
        float maxZ = z2 * PIXEL;

        float shade = switch (face) {
            case UP -> 1.0F;
            case DOWN -> 0.55F;
            case NORTH, SOUTH -> 0.82F;
            case EAST, WEST -> 0.70F;
        };

        float sr = r * shade;
        float sg = g * shade;
        float sb = b * shade;

        switch (face) {
            case UP -> quad(pose, consumer,
                    minX, maxY, minZ,
                    minX, maxY, maxZ,
                    maxX, maxY, maxZ,
                    maxX, maxY, minZ,
                    0, 1, 0, sr, sg, sb, a, packedLight, packedOverlay);
            case DOWN -> quad(pose, consumer,
                    minX, minY, maxZ,
                    minX, minY, minZ,
                    maxX, minY, minZ,
                    maxX, minY, maxZ,
                    0, -1, 0, sr, sg, sb, a, packedLight, packedOverlay);
            case NORTH -> quad(pose, consumer,
                    maxX, maxY, minZ,
                    maxX, minY, minZ,
                    minX, minY, minZ,
                    minX, maxY, minZ,
                    0, 0, -1, sr, sg, sb, a, packedLight, packedOverlay);
            case SOUTH -> quad(pose, consumer,
                    minX, maxY, maxZ,
                    minX, minY, maxZ,
                    maxX, minY, maxZ,
                    maxX, maxY, maxZ,
                    0, 0, 1, sr, sg, sb, a, packedLight, packedOverlay);
            case WEST -> quad(pose, consumer,
                    minX, maxY, minZ,
                    minX, minY, minZ,
                    minX, minY, maxZ,
                    minX, maxY, maxZ,
                    -1, 0, 0, sr, sg, sb, a, packedLight, packedOverlay);
            case EAST -> quad(pose, consumer,
                    maxX, maxY, maxZ,
                    maxX, minY, maxZ,
                    maxX, minY, minZ,
                    maxX, maxY, minZ,
                    1, 0, 0, sr, sg, sb, a, packedLight, packedOverlay);
        }
    }

    private static void quad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float r, float g, float b, float a,
            int packedLight,
            int packedOverlay
    ) {
        vertex(pose, consumer, x0, y0, z0, 0.0F, 0.0F, nx, ny, nz, r, g, b, a, packedLight, packedOverlay);
        vertex(pose, consumer, x1, y1, z1, 0.0F, 1.0F, nx, ny, nz, r, g, b, a, packedLight, packedOverlay);
        vertex(pose, consumer, x2, y2, z2, 1.0F, 1.0F, nx, ny, nz, r, g, b, a, packedLight, packedOverlay);
        vertex(pose, consumer, x3, y3, z3, 1.0F, 0.0F, nx, ny, nz, r, g, b, a, packedLight, packedOverlay);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            float r, float g, float b, float a,
            int packedLight,
            int packedOverlay
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(pose, nx, ny, nz);
    }
}
