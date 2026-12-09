package com.realisticbutchery.butchery;

import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Immutable specification for an interactive preparation zone on an {@link AbstractCarcassEntity}
 * (feather tufts on chickens, hide flaps on cows, wool patches on sheep), carrying both
 * bone-local OBB bounds and fall-side-aware world coordinates.
 */
public final class PrepZoneSpec {
    public final int index;
    public final int bit;
    public final String boneName;
    public final String langKey;
    public final float restRollDeg;
    public final float restPivotYPx;
    public final float restShiftYPx;
    public final float geoAnchorX;
    public final float geoAnchorY;
    public final float geoAnchorZ;
    public final boolean mirrorXOnLeftFall;

    public final float anchorX;
    public final float anchorY;
    public final float anchorZ;
    public final float halfW;
    public final float halfH;
    public final float halfD;

    // Bone-local half-extents (blocks, centered at prep bone pivot)
    public final float boneHalfW;
    public final float boneHalfH;
    public final float boneHalfD;

    public PrepZoneSpec(
            int index,
            String boneName,
            String langKey,
            float restRollDeg,
            float restPivotYPx,
            float restShiftYPx,
            float geoAnchorX, float geoAnchorY, float geoAnchorZ,
            float halfW, float halfH, float halfD,
            boolean mirrorXOnLeftFall
    ) {
        this.index = index;
        this.bit = 1 << index;
        this.boneName = boneName;
        this.langKey = langKey;
        this.restRollDeg = restRollDeg;
        this.restPivotYPx = restPivotYPx;
        this.restShiftYPx = restShiftYPx;
        this.geoAnchorX = geoAnchorX;
        this.geoAnchorY = geoAnchorY;
        this.geoAnchorZ = geoAnchorZ;
        this.mirrorXOnLeftFall = mirrorXOnLeftFall;

        Vec3 rendered = CarcassSpecies.geoPixelsToRenderedPixels(
                restRollDeg, restPivotYPx, restShiftYPx, geoAnchorX, geoAnchorY, geoAnchorZ);
        this.anchorX = (float) rendered.x;
        this.anchorY = (float) rendered.y;
        this.anchorZ = (float) rendered.z;
        this.halfW = halfW;
        this.halfH = halfH;
        this.halfD = halfD;

        this.boneHalfW = halfW / 16.0F;
        this.boneHalfH = halfH / 16.0F;
        this.boneHalfD = halfD / 16.0F;
    }

    public record RayHit(PrepZoneSpec zone, Vec3 hitPos) {
    }

    public AABB getBoneLocalAABB(float inflateBlocks) {
        return new AABB(
                -(this.boneHalfW + inflateBlocks),
                -(this.boneHalfH + inflateBlocks),
                -(this.boneHalfD + inflateBlocks),
                this.boneHalfW + inflateBlocks,
                this.boneHalfH + inflateBlocks,
                this.boneHalfD + inflateBlocks
        );
    }

    /**
     * Upright model-space AABB in blocks centered at this prep patch's {@code .geo.json} pivot
     * (accounting for left-fall mirroring on Cow/Sheep and GeckoLib X-negation).
     */
    public AABB getCarcassLocalAABB(boolean mirrorX, float inflateBlocks) {
        float effectiveGx = (mirrorX && this.mirrorXOnLeftFall) ? -this.geoAnchorX : this.geoAnchorX;
        double cx = -effectiveGx / 16.0D;
        double cy = this.geoAnchorY / 16.0D;
        double cz = this.geoAnchorZ / 16.0D;
        return new AABB(
                cx - this.boneHalfW - inflateBlocks,
                cy - this.boneHalfH - inflateBlocks,
                cz - this.boneHalfD - inflateBlocks,
                cx + this.boneHalfW + inflateBlocks,
                cy + this.boneHalfH + inflateBlocks,
                cz + this.boneHalfD + inflateBlocks
        );
    }

    public Vec3 getWorldCenter(Entity carcass) {
        if (carcass instanceof AbstractCarcassEntity ac) {
            return ac.position().add(CarcassDeathAnimation.getPrepLocalOffset(ac, this, 1.0F));
        }
        int fallSide = (carcass instanceof AbstractCarcassEntity ac) ? ac.getFallSide() : 1;
        Vec3 px;
        if (fallSide == 1) {
            px = new Vec3(this.anchorX, this.anchorY, this.anchorZ);
        } else {
            float effectiveGx = this.mirrorXOnLeftFall ? -this.geoAnchorX : this.geoAnchorX;
            px = CarcassSpecies.geoPixelsToRenderedPixels(
                    this.restRollDeg * fallSide, this.restPivotYPx, this.restShiftYPx,
                    effectiveGx, this.geoAnchorY, this.geoAnchorZ);
        }
        return carcass.position().add(PartSpec.localVectorToWorld(
                carcass.getYRot(), px.x / 16.0D, px.y / 16.0D, px.z / 16.0D));
    }

    public AABB getWorldAABB(Entity carcass) {
        Vec3 center = getWorldCenter(carcass);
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

    public static PrepZoneSpec findTouchingZoneHorizontal(AbstractCarcassEntity carcass, double worldX, double worldZ) {
        CarcassSpecies species = carcass.getSpecies();
        int prepMask = carcass.getPrepMask();
        PrepZoneSpec best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (PrepZoneSpec zone : species.prepZones()) {
            if ((prepMask & zone.bit) == 0) {
                continue;
            }
            Vec3 center = zone.getWorldCenter(carcass);
            AABB box = zone.getWorldAABB(carcass).inflate(0.045D);
            if (!box.contains(worldX, center.y, worldZ)) {
                continue;
            }
            double dx = center.x - worldX;
            double dz = center.z - worldZ;
            double distSq = dx * dx + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = zone;
            }
        }
        return best;
    }

    public static RayHit raycastZone(AbstractCarcassEntity carcass, Vec3 start, Vec3 end) {
        CarcassSpecies species = carcass.getSpecies();
        int prepMask = carcass.getPrepMask();
        PrepZoneSpec best = null;
        Vec3 bestHit = null;
        double bestDistSq = Double.MAX_VALUE;

        for (PrepZoneSpec zone : species.prepZones()) {
            if ((prepMask & zone.bit) == 0) {
                continue;
            }
            AABB box = zone.getWorldAABB(carcass).inflate(0.035D);
            Optional<Vec3> clip = CarcassLocalRaycast.clipOrContains(box, start, end);
            if (clip.isPresent()) {
                double distSq = start.distanceToSqr(clip.get());
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = zone;
                    bestHit = clip.get();
                }
            }
        }
        return best != null ? new RayHit(best, bestHit) : null;
    }
}
