package com.realisticbutchery.butchery;

import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Immutable specification for an anatomical cutting zone on any {@link AbstractCarcassEntity},
 * carrying both tight bone-local OBB bounds (for live animated bone collision) and
 * fall-side-aware rendered pixel coordinates (for server drops, particles, and fallback bounds).
 */
public final class PartSpec {
    public final int index;
    public final int bit;
    public final boolean isBody;
    public final boolean isTorsoCut;
    public final int requiredClearedMask;
    public final String boneName;
    public final String counterpartBoneName;
    public final String stumpBoneName;
    public final String langKey;

    public final float restRollDeg;
    public final float restPivotYPx;
    public final float restShiftYPx;
    public final float geoAnchorX;
    public final float geoAnchorY;
    public final float geoAnchorZ;
    public final float geoBoxX;
    public final float geoBoxY;
    public final float geoBoxZ;

    public final float anchorX;
    public final float anchorY;
    public final float anchorZ;
    public final float boxAnchorX;
    public final float boxAnchorY;
    public final float boxAnchorZ;
    public final float halfW;
    public final float halfH;
    public final float halfD;

    // Exact bone-local OBB center and half-extents (in blocks, relative to bone's GeckoLib pivot)
    public final float boneBoxCenterX;
    public final float boneBoxCenterY;
    public final float boneBoxCenterZ;
    public final float boneHalfW;
    public final float boneHalfH;
    public final float boneHalfD;

    public final float guideWidthPx;
    public final float guideHeightPx;
    public final float guideYawDeg;
    public final float guideRollDeg;
    public final float knifeTargetRollDeg;
    public final float knifeTargetYawDeg;
    public final float knifeTargetPitchDeg;
    public final float seamGeoX;
    public final float seamGeoZ;
    public final float defaultSwipeAngleRad;
    public final float ejectLocalX;
    public final float ejectLocalY;
    public final float ejectLocalZ;

    public PartSpec(
            int index,
            String boneName,
            String stumpBoneName,
            String langKey,
            float restRollDeg,
            float restPivotYPx,
            float restShiftYPx,
            float geoAnchorX, float geoAnchorY, float geoAnchorZ,
            float geoBoxX, float geoBoxY, float geoBoxZ,
            float exactHalfWPx, float exactHalfHPx, float exactHalfDPx,
            float guideWidthPx, float guideHeightPx, float guideYawDeg, float guideRollDeg,
            float knifeTargetRollDeg, float knifeTargetYawDeg, float knifeTargetPitchDeg,
            float seamGeoX, float seamGeoZ,
            float defaultSwipeAngleRad,
            float ejectLocalX, float ejectLocalY, float ejectLocalZ
    ) {
        this(
                index, boneName, stumpBoneName, langKey,
                resolveRequiredClearedMask(boneName),
                restRollDeg, restPivotYPx, restShiftYPx,
                geoAnchorX, geoAnchorY, geoAnchorZ,
                geoBoxX, geoBoxY, geoBoxZ,
                exactHalfWPx, exactHalfHPx, exactHalfDPx,
                guideWidthPx, guideHeightPx, guideYawDeg, guideRollDeg,
                knifeTargetRollDeg, knifeTargetYawDeg, knifeTargetPitchDeg,
                seamGeoX, seamGeoZ, defaultSwipeAngleRad,
                ejectLocalX, ejectLocalY, ejectLocalZ
        );
    }

    public PartSpec(
            int index,
            String boneName,
            String stumpBoneName,
            String langKey,
            int requiredClearedMask,
            float restRollDeg,
            float restPivotYPx,
            float restShiftYPx,
            float geoAnchorX, float geoAnchorY, float geoAnchorZ,
            float geoBoxX, float geoBoxY, float geoBoxZ,
            float exactHalfWPx, float exactHalfHPx, float exactHalfDPx,
            float guideWidthPx, float guideHeightPx, float guideYawDeg, float guideRollDeg,
            float knifeTargetRollDeg, float knifeTargetYawDeg, float knifeTargetPitchDeg,
            float seamGeoX, float seamGeoZ,
            float defaultSwipeAngleRad,
            float ejectLocalX, float ejectLocalY, float ejectLocalZ
    ) {
        this.index = index;
        this.bit = 1 << index;
        this.isBody = "body".equals(boneName);
        this.isTorsoCut = boneName.startsWith("ribs_")
                || "loin_back".equals(boneName)
                || boneName.startsWith("breast_")
                || boneName.startsWith("gunpowder_")
                || "core_inner".equals(boneName)
                || "abdomen".equals(boneName);
        this.requiredClearedMask = requiredClearedMask;
        this.boneName = boneName;
        this.counterpartBoneName = resolveCounterpartBoneName(boneName);
        this.stumpBoneName = stumpBoneName;
        this.langKey = langKey;

        this.restRollDeg = restRollDeg;
        this.restPivotYPx = restPivotYPx;
        this.restShiftYPx = restShiftYPx;
        this.geoAnchorX = geoAnchorX;
        this.geoAnchorY = geoAnchorY;
        this.geoAnchorZ = geoAnchorZ;
        this.geoBoxX = geoBoxX;
        this.geoBoxY = geoBoxY;
        this.geoBoxZ = geoBoxZ;

        Vec3 renderedAnchor = CarcassSpecies.geoPixelsToRenderedPixels(
                restRollDeg, restPivotYPx, restShiftYPx, geoAnchorX, geoAnchorY, geoAnchorZ);
        this.anchorX = (float) renderedAnchor.x;
        this.anchorY = (float) renderedAnchor.y;
        this.anchorZ = (float) renderedAnchor.z;
        Vec3 renderedBox = CarcassSpecies.geoPixelsToRenderedPixels(
                restRollDeg, restPivotYPx, restShiftYPx, geoBoxX, geoBoxY, geoBoxZ);
        this.boxAnchorX = (float) renderedBox.x;
        this.boxAnchorY = (float) renderedBox.y;
        this.boxAnchorZ = (float) renderedBox.z;
        this.halfW = exactHalfWPx;
        this.halfH = exactHalfHPx;
        this.halfD = exactHalfDPx;

        // GeckoLib negates Bedrock X for both pivot and cube coordinates
        this.boneBoxCenterX = -(geoBoxX - geoAnchorX) / 16.0F;
        this.boneBoxCenterY = (geoBoxY - geoAnchorY) / 16.0F;
        this.boneBoxCenterZ = (geoBoxZ - geoAnchorZ) / 16.0F;
        this.boneHalfW = exactHalfWPx / 16.0F;
        this.boneHalfH = exactHalfHPx / 16.0F;
        this.boneHalfD = exactHalfDPx / 16.0F;

        this.guideWidthPx = guideWidthPx;
        this.guideHeightPx = guideHeightPx;
        this.guideYawDeg = guideYawDeg;
        this.guideRollDeg = guideRollDeg;
        this.knifeTargetRollDeg = knifeTargetRollDeg;
        this.knifeTargetYawDeg = knifeTargetYawDeg;
        this.knifeTargetPitchDeg = knifeTargetPitchDeg;
        this.seamGeoX = seamGeoX;
        this.seamGeoZ = seamGeoZ;
        this.defaultSwipeAngleRad = defaultSwipeAngleRad;
        this.ejectLocalX = ejectLocalX;
        this.ejectLocalY = ejectLocalY;
        this.ejectLocalZ = ejectLocalZ;
    }

    private static int resolveRequiredClearedMask(String boneName) {
        return 0;
    }

    private static String resolveCounterpartBoneName(String boneName) {
        return switch (boneName) {
            case "wing_left" -> "wing_right";
            case "wing_right" -> "wing_left";
            case "arm_left" -> "arm_right";
            case "arm_right" -> "arm_left";
            case "fin_left" -> "fin_right";
            case "fin_right" -> "fin_left";
            case "tentacles_left" -> "tentacles_right";
            case "tentacles_right" -> "tentacles_left";
            case "rods_left" -> "rods_right";
            case "rods_right" -> "rods_left";
            case "head_left" -> "head_right";
            case "head_right" -> "head_left";
            case "leg_left" -> "leg_right";
            case "leg_right" -> "leg_left";
            case "leg_front_left" -> "leg_front_right";
            case "leg_front_right" -> "leg_front_left";
            case "leg_back_left" -> "leg_back_right";
            case "leg_back_right" -> "leg_back_left";
            case "ribs_left" -> "ribs_right";
            case "ribs_right" -> "ribs_left";
            case "gunpowder_left" -> "gunpowder_right";
            case "gunpowder_right" -> "gunpowder_left";
            case "breast_left" -> "breast_right";
            case "breast_right" -> "breast_left";
            default -> null;
        };
    }

    public record RayHit(PartSpec part, Vec3 hitPos) {
    }

    /**
     * Converts a model-local direction/offset vector back into world space matching {@code 180 - yaw}.
     */
    public static Vec3 localVectorToWorld(float yawDeg, double lx, double ly, double lz) {
        double yawRad = Math.toRadians(yawDeg);
        double cos = Math.cos(yawRad);
        double sin = Math.sin(yawRad);

        double wx = -lx * cos + lz * sin;
        double wz = -lx * sin - lz * cos;
        return new Vec3(wx, ly, wz);
    }

    public AABB getBoneLocalAABB(float inflateBlocks) {
        return new AABB(
                this.boneBoxCenterX - this.boneHalfW - inflateBlocks,
                this.boneBoxCenterY - this.boneHalfH - inflateBlocks,
                this.boneBoxCenterZ - this.boneHalfD - inflateBlocks,
                this.boneBoxCenterX + this.boneHalfW + inflateBlocks,
                this.boneBoxCenterY + this.boneHalfH + inflateBlocks,
                this.boneBoxCenterZ + this.boneHalfD + inflateBlocks
        );
    }

    /**
     * Exact upright model-space AABB in blocks (with GeckoLib X-negation), matching {@code .geo.json} cube bounds.
     */
    public AABB getCarcassLocalAABB(float inflateBlocks) {
        double cx = -this.geoBoxX / 16.0D;
        double cy = this.geoBoxY / 16.0D;
        double cz = this.geoBoxZ / 16.0D;
        return new AABB(
                cx - this.boneHalfW - inflateBlocks,
                cy - this.boneHalfH - inflateBlocks,
                cz - this.boneHalfD - inflateBlocks,
                cx + this.boneHalfW + inflateBlocks,
                cy + this.boneHalfH + inflateBlocks,
                cz + this.boneHalfD + inflateBlocks
        );
    }

    /**
     * Joint pivot coordinates in upright carcass model-space (blocks), matching GeckoLib X-negation.
     */
    public Vec3 getPivotInCarcassLocal() {
        return new Vec3(-this.geoAnchorX / 16.0D, this.geoAnchorY / 16.0D, this.geoAnchorZ / 16.0D);
    }

    private Vec3 renderedPixelsForCarcass(Entity carcass, float gx, float gy, float gz) {
        int fallSide = (carcass instanceof AbstractCarcassEntity ac) ? ac.getFallSide() : 1;
        if (fallSide == 1) {
            return (gx == this.geoAnchorX && gy == this.geoAnchorY && gz == this.geoAnchorZ)
                    ? new Vec3(this.anchorX, this.anchorY, this.anchorZ)
                    : new Vec3(this.boxAnchorX, this.boxAnchorY, this.boxAnchorZ);
        }
        return CarcassSpecies.geoPixelsToRenderedPixels(
                this.restRollDeg * fallSide, this.restPivotYPx, this.restShiftYPx, gx, gy, gz);
    }

    public Vec3 getWorldCenter(Entity carcass) {
        if (carcass instanceof AbstractCarcassEntity ac) {
            return ac.position().add(CarcassDeathAnimation.getPartLocalOffset(ac, this, 1.0F));
        }
        Vec3 px = renderedPixelsForCarcass(carcass, this.geoAnchorX, this.geoAnchorY, this.geoAnchorZ);
        return carcass.position().add(localVectorToWorld(
                carcass.getYRot(), px.x / 16.0D, px.y / 16.0D, px.z / 16.0D));
    }

    public Vec3 getWorldBoxCenter(Entity carcass) {
        if (carcass instanceof AbstractCarcassEntity ac) {
            return CarcassDeathAnimation.getPartWorldBoxCenter(ac, this, 1.0F);
        }
        Vec3 px = renderedPixelsForCarcass(carcass, this.geoBoxX, this.geoBoxY, this.geoBoxZ);
        return carcass.position().add(localVectorToWorld(
                carcass.getYRot(), px.x / 16.0D, px.y / 16.0D, px.z / 16.0D));
    }

    /**
     * Returns a unit horizontal vector aligned with this joint's physical cut seam in world space.
     */
    public Vec3 getWorldSeamDirection(Entity carcass) {
        Vec3 dir = localVectorToWorld(carcass.getYRot(), -this.seamGeoX, 0.0D, this.seamGeoZ);
        double lenSq = dir.x * dir.x + dir.z * dir.z;
        if (lenSq < 1.0E-6D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        double inv = 1.0D / Math.sqrt(lenSq);
        return new Vec3(dir.x * inv, 0.0D, dir.z * inv);
    }

    public AABB getWorldAABB(Entity carcass) {
        Vec3 center = getWorldBoxCenter(carcass);
        double yawRad = Math.toRadians(carcass.getYRot());
        double cos = Math.cos(yawRad);
        double sin = Math.sin(yawRad);

        double wx = (Math.abs(this.halfW * cos) + Math.abs(this.halfD * sin)) / 16.0D;
        double wz = (Math.abs(this.halfW * sin) + Math.abs(this.halfD * cos)) / 16.0D;
        double wy = this.halfH / 16.0D;

        return new AABB(
                center.x - wx, center.y - wy, center.z - wz,
                center.x + wx, center.y + wy, center.z + wz
        );
    }

    /**
     * Fallback horizontal XZ lookup used only if live bone matrices are not yet cached.
     */
    public static PartSpec findTouchingPartHorizontal(AbstractCarcassEntity carcass, double worldX, double worldZ) {
        CarcassSpecies species = carcass.getSpecies();
        int partsMask = carcass.getPartsMask();
        if ((partsMask & species.outerPartsMask()) == 0) {
            PartSpec body = species.getBodyPart();
            if ((partsMask & body.bit) == 0) {
                return null;
            }
            Vec3 center = body.getWorldBoxCenter(carcass);
            return body.getWorldAABB(carcass).inflate(0.035D).contains(worldX, center.y, worldZ) ? body : null;
        }

        PartSpec best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (PartSpec candidate : species.outerParts()) {
            if ((partsMask & candidate.bit) == 0) {
                continue;
            }
            Vec3 boxCenter = candidate.getWorldBoxCenter(carcass);
            AABB box = candidate.getWorldAABB(carcass).inflate(0.035D);
            if (!box.contains(worldX, boxCenter.y, worldZ)) {
                continue;
            }
            Vec3 jointCenter = candidate.getWorldCenter(carcass);
            double dx = jointCenter.x - worldX;
            double dz = jointCenter.z - worldZ;
            double distSq = dx * dx + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Fallback 3D AABB raycast used only if live bone matrices are not yet cached.
     */
    public static RayHit raycastPart(AbstractCarcassEntity carcass, Vec3 start, Vec3 end) {
        CarcassSpecies species = carcass.getSpecies();
        int partsMask = carcass.getPartsMask();
        if ((partsMask & species.outerPartsMask()) == 0) {
            PartSpec body = species.getBodyPart();
            if ((partsMask & body.bit) == 0) {
                return null;
            }
            Optional<Vec3> clip = CarcassLocalRaycast.clipOrContains(body.getWorldAABB(carcass).inflate(0.025D), start, end);
            return clip.map(pos -> new RayHit(body, pos)).orElse(null);
        }

        PartSpec best = null;
        Vec3 bestHit = null;
        double bestDistSq = Double.MAX_VALUE;

        for (PartSpec candidate : species.outerParts()) {
            if ((partsMask & candidate.bit) == 0) {
                continue;
            }
            Optional<Vec3> clip = CarcassLocalRaycast.clipOrContains(candidate.getWorldAABB(carcass).inflate(0.025D), start, end);
            if (clip.isPresent()) {
                double distSq = start.distanceToSqr(clip.get());
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = candidate;
                    bestHit = clip.get();
                }
            }
        }
        return best != null ? new RayHit(best, bestHit) : null;
    }
}
