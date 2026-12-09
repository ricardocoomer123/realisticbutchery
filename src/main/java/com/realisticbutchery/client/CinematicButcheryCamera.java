package com.realisticbutchery.client;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.client.compat.sable.SableClientCompat;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Spring-damped cinematic workstation camera that frames the carcass smoothly
 * during cutting, skinning (closer macro angle), plucking, shearing, and directional turning.
 */
public final class CinematicButcheryCamera {
    public record CameraPose(Vec3 position, float yaw, float pitch, float roll) {
    }

    private static final AnimationSpring.SpringFloat BLEND_SPRING = new AnimationSpring.SpringFloat(0.0F);
    private static final AnimationSpring.SpringVec3 CAM_POS_SPRING = new AnimationSpring.SpringVec3(Vec3.ZERO);
    private static final AnimationSpring.SpringVec3 LOOK_TARGET_SPRING = new AnimationSpring.SpringVec3(Vec3.ZERO);
    private static final AnimationSpring.SpringFloat ROLL_SPRING = new AnimationSpring.SpringFloat(0.0F);
    private static Vec3 lastHorizontalDir = new Vec3(0.0D, 0.0D, 1.0D);
    private static boolean hasValidTarget;
    private static float breathPhase;

    private CinematicButcheryCamera() {
    }

    public static void tick(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) {
            reset();
            return;
        }

        breathPhase += 0.14F;
        boolean geckoActive = ClientButcheryGestureController.isCinematicActive(mc);
        AbstractCarcassEntity carcass = geckoActive ? ClientButcheryGestureController.getCinematicCarcass(mc) : null;
        boolean sableActive = !geckoActive && SableClientCompat.isCinematicActive(mc);

        CarcassSpecies species = null;
        float scale = 1.0F;
        Vec3 carcassCenter = null;
        Vec3 focusPos = null;
        boolean skinMode = false;
        float actionProgress = 0.0F;
        float rollSource = 0.0F;
        float side = (mc.player.getMainArm() == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        if (geckoActive && carcass != null && !carcass.isRemoved()) {
            species = carcass.getSpecies();
            scale = carcass.getVisualTotalScale();
            carcassCenter = carcass.position();
            focusPos = ClientButcheryGestureController.getCinematicFocusWorldPos(mc);
            skinMode = ClientButcheryGestureController.isCinematicSkinMode();
            actionProgress = ClientButcheryGestureController.getCinematicActionProgress(1.0F);
            rollSource = computeActionRoll(side, actionProgress);
        } else if (sableActive) {
            species = SableClientCompat.getCinematicSpecies();
            scale = SableClientCompat.getCinematicScale();
            carcassCenter = SableClientCompat.getCinematicCenterWorldPos(mc);
            focusPos = SableClientCompat.getCinematicFocusWorldPos(mc);
            skinMode = SableClientCompat.isCinematicSkinMode();
            actionProgress = SableClientCompat.getCinematicActionProgress(1.0F);
            rollSource = computeSableActionRoll(side, actionProgress);
        }

        if (species != null && carcassCenter != null) {
            BLEND_SPRING.step(1.0F, 135.0F, 21.0F, 0.05F);

            double carcassRadius = Mth.clamp(Math.max(species.entityWidth, species.topSurfaceHeight) * scale, 0.42D, 3.2D);

            Vec3 baseLookTarget = sableActive
                    ? carcassCenter
                    : carcassCenter.add(0.0D, species.topSurfaceHeight * 0.44D * scale, 0.0D);
            double focusWeight = sableActive
                    ? (skinMode ? 0.64D : 0.60D)
                    : (skinMode ? 0.34D : 0.24D);
            Vec3 targetLook = (focusPos != null) ? baseLookTarget.lerp(focusPos, focusWeight) : baseLookTarget;

            Vec3 playerEye = mc.player.getEyePosition(1.0F);
            Vec3 deltaXZ = new Vec3(playerEye.x - carcassCenter.x, 0.0D, playerEye.z - carcassCenter.z);
            double rawHorizDist = deltaXZ.length();
            if (rawHorizDist > 0.08D) {
                Vec3 rawDir = deltaXZ.scale(1.0D / rawHorizDist);
                lastHorizontalDir = hasValidTarget ? lastHorizontalDir.lerp(rawDir, 0.25D).normalize() : rawDir;
            } else if (!hasValidTarget) {
                float yawRad = mc.player.getYRot() * Mth.DEG_TO_RAD;
                lastHorizontalDir = new Vec3(Mth.sin(yawRad), 0.0D, -Mth.cos(yawRad)).normalize();
            }

            double macroScale = skinMode ? 0.84D : 1.0D;
            double desiredHorizDist;
            double desiredVertHeight;
            if (sableActive) {
                desiredHorizDist = Math.min(
                        rawHorizDist + 0.05D,
                        Mth.clamp((carcassRadius * 0.60D + 0.24D) * macroScale, 0.42D, 1.50D)
                );
                desiredVertHeight = Mth.clamp((carcassRadius * 0.56D + 0.26D) * macroScale, 0.40D, 1.32D);
            } else {
                desiredHorizDist = Math.min(
                        rawHorizDist + 0.22D,
                        Mth.clamp((carcassRadius * 1.02D + 0.52D) * macroScale, 0.72D, 3.45D)
                );
                desiredVertHeight = Mth.clamp((carcassRadius * 0.86D + 0.48D) * macroScale, 0.64D, 2.70D);
            }

            Vec3 rightDir = new Vec3(-lastHorizontalDir.z, 0.0D, lastHorizontalDir.x);

            Vec3 desiredCam = carcassCenter
                    .add(lastHorizontalDir.scale(desiredHorizDist))
                    .add(0.0D, desiredVertHeight, 0.0D)
                    .add(rightDir.scale(-side * 0.06D * Math.min(1.4D, carcassRadius)));

            Vec3 leanDir = targetLook.subtract(desiredCam);
            if (leanDir.lengthSqr() > 1.0E-5D && actionProgress > 0.005F) {
                double leanDist = sableActive ? (skinMode ? 0.14D : 0.15D) : (skinMode ? 0.08D : 0.06D);
                desiredCam = desiredCam.add(leanDir.normalize().scale(leanDist * actionProgress));
            }

            if (!hasValidTarget || BLEND_SPRING.current() <= 0.04F) {
                CAM_POS_SPRING.snap(desiredCam);
                LOOK_TARGET_SPRING.snap(targetLook);
                ROLL_SPRING.snap(rollSource);
                hasValidTarget = true;
            } else {
                CAM_POS_SPRING.step(desiredCam, 145.0F, 22.0F, 0.05F);
                LOOK_TARGET_SPRING.step(targetLook, 165.0F, 23.0F, 0.05F);
                ROLL_SPRING.step(rollSource, 160.0F, 22.0F, 0.05F);
            }
        } else {
            BLEND_SPRING.step(0.0F, 125.0F, 21.0F, 0.05F);
            ROLL_SPRING.step(0.0F, 150.0F, 22.0F, 0.05F);
            if (BLEND_SPRING.current() <= 0.004F) {
                BLEND_SPRING.snap(0.0F);
                hasValidTarget = false;
            }
        }
    }

    private static float computeSableActionRoll(float side, float actionProgress) {
        if (SableClientCompat.isCinematicKnifeMode()) {
            float sawNorm = Mth.clamp(SableClientCompat.getCinematicSawOffset() / 0.25F, -1.0F, 1.0F);
            return (sawNorm * 1.4F + side * 0.6F) * Mth.clamp(0.35F + actionProgress * 0.65F, 0.0F, 1.0F) * 1.2F;
        }
        if (SableClientCompat.isCinematicSkinMode()) {
            return 2.8F * side * actionProgress;
        }
        if (SableClientCompat.isCinematicTurnActive()) {
            return 3.8F * SableClientCompat.getCinematicTurnPushRight() * actionProgress;
        }
        return 0.0F;
    }

    private static float computeActionRoll(float side, float actionProgress) {
        if (ClientButcheryGestureController.isCinematicKnifeMode()) {
            float sawNorm = Mth.clamp(ClientButcheryGestureController.getCinematicSawOffset() / 0.048F, -1.0F, 1.0F);
            return (sawNorm * 1.4F + side * 0.6F) * Mth.clamp(0.35F + actionProgress * 0.65F, 0.0F, 1.0F) * 1.2F;
        }
        if (ClientButcheryGestureController.isCinematicSkinMode()) {
            return 2.8F * side * actionProgress;
        }
        if (ClientButcheryGestureController.isCinematicTurnActive()) {
            return 3.8F * ClientButcheryGestureController.getCinematicTurnPushRight()
                    * ClientButcheryGestureController.getCinematicTurnProgress(1.0F);
        }
        return 0.0F;
    }

    private static float smoothBlend(float partialTick) {
        float b = Mth.clamp(BLEND_SPRING.get(partialTick), 0.0F, 1.0F);
        return b * b * (3.0F - 2.0F * b);
    }

    public static CameraPose applyToCamera(
            BlockGetter level,
            Entity entity,
            Vec3 basePos,
            float baseYaw,
            float basePitch,
            float baseRoll,
            float partialTick
    ) {
        float s = smoothBlend(partialTick);
        if (s < 0.001F || !hasValidTarget || level == null || entity == null) {
            return null;
        }

        Vec3 interpCamPos = CAM_POS_SPRING.get(partialTick);
        Vec3 interpLookTarget = LOOK_TARGET_SPRING.get(partialTick);
        float interpRoll = ROLL_SPRING.get(partialTick);

        Vec3 desiredPos = basePos.lerp(interpCamPos, s);
        BlockHitResult hit = level.clip(new ClipContext(
                basePos,
                desiredPos,
                ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE,
                entity
        ));
        if (hit.getType() != HitResult.Type.MISS) {
            desiredPos = basePos.lerp(hit.getLocation(), 0.84D);
        }

        Vec3 dir = interpLookTarget.subtract(desiredPos);
        if (dir.lengthSqr() < 1.0E-6D) {
            return null;
        }
        dir = dir.normalize();

        float targetYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float targetPitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(dir.y, -0.999D, 0.999D)));

        float breath = breathPhase + partialTick * 0.14F;
        targetYaw += Mth.sin(breath * 0.7F) * 0.08F;
        targetPitch += Mth.cos(breath) * 0.07F;

        boolean useSable = !ClientButcheryGestureController.isCinematicActive(Minecraft.getInstance())
                && SableClientCompat.isCinematicActive(Minecraft.getInstance());
        float ndcX = useSable ? SableClientCompat.getHudCursorNdcX(partialTick) : ClientButcheryGestureController.getCursorNdcX(partialTick);
        float ndcY = useSable ? SableClientCompat.getHudCursorNdcY(partialTick) : ClientButcheryGestureController.getCursorNdcY(partialTick);
        targetYaw += ndcX * 4.2F;
        targetPitch += ndcY * 3.0F;
        if (!useSable && ClientButcheryGestureController.isCinematicTurnActive()) {
            targetPitch += -2.6F * ClientButcheryGestureController.getCinematicTurnPushFwd()
                    * ClientButcheryGestureController.getCinematicTurnProgress(partialTick);
        } else if (useSable && SableClientCompat.isCinematicTurnActive()) {
            targetPitch += -2.6F * SableClientCompat.getCinematicTurnPushFwd()
                    * SableClientCompat.getCinematicActionProgress(partialTick);
        }

        float finalYaw = Mth.rotLerp(s, baseYaw, targetYaw);
        float finalPitch = Mth.lerp(s, basePitch, targetPitch);
        float finalRoll = Mth.lerp(s, baseRoll, baseRoll + interpRoll);

        return new CameraPose(desiredPos, finalYaw, finalPitch, finalRoll);
    }

    public static double getFovDeltaDeg(float partialTick) {
        float s = smoothBlend(partialTick);
        if (s < 0.001F) {
            return 0.0D;
        }
        boolean useSable = !ClientButcheryGestureController.isCinematicActive(Minecraft.getInstance())
                && SableClientCompat.isCinematicActive(Minecraft.getInstance());
        float activeProgress = useSable
                ? SableClientCompat.getCinematicActionProgress(partialTick)
                : ClientButcheryGestureController.getCinematicActionProgress(partialTick);
        boolean skin = useSable ? SableClientCompat.isCinematicSkinMode() : ClientButcheryGestureController.isCinematicSkinMode();
        double baseZoom = useSable
                ? (skin ? -15.0D : -13.5D)
                : (skin ? -11.5D : -9.5D);
        return baseZoom * s - (useSable ? 3.2D : 2.5D) * s * activeProgress;
    }

    public static void reset() {
        BLEND_SPRING.snap(0.0F);
        CAM_POS_SPRING.snap(Vec3.ZERO);
        LOOK_TARGET_SPRING.snap(Vec3.ZERO);
        ROLL_SPRING.snap(0.0F);
        lastHorizontalDir = new Vec3(0.0D, 0.0D, 1.0D);
        hasValidTarget = false;
        breathPhase = 0.0F;
    }
}
