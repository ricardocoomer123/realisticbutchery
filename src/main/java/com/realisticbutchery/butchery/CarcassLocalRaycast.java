package com.realisticbutchery.butchery;

import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Optional;

/**
 * Performs exact ray-to-part and ray-to-prep-zone intersection in <b>Carcass Local Space</b>
 * by transforming the player's eye ray through the inverse of {@link CarcassDeathAnimation}'s
 * live torso yaw/pitch/roll and articulated per-joint rotations.
 */
public final class CarcassLocalRaycast {
    private CarcassLocalRaycast() {
    }

    public static Optional<Vec3> clipOrContains(AABB box, Vec3 start, Vec3 end) {
        if (box.contains(start)) {
            return Optional.of(start);
        }
        return box.clip(start, end);
    }

    public static PartSpec.RayHit raycastPart(
            AbstractCarcassEntity carcass,
            Vec3 rayStart,
            Vec3 rayEnd,
            float partialTick
    ) {
        if (carcass == null) {
            return null;
        }
        Matrix4f carcassToEntity = CarcassDeathAnimation.buildCarcassToEntityMatrix(carcass, partialTick);
        if (Math.abs(carcassToEntity.determinant()) < 1.0E-8F) {
            return PartSpec.raycastPart(carcass, rayStart, rayEnd);
        }
        Matrix4f entityToCarcass = new Matrix4f(carcassToEntity).invert();

        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());

        Vec3 relStart = rayStart.subtract(cx, cy, cz);
        Vec3 relEnd = rayEnd.subtract(cx, cy, cz);
        Vec3 carcassStart = transformPos(entityToCarcass, relStart);
        Vec3 carcassEnd = transformPos(entityToCarcass, relEnd);

        CarcassSpecies species = carcass.getSpecies();
        int partsMask = carcass.getPartsMask();

        PartSpec bestUnlocked = null;
        Vec3 bestUnlockedWorldHit = null;
        double bestUnlockedDistSq = Double.MAX_VALUE;

        // Pass 1: intersect all present & unlocked parts directly (prevents locked ribs/loin grazing from hiding legs)
        for (PartSpec candidate : species.parts()) {
            if ((partsMask & candidate.bit) == 0 || !carcass.isPartUnlocked(candidate)) {
                continue;
            }

            boolean articulated = !candidate.isBody && !candidate.isTorsoCut;
            Matrix4f boneToCarcass = articulated
                    ? CarcassDeathAnimation.buildBoneToCarcassMatrix(carcass, candidate.boneName, partialTick)
                    : null;

            Vec3 localStart = carcassStart;
            Vec3 localEnd = carcassEnd;
            if (boneToCarcass != null) {
                if (Math.abs(boneToCarcass.determinant()) < 1.0E-8F) {
                    continue;
                }
                Matrix4f carcassToBone = new Matrix4f(boneToCarcass).invert();
                localStart = transformPos(carcassToBone, carcassStart);
                localEnd = transformPos(carcassToBone, carcassEnd);
            }

            float inflate = candidate.isBody ? 0.0F : 0.008F;
            Optional<Vec3> clip = clipOrContains(candidate.getCarcassLocalAABB(inflate), localStart, localEnd);
            if (clip.isPresent()) {
                Vec3 inCarcass = (boneToCarcass != null) ? transformPos(boneToCarcass, clip.get()) : clip.get();
                Vec3 inEntity = transformPos(carcassToEntity, inCarcass);
                Vec3 worldHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                double distSq = rayStart.distanceToSqr(worldHit);
                if (distSq < bestUnlockedDistSq) {
                    bestUnlockedDistSq = distSq;
                    bestUnlocked = candidate;
                    bestUnlockedWorldHit = worldHit;
                }
            }
        }

        // Pass 2: solid inner body occlusion only if the thick middle of the torso sits clearly in front of an unlocked limb
        if (bestUnlocked != null && !bestUnlocked.isBody) {
            PartSpec bodyPart = species.getBodyPart();
            if ((partsMask & bodyPart.bit) != 0 && !carcass.isPartUnlocked(bodyPart)) {
                AABB bodyBox = bodyPart.getCarcassLocalAABB(-0.025F);
                Optional<Vec3> bodyClip = bodyBox.contains(carcassStart)
                        ? Optional.empty()
                        : bodyBox.clip(carcassStart, carcassEnd);
                if (bodyClip.isPresent()) {
                    Vec3 inEntity = transformPos(carcassToEntity, bodyClip.get());
                    Vec3 bodyWorldHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                    double bodyDistSq = rayStart.distanceToSqr(bodyWorldHit);
                    if (bodyDistSq + 0.06D < bestUnlockedDistSq) {
                        return null;
                    }
                }
            }
        }

        return bestUnlocked != null ? new PartSpec.RayHit(bestUnlocked, bestUnlockedWorldHit) : null;
    }

    public static PrepZoneSpec.RayHit raycastPrepZone(
            AbstractCarcassEntity carcass,
            Vec3 rayStart,
            Vec3 rayEnd,
            float partialTick
    ) {
        if (carcass == null) {
            return null;
        }
        Matrix4f carcassToEntity = CarcassDeathAnimation.buildCarcassToEntityMatrix(carcass, partialTick);
        if (Math.abs(carcassToEntity.determinant()) < 1.0E-8F) {
            return PrepZoneSpec.raycastZone(carcass, rayStart, rayEnd);
        }
        Matrix4f entityToCarcass = new Matrix4f(carcassToEntity).invert();

        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());

        Vec3 relStart = rayStart.subtract(cx, cy, cz);
        Vec3 relEnd = rayEnd.subtract(cx, cy, cz);
        Vec3 carcassStart = transformPos(entityToCarcass, relStart);
        Vec3 carcassEnd = transformPos(entityToCarcass, relEnd);

        CarcassSpecies species = carcass.getSpecies();
        int prepMask = carcass.getPrepMask();
        boolean mirrorX = CarcassDeathAnimation.shouldMirrorPrepX(carcass, partialTick);

        PrepZoneSpec best = null;
        Vec3 bestWorldHit = null;
        double bestDistSq = Double.MAX_VALUE;

        // Pass 1: direct hit against inflated prep flap zones
        for (PrepZoneSpec zone : species.prepZones()) {
            if ((prepMask & zone.bit) == 0) {
                continue;
            }
            Optional<Vec3> clip = clipOrContains(zone.getCarcassLocalAABB(mirrorX, 0.048F), carcassStart, carcassEnd);
            if (clip.isPresent()) {
                Vec3 inEntity = transformPos(carcassToEntity, clip.get());
                Vec3 worldHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                double distSq = rayStart.distanceToSqr(worldHit);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = zone;
                    bestWorldHit = worldHit;
                }
            }
        }

        if (best != null) {
            return new PrepZoneSpec.RayHit(best, bestWorldHit);
        }

        // Pass 2 (Eye-Level Hull Fallback): hitting the side of an unprepared hide/wool/feathered body
        // cleanly selects the nearest remaining prep zone
        if (prepMask != 0) {
            Optional<Vec3> hullClip = clipOrContains(species.getPrepHullLocalAABB(), carcassStart, carcassEnd);
            if (hullClip.isPresent()) {
                Vec3 hullHitLocal = hullClip.get();
                PrepZoneSpec nearestZone = null;
                double nearestDistSq = Double.MAX_VALUE;
                for (PrepZoneSpec zone : species.prepZones()) {
                    if ((prepMask & zone.bit) == 0) {
                        continue;
                    }
                    Vec3 zoneCenter = zone.getCarcassLocalAABB(mirrorX, 0.0F).getCenter();
                    double dSq = zoneCenter.distanceToSqr(hullHitLocal);
                    if (dSq < nearestDistSq) {
                        nearestDistSq = dSq;
                        nearestZone = zone;
                    }
                }
                if (nearestZone != null) {
                    Vec3 inEntity = transformPos(carcassToEntity, hullHitLocal);
                    Vec3 worldHullHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                    return new PrepZoneSpec.RayHit(nearestZone, worldHullHit);
                }
            }
        }

        return null;
    }

    /**
     * Dynamically classifies paired left/right parts as {@code Upper} or {@code Lower} based on
     * live world Y height relative to their anatomical counterpart (still works after counterpart severing).
     */
    public static String getRelativeHeightLabelKey(
            AbstractCarcassEntity carcass,
            PartSpec part,
            float partialTick
    ) {
        if (carcass == null || part == null || part.counterpartBoneName == null) {
            return null;
        }
        PartSpec counterpart = carcass.getSpecies().getPartByBoneName(part.counterpartBoneName);
        if (counterpart == null) {
            return null;
        }
        Vec3 selfCenter = CarcassDeathAnimation.getPartWorldBoxCenter(carcass, part, partialTick);
        Vec3 otherCenter = CarcassDeathAnimation.getPartWorldBoxCenter(carcass, counterpart, partialTick);
        double dy = selfCenter.y - otherCenter.y;
        if (dy > 0.03D) {
            return "hud.realisticbutchery.pos_top";
        }
        if (dy < -0.03D) {
            return "hud.realisticbutchery.pos_bottom";
        }
        return null;
    }

    private static Vec3 transformPos(Matrix4f mat, Vec3 v) {
        Vector3f p = new Vector3f((float) v.x, (float) v.y, (float) v.z);
        mat.transformPosition(p);
        return new Vec3(p.x(), p.y(), p.z());
    }
}
