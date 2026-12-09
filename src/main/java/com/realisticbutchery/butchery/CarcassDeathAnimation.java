package com.realisticbutchery.butchery;

import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Fallback/common pose evaluator synchronized with the GeckoLib {@code *.animation.json}
 * {@code anim.death_flop}/{@code anim.rest_side} curves for server drop origins and
 * pre-render/severed counterpart queries.
 */
public final class CarcassDeathAnimation {
    public static final float PIXEL = 1.0F / 16.0F;
    public static final float REST_ROLL_DEG = 88.0F;

    private CarcassDeathAnimation() {
    }

    public record BoneRot(float xDeg, float yDeg, float zDeg) {
        public float radX() {
            return this.xDeg * Mth.DEG_TO_RAD;
        }

        public float radY() {
            return this.yDeg * Mth.DEG_TO_RAD;
        }

        public float radZ() {
            return this.zDeg * Mth.DEG_TO_RAD;
        }
    }

    public record Pose(
            float rootPosYPx,
            BoneRot root,
            float squash,
            BoneRot head,
            BoneRot legFL,
            BoneRot legFR,
            BoneRot legBL,
            BoneRot legBR,
            BoneRot wingL,
            BoneRot wingR
    ) {
        public BoneRot getBoneRot(String boneName) {
            return switch (boneName) {
                case "root", "torso" -> this.root;
                case "head", "head_left", "head_right" -> this.head;
                case "leg_front_left", "arm_left", "fin_left" -> this.legFL;
                case "leg_front_right", "arm_right", "fin_right" -> this.legFR;
                case "leg_back_left", "leg_left", "tentacles_left", "tail" -> this.legBL;
                case "leg_back_right", "leg_right", "tentacles_right", "abdomen" -> this.legBR;
                case "wing_left", "rods_left" -> this.wingL;
                case "wing_right", "rods_right" -> this.wingR;
                default -> null;
            };
        }
    }

    public static Pose evaluate(AbstractCarcassEntity carcass, float partialTick) {
        CarcassSpecies species = carcass.getSpecies();
        int s = carcass.getFallSide() >= 0 ? 1 : -1;
        DeathChoreography choreo = DeathChoreography.byIndex(carcass.getDeathStyle());
        DeathRestPose rp = DeathRestPose.byIndex(carcass.getRestPoseIndex());
        float impactTick = (float) choreo.impactTick;
        float settleTick = (float) choreo.settleTick;
        float t = carcass.isSettled()
                ? settleTick
                : Mth.clamp(carcass.getDeathAge(partialTick), 0.0F, settleTick);

        float fallProgress = smootherstep(0.0F, impactTick, t);
        float settleProgress = smootherstep(impactTick * 0.55F, settleTick, t);

        boolean humanoid = DeathRestPose.usesHumanoidOrientation(species.rigType);
        float targetPitch = humanoid ? rp.humanoidPitchDeg : rp.horizPitchDeg;
        float targetYaw = humanoid ? rp.humanoidYawDeg : rp.horizYawDeg;
        float targetRoll = humanoid ? rp.humanoidRollDeg : rp.horizRollDeg;
        float shiftScale = humanoid ? rp.humanoidShiftScale : rp.horizShiftScale;

        float rootPitchDeg = targetPitch * fallProgress;
        float rootYawDeg = s * targetYaw * fallProgress;
        float rootRollDeg = s * targetRoll * fallProgress;

        float targetShiftY = species.restShiftYPx * shiftScale;
        float rootPosYPx = Mth.clamp(targetShiftY * fallProgress, Math.min(targetShiftY, 0.0F), 0.0F);

        float headX = rp.headX * settleProgress;
        float headY = s * rp.headY * settleProgress;
        float headZ = s * rp.headZ * settleProgress;

        BoneRot baseFL = new BoneRot(rp.limbFLX * settleProgress, rp.limbFLY * settleProgress, rp.limbFLZ * settleProgress);
        BoneRot baseFR = new BoneRot(rp.limbFRX * settleProgress, rp.limbFRY * settleProgress, rp.limbFRZ * settleProgress);
        BoneRot baseBL = new BoneRot(rp.limbBLX * settleProgress, rp.limbBLY * settleProgress, rp.limbBLZ * settleProgress);
        BoneRot baseBR = new BoneRot(rp.limbBRX * settleProgress, rp.limbBRY * settleProgress, rp.limbBRZ * settleProgress);

        BoneRot legFL;
        BoneRot legFR;
        BoneRot legBL;
        BoneRot legBR;
        if (s > 0) {
            legFL = baseFL;
            legFR = baseFR;
            legBL = baseBL;
            legBR = baseBR;
        } else {
            legFL = new BoneRot(baseFR.xDeg(), -baseFR.yDeg(), -baseFR.zDeg());
            legFR = new BoneRot(baseFL.xDeg(), -baseFL.yDeg(), -baseFL.zDeg());
            legBL = new BoneRot(baseBR.xDeg(), -baseBR.yDeg(), -baseBR.zDeg());
            legBR = new BoneRot(baseBL.xDeg(), -baseBL.yDeg(), -baseBL.zDeg());
        }

        BoneRot wingL = (species == CarcassSpecies.CHICKEN || species.rigType == CarcassSpecies.RigType.AVIAN
                || species.rigType == CarcassSpecies.RigType.FLYING || species.rigType == CarcassSpecies.RigType.DRAGON)
                ? legFL : new BoneRot(0.0F, 0.0F, 0.0F);
        BoneRot wingR = (species == CarcassSpecies.CHICKEN || species.rigType == CarcassSpecies.RigType.AVIAN
                || species.rigType == CarcassSpecies.RigType.FLYING || species.rigType == CarcassSpecies.RigType.DRAGON)
                ? legFR : new BoneRot(0.0F, 0.0F, 0.0F);

        return new Pose(
                rootPosYPx,
                new BoneRot(rootPitchDeg, rootYawDeg, rootRollDeg),
                0.0F,
                new BoneRot(headX, headY, headZ),
                legFL,
                legFR,
                legBL,
                legBR,
                wingL,
                wingR
        );
    }

    public static float computeGroundContactShiftY(
            float pivY,
            float pivZ,
            float boxX,
            float boxY,
            float boxZ,
            float hx,
            float hy,
            float hz,
            Quaternionf rootQuat
    ) {
        return computeGroundContactShiftY(pivY, pivZ, boxX, boxY, boxZ, hx, hy, hz, rootQuat, false);
    }

    public static float computeGroundContactShiftY(
            float pivY,
            float pivZ,
            float boxX,
            float boxY,
            float boxZ,
            float hx,
            float hy,
            float hz,
            Quaternionf rootQuat,
            boolean allowLift
    ) {
        Vector3f relCenter = new Vector3f(boxX, boxY - pivY, boxZ - pivZ);
        rootQuat.transform(relCenter);

        Matrix3f rotMat = rootQuat.get(new Matrix3f());
        float extY = Math.abs(rotMat.m01) * hx
                + Math.abs(rotMat.m11) * hy
                + Math.abs(rotMat.m21) * hz;
        float minY = pivY + relCenter.y() - extY;
        float shift = -minY - 0.15F;
        return allowLift ? Math.min(16.0F, shift) : Math.min(0.0F, shift);
    }

    public static float computeGroundContactShiftY(CarcassSpecies species, Quaternionf rootQuat) {
        return computeGroundContactShiftY(species, rootQuat, false);
    }

    public static float computeGroundContactShiftY(CarcassSpecies species, Quaternionf rootQuat, boolean allowLift) {
        PartSpec body = species.getBodyPart();
        float pivY = species.restPivotYPx;
        float pivZ = species.rootPivotZPx;

        float bx = body != null ? -body.geoBoxX : 0.0F;
        float by = body != null ? body.geoBoxY : pivY;
        float bz = body != null ? body.geoBoxZ : pivZ;

        float pad = species.legacyDedicated ? 0.0F : 0.35F;
        float hx = body != null ? Math.max(0.75F, body.boneHalfW * 16.0F - pad) : Math.max(0.75F, species.torsoHalfWPx);
        float hy = body != null ? Math.max(0.75F, body.boneHalfH * 16.0F - pad) : Math.max(0.75F, species.torsoHalfHPx);
        float hz = body != null ? Math.max(0.75F, body.boneHalfD * 16.0F - pad) : Math.max(0.75F, species.torsoHalfDPx);
        if (species.legacyDedicated) {
            hx = Math.max(hx, species.torsoHalfWPx);
            hy = Math.max(hy, species.torsoHalfHPx);
            hz = Math.max(hz, species.torsoHalfDPx);
        }

        return computeGroundContactShiftY(pivY, pivZ, bx, by, bz, hx, hy, hz, rootQuat, allowLift);
    }

    public static Quaternionf buildTurnQuaternion(boolean flipped, float turnYawDeg) {
        double half = Math.toRadians(turnYawDeg) * 0.5D;
        Quaternionf q = new Quaternionf(0.0F, (float) Math.sin(half), 0.0F, (float) Math.cos(half));
        if (flipped) {
            q.rotateZ(Mth.PI);
        }
        return q.normalize();
    }

    /**
     * Extracts exact horizontal ground yaw (degrees in [-180, 180)) from any horizontal 180-deg flip
     * composition {@code R(u_horiz, pi) * buildTurnQuaternion(oldFlipped, oldTurnYawDeg)} with zero drift.
     */
    public static float extractTurnYawDeg(Quaternionf qTurn, boolean targetFlipped) {
        Quaternionf pureYaw = new Quaternionf(qTurn);
        if (targetFlipped) {
            pureYaw.rotateZ(Mth.PI);
        }
        pureYaw.normalize();
        Vector3f fwd = new Vector3f(0.0F, 0.0F, 1.0F).rotate(pureYaw);
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(fwd.x(), fwd.z())));
    }

    public static Quaternionf applyHorizontalTurn(
            Quaternionf startTurnQuat,
            float axisLocalX,
            float axisLocalZ,
            float angleRad
    ) {
        float len = (float) Math.hypot(axisLocalX, axisLocalZ);
        float ax = len > 1.0E-4F ? (axisLocalX / len) : 0.0F;
        float az = len > 1.0E-4F ? (axisLocalZ / len) : 1.0F;
        return new Quaternionf().fromAxisAngleRad(ax, 0.0F, az, angleRad).mul(startTurnQuat).normalize();
    }

    public static Matrix4f buildCarcassToEntityMatrix(AbstractCarcassEntity carcass, float partialTick) {
        CarcassSpecies species = carcass.getSpecies();
        float totalScale = carcass.getVisualTotalScale();

        Pose pose = evaluate(carcass, partialTick);
        float lerpedYaw = Mth.rotLerp(partialTick, carcass.yRotO, carcass.getYRot());

        Quaternionf baseQuat = fromZYXEuler(pose.root().radX(), pose.root().radY(), pose.root().radZ());
        Quaternionf turnQuat = carcass.getLiveTurnQuaternion(partialTick);
        Quaternionf rootQuat = new Quaternionf(turnQuat).mul(baseQuat).normalize();

        boolean allowLift = carcass.isTurningOver() || carcass.getClientTurnDragProgress(partialTick) > 0.01F;
        float exactShiftY = computeGroundContactShiftY(species, rootQuat, allowLift);
        float rootY;
        if (carcass.isSettled() || carcass.isReadyForButchery()) {
            rootY = exactShiftY;
        } else {
            float impactTick = (float) DeathChoreography.byIndex(carcass.getDeathStyle()).impactTick;
            float fallProgress = smootherstep(0.0F, impactTick, carcass.getDeathAge(partialTick));
            rootY = Mth.lerp(fallProgress, 0.0F, exactShiftY);
        }

        return new Matrix4f()
                .rotateY((180.0F - lerpedYaw) * Mth.DEG_TO_RAD)
                .scale(totalScale, totalScale, totalScale)
                .translate(0.0F, rootY * PIXEL, 0.0F)
                .translate(0.0F, species.restPivotYPx * PIXEL, species.rootPivotZPx * PIXEL)
                .rotate(rootQuat)
                .translate(0.0F, -species.restPivotYPx * PIXEL, -species.rootPivotZPx * PIXEL);
    }

    /**
     * Constructs a quaternion matching GeckoLib's intrinsic ZYX bone rotation ({@code Rz(rz) * Ry(ry) * Rx(rx)}).
     */
    public static Quaternionf fromZYXEuler(float rxRad, float ryRad, float rzRad) {
        return new Quaternionf().rotationZYX(rzRad, ryRad, rxRad);
    }

    /**
     * Rolls the resting carcass around its true longitudinal spine axis so head and feet remain fixed on the ground.
     * Humanoid/Creeper rigs lie along bone-local Y; quadruped/horizontal rigs lie along bone-local Z.
     */
    public static Quaternionf buildSpineRollQuaternion(
            CarcassSpecies species,
            float baseRxRad,
            float baseRyRad,
            float baseRzRad,
            float rollRad
    ) {
        Quaternionf q = fromZYXEuler(baseRxRad, baseRyRad, baseRzRad);
        if (DeathRestPose.usesHumanoidOrientation(species.rigType)) {
            return q.rotateY(rollRad).normalize();
        }
        return q.rotateZ(rollRad).normalize();
    }

    /**
     * Extracts gimbal-safe ZYX Euler angles {@code (rx, ry, rz)} matching {@link Quaternionf#rotationZYX(float, float, float)}.
     */
    public static Vector3f extractZYXEuler(Quaternionf q, Vector3f dest) {
        Quaternionf nq = new Quaternionf(q).normalize();
        Matrix3f m = nq.get(new Matrix3f());
        // In column-major JOML Matrix3f for M = Rz(z)*Ry(y)*Rx(x):
        // col 0 row 2 (m02) = -sin(y), col 0 row 0 (m00) = cy*cz, col 0 row 1 (m01) = cy*sz
        // col 1 row 2 (m12) = cy*sx,  col 2 row 2 (m22) = cy*cx
        float sinY = Mth.clamp(-m.m02, -1.0F, 1.0F);
        float ry = (float) Math.asin(sinY);
        float rx;
        float rz;
        if (Math.abs(sinY) < 0.9999F) {
            rx = (float) Math.atan2(m.m12, m.m22);
            rz = (float) Math.atan2(m.m01, m.m00);
        } else {
            // Gimbal lock fallback (ry ~= +-90 deg)
            rx = 0.0F;
            rz = (float) Math.atan2(-m.m10, m.m11);
        }
        return dest.set(rx, ry, rz);
    }

    public static Matrix4f buildBoneToCarcassMatrix(AbstractCarcassEntity carcass, String boneName, float partialTick) {
        if ("torso".equals(boneName) || "root".equals(boneName)) {
            return new Matrix4f();
        }
        PartSpec part = carcass.getSpecies().getPartByBoneName(boneName);
        if (part == null) {
            return new Matrix4f();
        }

        Pose pose = evaluate(carcass, partialTick);
        BoneRot rot = pose.getBoneRot(boneName);
        if (rot == null) {
            return new Matrix4f();
        }
        float px = -part.geoAnchorX * PIXEL;
        float py = part.geoAnchorY * PIXEL;
        float pz = part.geoAnchorZ * PIXEL;
        return new Matrix4f()
                .translate(px, py, pz)
                .rotateZYX(rot.radZ(), rot.radY(), rot.radX())
                .translate(-px, -py, -pz);
    }

    public static boolean shouldMirrorPrepX(AbstractCarcassEntity carcass, float partialTick) {
        return carcass.isVisuallyFlipped(partialTick) ^ (carcass.getFallSide() < 0);
    }

    public static Vec3 getPartLocalOffset(AbstractCarcassEntity carcass, PartSpec part, float partialTick) {
        Matrix4f m = buildCarcassToEntityMatrix(carcass, partialTick);
        if (!part.isBody && !part.isTorsoCut) {
            m.mul(buildBoneToCarcassMatrix(carcass, part.boneName, partialTick));
        }
        Vector3f p = new Vector3f(-part.geoAnchorX * PIXEL, part.geoAnchorY * PIXEL, part.geoAnchorZ * PIXEL);
        m.transformPosition(p);
        return new Vec3(p.x(), p.y(), p.z());
    }

    public static Vec3 getPartWorldBoxCenter(AbstractCarcassEntity carcass, PartSpec part, float partialTick) {
        Matrix4f m = buildCarcassToEntityMatrix(carcass, partialTick);
        if (!part.isBody && !part.isTorsoCut) {
            m.mul(buildBoneToCarcassMatrix(carcass, part.boneName, partialTick));
        }
        Vector3f p = new Vector3f(-part.geoBoxX * PIXEL, part.geoBoxY * PIXEL, part.geoBoxZ * PIXEL);
        m.transformPosition(p);
        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
        return new Vec3(cx + p.x(), cy + p.y(), cz + p.z());
    }

    public static Vec3 getPrepLocalOffset(AbstractCarcassEntity carcass, PrepZoneSpec zone, float partialTick) {
        Matrix4f m = buildCarcassToEntityMatrix(carcass, partialTick);
        boolean mirror = shouldMirrorPrepX(carcass, partialTick);
        float gx = (mirror && zone.mirrorXOnLeftFall) ? -zone.geoAnchorX : zone.geoAnchorX;
        Vector3f p = new Vector3f(-gx * PIXEL, zone.geoAnchorY * PIXEL, zone.geoAnchorZ * PIXEL);
        m.transformPosition(p);
        return new Vec3(p.x(), p.y(), p.z());
    }

    public static Vec3 getNeckLocalOffset(AbstractCarcassEntity carcass, float partialTick) {
        PartSpec headPart = carcass.getSpecies().getPart(0);
        return getPartLocalOffset(carcass, headPart, partialTick);
    }

    private static float smootherstep(float edge0, float edge1, float x) {
        if (edge1 <= edge0) {
            return x >= edge1 ? 1.0F : 0.0F;
        }
        float u = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return u * u * u * (u * (u * 6.0F - 15.0F) + 10.0F);
    }
}
