package com.realisticbutchery.client;

import com.realisticbutchery.butchery.CarcassDeathAnimation;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.DeathChoreography;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.HashMap;
import java.util.Map;

/**
 * Post-GeckoLib pass running after {@link software.bernie.geckolib.animation.AnimationProcessor#tickAnimation}.
 * Drives keyframed death choreographies, spine-axis rollover, cosmetic sawing jiggle springs,
 * decaying nerve twitches, and prep-zone mirroring cleanly.
 */
public final class ProceduralDeathAnimator {
    private static final String[] LIMB_BONES = {
            "head", "head_left", "head_right",
            "arm_left", "arm_right",
            "wing_left", "wing_right",
            "fin_left", "fin_right",
            "rods_left", "rods_right",
            "tentacles_left", "tentacles_right",
            "leg_left", "leg_right",
            "leg_front_left", "leg_front_right",
            "leg_back_left", "leg_back_right",
            "abdomen", "tail"
    };

    private static final class CarcassSpringState {
        int lastTickCount = -1;
        int lastNudgeSeq = -1;
        float joltX;
        float prevJoltX;
        float velX;
        float joltZ;
        float prevJoltZ;
        float velZ;
        final Vector3f tmpEuler = new Vector3f();
        final Quaternionf tmpRootQuat = new Quaternionf();
    }

    private static final Map<Integer, CarcassSpringState> SPRING_STATES = new HashMap<>();

    private ProceduralDeathAnimator() {
    }

    public static void reset() {
        SPRING_STATES.clear();
    }

    public static <T extends AbstractCarcassEntity> void apply(
            GeoModel<T> model,
            T carcass,
            float partialTick
    ) {
        CarcassSpecies species = carcass.getSpecies();
        if (SPRING_STATES.size() > 256 && carcass.level() != null) {
            SPRING_STATES.keySet().removeIf(id -> carcass.level().getEntity(id) == null);
        }

        CarcassSpringState spring = SPRING_STATES.computeIfAbsent(carcass.getId(), id -> new CarcassSpringState());
        if (spring.lastTickCount != carcass.tickCount) {
            spring.lastTickCount = carcass.tickCount;
            spring.prevJoltX = spring.joltX;
            spring.prevJoltZ = spring.joltZ;

            int seq = carcass.getNudgeSeq();
            if (seq != spring.lastNudgeSeq) {
                if (spring.lastNudgeSeq >= 0) {
                    float invMass = 1.0F / Math.max(0.55F, (float) Math.sqrt(carcass.getEffectiveMassScale()));
                    spring.velX += carcass.getNudgeImpulseZ() * 9.5F * invMass;
                    spring.velZ += -carcass.getNudgeImpulseX() * 11.0F * invMass;
                }
                spring.lastNudgeSeq = seq;
            }

            float dt = 0.05F;
            float stiffness = 140.0F;
            float damping = 12.5F;
            spring.velX += (-spring.joltX * stiffness - spring.velX * damping) * dt;
            spring.joltX += spring.velX * dt;
            spring.velZ += (-spring.joltZ * stiffness - spring.velZ * damping) * dt;
            spring.joltZ += spring.velZ * dt;
            if (Math.abs(spring.joltX) < 0.002F && Math.abs(spring.velX) < 0.002F) {
                spring.joltX = 0.0F;
                spring.velX = 0.0F;
            }
            if (Math.abs(spring.joltZ) < 0.002F && Math.abs(spring.velZ) < 0.002F) {
                spring.joltZ = 0.0F;
                spring.velZ = 0.0F;
            }
        }

        float interpJoltX = Mth.lerp(partialTick, spring.prevJoltX, spring.joltX);
        float interpJoltZ = Mth.lerp(partialTick, spring.prevJoltZ, spring.joltZ);

        float twitchDeg = 0.0F;
        if (carcass.isReadyForButchery() && !carcass.isTurningOver()) {
            int settleTick = DeathChoreography.byIndex(carcass.getDeathStyle()).settleTick;
            float postAge = (float) Math.max(0, carcass.getDeathTicks() - settleTick) + partialTick;
            if (postAge >= 1.0F && postAge < 52.0F) {
                float fade = 1.0F - (postAge / 52.0F);
                float env = fade * fade;
                int seed = carcass.getDeathSeed();
                float phase = postAge * 0.65F + (float) (seed & 31);
                float burst = Math.max(0.0F, Mth.sin(postAge * 0.22F));
                twitchDeg = Mth.sin(phase) * 3.8F * env * burst;
            }
        }

        GeoBone root = model.getBone("root").orElse(null);

        {
            float limbTurnTrailX = 0.0F;
            float limbTurnTrailZ = 0.0F;
            if (root != null) {
                float animRawY = root.getPosY();
                float posY;

                if (carcass.isReadyForButchery()) {
                    Quaternionf baseRootQuat = CarcassDeathAnimation.fromZYXEuler(
                            root.getRotX(), root.getRotY(), root.getRotZ());
                    Quaternionf turnQuat = carcass.getLiveTurnQuaternion(partialTick);
                    spring.tmpRootQuat.set(turnQuat).mul(baseRootQuat).normalize();
                    Vector3f euler = CarcassDeathAnimation.extractZYXEuler(spring.tmpRootQuat, spring.tmpEuler);
                    root.setRotX(euler.x());
                    root.setRotY(euler.y());
                    root.setRotZ(euler.z());

                    boolean lifting = carcass.isTurningOver() || carcass.getClientTurnDragProgress(partialTick) > 0.01F;
                    posY = CarcassDeathAnimation.computeGroundContactShiftY(species, spring.tmpRootQuat, lifting);

                    if (carcass.isTurningOver()) {
                        float liftSin = carcass.getLiveTurnSinLift(partialTick);
                        float clearancePx = Mth.clamp(
                                Math.max(species.torsoHalfWPx, Math.max(species.torsoHalfHPx, species.torsoHalfDPx * 0.55F)) * 0.22F,
                                0.6F,
                                2.4F
                        );
                        posY += liftSin * clearancePx;

                        float u = carcass.getTurnNormalizedProgress(partialTick);
                        float trailEnv = Mth.sin(Math.min(1.0F, u / 0.85F) * Mth.PI) * 20.0F;
                        float squash = 0.0F;
                        if (u >= 0.72F && u < 0.94F) {
                            float impactU = (u - 0.72F) / 0.22F;
                            squash = Mth.sin(impactU * Mth.PI);
                            root.setScaleY(root.getScaleY() * (1.0F - 0.075F * squash));
                            root.setScaleX(root.getScaleX() * (1.0F + 0.045F * squash));
                            root.setScaleZ(root.getScaleZ() * (1.0F + 0.045F * squash));
                        }
                        float trailMagDeg = -trailEnv + squash * 7.5F;
                        limbTurnTrailX = carcass.getTurnAxisX() * trailMagDeg;
                        limbTurnTrailZ = carcass.getTurnAxisZ() * trailMagDeg;
                    }
                } else {
                    spring.tmpRootQuat.set(CarcassDeathAnimation.fromZYXEuler(
                            root.getRotX(), root.getRotY(), root.getRotZ()));
                    float exactGroundY = CarcassDeathAnimation.computeGroundContactShiftY(species, spring.tmpRootQuat);
                    DeathChoreography choreo = DeathChoreography.byIndex(carcass.getDeathStyle());
                    float fallU = Mth.clamp(carcass.getDeathAge(partialTick) / Math.max(1.0F, (float) choreo.impactTick), 0.0F, 1.0F);
                    float easedFall = fallU * fallU * (3.0F - 2.0F * fallU);
                    float hopPx = 0.0F;
                    if (animRawY > 0.0F && carcass.getDeathTicks() < choreo.impactTick) {
                        float hopScale = species.legacyDedicated ? 1.0F : Mth.clamp(species.restPivotYPx / 14.0F, 0.45F, 2.2F);
                        hopPx = Math.min(animRawY * hopScale, 24.0F);
                    }
                    posY = Mth.lerp(easedFall, 0.0F, exactGroundY) + hopPx;
                }

                if (Math.abs(interpJoltX) > 0.002F || Math.abs(interpJoltZ) > 0.002F) {
                    root.setRotX(root.getRotX() + interpJoltX * 0.45F * Mth.DEG_TO_RAD);
                    root.setRotZ(root.getRotZ() + interpJoltZ * 0.55F * Mth.DEG_TO_RAD);
                }

                root.setPosX(0.0F);
                root.setPosY(posY);
                root.setPosZ(0.0F);
            }

            if (Math.abs(limbTurnTrailX) > 0.01F
                    || Math.abs(limbTurnTrailZ) > 0.01F
                    || Math.abs(interpJoltX) > 0.002F
                    || Math.abs(interpJoltZ) > 0.002F
                    || Math.abs(twitchDeg) > 0.005F) {
                for (int i = 0; i < LIMB_BONES.length; i++) {
                    final String bName = LIMB_BONES[i];
                    final int idx = i;
                    final float trailX = limbTurnTrailX;
                    final float trailZ = limbTurnTrailZ;
                    final float twitch = twitchDeg * ((idx % 3 == 0) ? 1.15F : ((idx % 2 == 0) ? -0.75F : 0.45F));
                    model.getBone(bName).ifPresent(bone -> {
                        float phaseBias = ((idx & 1) == 0 ? 1.0F : -1.0F);
                        if (Math.abs(interpJoltX) > 0.002F || Math.abs(interpJoltZ) > 0.002F) {
                            bone.setRotX(bone.getRotX() + (interpJoltX * 0.85F * phaseBias) * Mth.DEG_TO_RAD);
                            bone.setRotZ(bone.getRotZ() + (interpJoltZ * 0.90F * phaseBias) * Mth.DEG_TO_RAD);
                        }
                        if (Math.abs(trailX) > 0.01F || Math.abs(trailZ) > 0.01F) {
                            float mul = "head".equals(bName) ? 0.65F : 1.0F;
                            bone.setRotX(bone.getRotX() + trailX * mul * Mth.DEG_TO_RAD);
                            bone.setRotZ(bone.getRotZ() + trailZ * mul * Mth.DEG_TO_RAD);
                        }
                        if (Math.abs(twitch) > 0.005F && ("head".equals(bName) || bName.startsWith("leg_") || bName.startsWith("wing_") || "tail".equals(bName))) {
                            bone.setRotX(bone.getRotX() + twitch * Mth.DEG_TO_RAD);
                        }
                    });
                }
            }
        }

        float headScale = carcass.isBabyCarcass() ? 1.45F : 1.0F;
        model.getBone("head").ifPresent(head -> {
            head.setScaleX(headScale);
            head.setScaleY(headScale);
            head.setScaleZ(headScale);
        });

        if (species.hasPrepStage()) {
            boolean effectiveMirrorX = CarcassDeathAnimation.shouldMirrorPrepX(carcass, partialTick);
            for (PrepZoneSpec zone : species.prepZones()) {
                if (!zone.mirrorXOnLeftFall) {
                    continue;
                }
                model.getBone(zone.boneName).ifPresent(bone -> {
                    var init = bone.getInitialSnapshot();
                    bone.setPosY(0.0F);
                    bone.setPosZ(0.0F);
                    bone.setScaleX(1.0F);
                    bone.setScaleY(1.0F);
                    bone.setScaleZ(1.0F);
                    bone.setRotX(init.getRotX());
                    bone.setRotY(init.getRotY());
                    if (effectiveMirrorX) {
                        bone.setPosX(-2.0F * zone.geoAnchorX);
                        bone.setRotZ(-init.getRotZ());
                    } else {
                        bone.setPosX(0.0F);
                        bone.setRotZ(init.getRotZ());
                    }
                });
            }
        }
    }
}
