package com.realisticbutchery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassDeathAnimation;
import com.realisticbutchery.butchery.CarcassLocalRaycast;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.client.compat.sable.SableClientCompat;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.item.ButcherKnifeItem;
import com.realisticbutchery.network.CuttingBloodPayload;
import com.realisticbutchery.network.PluckTuftPayload;
import com.realisticbutchery.network.RequestTurnCarcassPayload;
import com.realisticbutchery.network.SeverLimbPayload;
import com.realisticbutchery.particle.BloodParticleOptions;
import com.realisticbutchery.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Manages deliberate, low-sensitivity virtual 3D hand movement, physical blade-to-bone and
 * fingertip/shears-to-prep-zone AABB collision, joint/zone lock-on, cumulative stroke progress,
 * explicit first-person arm & shears rendering, clinging feather specks, cartilage snap feedback,
 * bloody knife drips, and 1.5-tick hitstop + micro-camera shake on impact across all carcass species.
 */
public final class ClientButcheryGestureController {
    private static final double MAX_REACH = 3.5D;
    private static final double MAX_LOCK_REACH = MAX_REACH + 0.75D;
    private static final double MAX_LOCK_REACH_SQ = MAX_LOCK_REACH * MAX_LOCK_REACH;
    private static final float CURSOR_SENSITIVITY_NDC_PER_PX = 0.00145F;
    private static final float BLADE_SINK_DEPTH = 0.08F;
    private static final float PREP_LIFT_HEIGHT = 0.12F;
    private static final float HAND_LERP_ALPHA = 0.28F;
    private static final int REBOUND_DURATION_TICKS = 10;
    private static final Vec3 WORLD_UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final ResourceLocation TEX_FEATHER_SPECK =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/effect/feather_speck.png");

    private static final DustParticleOptions SCRAPE_DROPLET =
            new DustParticleOptions(new Vector3f(0.76F, 0.05F, 0.05F), 0.72F);
    private static final DustParticleOptions HIDE_DUST =
            new DustParticleOptions(new Vector3f(0.27F, 0.21F, 0.15F), 0.75F);
    private static final DustParticleOptions FAT_SHAVING_PARTICLE =
            new DustParticleOptions(new Vector3f(0.96F, 0.87F, 0.72F), 0.70F);

    public record SlashTrail(int carcassEntityId, PartSpec part, float swipeAngleRad, long startTick) {
    }

    public record LiveBonePose(Matrix4f localToEntity, Matrix4f entityToLocal, Vec3 pivotLocal) {
    }

    private static final List<SlashTrail> ACTIVE_TRAILS = new ArrayList<>();
    private static final Map<Integer, Map<String, Vec3>> LIVE_BONE_LOCAL_OFFSETS = new HashMap<>();
    private static final Map<Integer, Map<String, LiveBonePose>> LIVE_BONE_POSES = new HashMap<>();

    private static double lastWorldFovDeg = 70.0D;
    private static double lastHandFovDeg = 70.0D;

    private static boolean cameraLocked;
    private static boolean knifeMode;
    private static boolean shearsMode;
    private static boolean knifeSkinMode;
    private static boolean turnMode;
    private static boolean lastModeWasKnife;
    private static boolean lastModeWasShears;
    private static boolean lastModeWasKnifeSkin;
    private static boolean lastModeWasTurn;
    private static int lockedCarcassId = -1;
    private static int lastLockedCarcassId = -1;
    private static int actionCooldownTicks;
    private static boolean wasUseDown;
    private static boolean requireUseKeyRelease;
    private static int emptyTapTicks;
    private static boolean hadLockedDuringHold;
    private static float lockedMinNdcX = -0.20F;
    private static float lockedMaxNdcX = 0.20F;
    private static float lockedMinNdcY = -0.18F;
    private static float lockedMaxNdcY = 0.18F;

    private static float turnDragProgress;
    private static float prevTurnDragProgress;
    private static float turnDragSignedX;
    private static float turnDragSignedY;
    private static float turnPushRightSign = 1.0F;
    private static float turnPushFwdSign = 0.0F;
    private static float turnDragAxisLocalX = 0.0F;
    private static float turnDragAxisLocalZ = 1.0F;
    private static int lastTurnMilestone;

    private static float skinPrecision = 1.0F;
    private static int lastFasciaSnapIndex = -1;
    private static double lastSkinDx;
    private static double lastSkinDy;

    private static final int BLADE_WIPE_DURATION_TICKS = 14;
    private static int bladeWipeTicks;
    private static int prevBladeWipeTicks;
    private static float prevTrackedKnifeBloodiness;

    // Second-order kinematic springs for buttery weapon & hand motion
    private static final AnimationSpring.SpringFloat REACH_SPRING = new AnimationSpring.SpringFloat(0.0F);
    private static final AnimationSpring.SpringFloat KNIFE_SAW_SPRING = new AnimationSpring.SpringFloat(0.0F);
    private static final AnimationSpring.SpringFloat SKIN_SWEEP_SPRING = new AnimationSpring.SpringFloat(0.0F);
    private static final AnimationSpring.SpringFloat SKIN_LIFT_SPRING = new AnimationSpring.SpringFloat(0.0F);

    private static int hoveredCarcassId = -1;
    private static PartSpec hoveredPart;
    private static PrepZoneSpec hoveredPrepZone;

    // Virtual WYSIWYG screen-space cursor + 3D surface contact state
    private static float targetCursorNdcX;
    private static float targetCursorNdcY;
    private static float cursorNdcX;
    private static float cursorNdcY;
    private static float prevCursorNdcX;
    private static float prevCursorNdcY;
    private static Vec3 cursorWorldHit = Vec3.ZERO;

    private static float reachBlend;
    private static float prevReachBlend;

    // Joint & prep zone lock-on + cumulative sawing stroke state
    private static PartSpec lockedJoint;
    private static PrepZoneSpec lockedPrepZone;
    private static float strokePixels;
    private static float cutProgress;
    private static float prevCutProgress;
    private static float prepProgress;
    private static float prevPrepProgress;
    private static int lastMilestone;
    private static int lastSprayPixelMilestone;
    private static float liveSawOffset;
    private static float prevLiveSawOffset;
    private static float liveSkinSweep;
    private static float prevLiveSkinSweep;
    private static float liveSkinLift;
    private static float prevLiveSkinLift;
    private static int prepSnapTick;
    private static int prevPrepSnapTick;
    private static int lastSkinSprayMilestone;
    private static final int PREP_SNAP_DURATION_TICKS = 8;
    private static float upwardEscapePx;
    private static int clientWeaponBloodTicks;
    private static int cuttingTickBloodCooldown;
    private static int cuttingServerSyncCooldown;
    private static int lastCutAudioStep;
    private static int cutAudioCooldownTicks;
    private static int squirtAudioCooldownTicks;

    // Elastic mid-pull prep snap-back rebound (easeOutBounce)
    private static int reboundCarcassId = -1;
    private static PrepZoneSpec reboundPrepZone;
    private static float reboundStartStretch;
    private static int reboundTick;
    private static int prevReboundTick;

    // Smoothed first-person wrist/joint alignment (ticked at 20Hz, interpolated by partialTick)
    private static float smoothedRoll;
    private static float prevSmoothedRoll;
    private static float smoothedYaw;
    private static float prevSmoothedYaw;
    private static float smoothedPitch;
    private static float prevSmoothedPitch;
    private static float smoothedBlend;
    private static float prevSmoothedBlend;

    // Clinging feather specks on hand after plucking
    private static int handFeatherSpecks;

    // Hitstop (1.5 ticks) & micro-camera shake + spring kick recoil
    private static float hitstopTicks;
    private static float shakeIntensity;
    private static float prevShakeIntensity;
    private static float shakePhase;
    private static float recoilPitch;
    private static float prevRecoilPitch;
    private static float recoilPitchVel;
    private static float recoilRoll;
    private static float prevRecoilRoll;
    private static float recoilRollVel;

    // Synchronized first-person hand animation when turning a carcass over
    private static final int TURN_HAND_DURATION_TICKS = AbstractCarcassEntity.TURN_DURATION_TICKS;
    private static int turnCarcassId = -1;
    private static int turnTick;
    private static int prevTurnTick;
    private static float turnAnimPushRight = 1.0F;
    private static float turnAnimPushFwd = 0.0F;

    private ClientButcheryGestureController() {
    }

    public static void tick(Minecraft mc) {
        prevCursorNdcX = cursorNdcX;
        prevCursorNdcY = cursorNdcY;
        prevLiveSawOffset = liveSawOffset;
        prevLiveSkinSweep = liveSkinSweep;
        prevLiveSkinLift = liveSkinLift;
        prevPrepSnapTick = prepSnapTick;
        prevReachBlend = reachBlend;
        prevCutProgress = cutProgress;
        prevPrepProgress = prepProgress;
        prevTurnDragProgress = turnDragProgress;
        prevRecoilPitch = recoilPitch;
        prevRecoilRoll = recoilRoll;
        prevShakeIntensity = shakeIntensity;
        prevReboundTick = reboundTick;
        prevTurnTick = turnTick;
        prevBladeWipeTicks = bladeWipeTicks;
        prevSmoothedRoll = smoothedRoll;
        prevSmoothedYaw = smoothedYaw;
        prevSmoothedPitch = smoothedPitch;
        prevSmoothedBlend = smoothedBlend;

        liveSawOffset *= 0.72F;
        if (Math.abs(liveSawOffset) < 0.0005F) {
            liveSawOffset = 0.0F;
        }
        liveSkinSweep *= 0.78F;
        if (Math.abs(liveSkinSweep) < 0.0005F) {
            liveSkinSweep = 0.0F;
        }
        if (cameraLocked && lockedPrepZone != null) {
            liveSkinLift = Mth.lerp(0.32F, liveSkinLift, prepProgress);
        } else {
            liveSkinLift = Mth.lerp(0.26F, liveSkinLift, 0.0F);
        }
        REACH_SPRING.step(cameraLocked ? 1.0F : 0.0F, 210.0F, 24.0F, 0.05F);
        KNIFE_SAW_SPRING.step(liveSawOffset, 260.0F, 22.0F, 0.05F);
        SKIN_SWEEP_SPRING.step(liveSkinSweep, 220.0F, 21.0F, 0.05F);
        SKIN_LIFT_SPRING.step(liveSkinLift, 195.0F, 20.0F, 0.05F);

        if (bladeWipeTicks > 0) {
            bladeWipeTicks--;
            if (mc.level != null && mc.player != null && bladeWipeTicks >= 4 && bladeWipeTicks <= 10 && (bladeWipeTicks & 1) == 0) {
                Basis b = computePlayerHorizontalBasis(mc.player);
                Vec3 flick = mc.player.getEyePosition(1.0F)
                        .add(mc.player.getLookAngle().scale(0.45D))
                        .add(b.right().scale(mc.player.getMainArm() == HumanoidArm.RIGHT ? 0.12D : -0.12D))
                        .add(0.0D, -0.22D, 0.0D);
                mc.level.addParticle(SCRAPE_DROPLET, flick.x, flick.y, flick.z,
                        b.right().x * 0.04D, 0.02D, b.right().z * 0.04D);
            }
        }
        if (prepSnapTick > 0) {
            prepSnapTick--;
        }
        if (clientWeaponBloodTicks > 0) {
            clientWeaponBloodTicks--;
        }

        if (hitstopTicks > 0.0F) {
            hitstopTicks = Math.max(0.0F, hitstopTicks - 1.0F);
        }

        if (shakeIntensity > 0.002F) {
            shakeIntensity *= 0.56F;
            shakePhase += 2.35F;
        } else {
            shakeIntensity = 0.0F;
        }

        if (reboundPrepZone != null) {
            if (reboundTick < REBOUND_DURATION_TICKS) {
                reboundTick++;
            } else {
                reboundPrepZone = null;
                reboundCarcassId = -1;
                reboundStartStretch = 0.0F;
            }
        }

        if (turnCarcassId >= 0) {
            if (turnTick < TURN_HAND_DURATION_TICKS) {
                turnTick++;
            } else {
                turnCarcassId = -1;
                turnTick = 0;
                prevTurnTick = 0;
            }
        }

        recoilPitchVel += (-recoilPitch * 0.42F - recoilPitchVel * 0.52F);
        recoilPitch += recoilPitchVel;
        recoilRollVel += (-recoilRoll * 0.45F - recoilRollVel * 0.55F);
        recoilRoll += recoilRollVel;
        if (Math.abs(recoilPitch) < 0.005F && Math.abs(recoilPitchVel) < 0.005F) {
            recoilPitch = 0.0F;
            recoilPitchVel = 0.0F;
        }
        if (Math.abs(recoilRoll) < 0.005F && Math.abs(recoilRollVel) < 0.005F) {
            recoilRoll = 0.0F;
            recoilRollVel = 0.0F;
        }

        if (actionCooldownTicks > 0) {
            actionCooldownTicks--;
        }
        if (cutAudioCooldownTicks > 0) {
            cutAudioCooldownTicks--;
        }
        if (squirtAudioCooldownTicks > 0) {
            squirtAudioCooldownTicks--;
        }

        if (mc.player == null || mc.level == null) {
            reset();
            return;
        }

        long gameTime = mc.level.getGameTime();
        pruneTrails(gameTime);
        if ((gameTime & 31L) == 0L) {
            if (!LIVE_BONE_LOCAL_OFFSETS.isEmpty()) {
                LIVE_BONE_LOCAL_OFFSETS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
            }
            if (!LIVE_BONE_POSES.isEmpty()) {
                LIVE_BONE_POSES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
            }
        }

        if (mc.player.isInWaterOrRain()) {
            clientWeaponBloodTicks = 0;
        }

        // Wash feather specks off in water or shake them off when swinging empty hand
        if (handFeatherSpecks > 0 && (mc.player.isInWaterOrRain() || (mc.player.swinging && mc.player.getMainHandItem().isEmpty()))) {
            Vec3 handWorld = mc.player.getEyePosition(1.0F).add(mc.player.getLookAngle().scale(0.45D)).add(0.0D, -0.20D, 0.0D);
            for (int i = 0; i < Math.min(3, handFeatherSpecks); i++) {
                mc.level.addParticle(
                        ModParticles.FLOATING_FEATHER.get(),
                        handWorld.x + (mc.level.random.nextDouble() - 0.5D) * 0.14D,
                        handWorld.y,
                        handWorld.z + (mc.level.random.nextDouble() - 0.5D) * 0.14D,
                        (mc.level.random.nextDouble() - 0.5D) * 0.05D,
                        0.04D,
                        (mc.level.random.nextDouble() - 0.5D) * 0.05D
                );
            }
            handFeatherSpecks = 0;
        }

        ItemStack mainStack = mc.player.getMainHandItem();
        boolean holdingSharpWeapon = ButcheryWeapons.isSharpWeapon(mainStack);
        boolean holdingButcherKnife = mainStack.getItem() instanceof ButcherKnifeItem;
        boolean holdingShears = mainStack.getItem() instanceof ShearsItem;
        boolean emptyMainHand = mainStack.isEmpty();

        if (holdingButcherKnife) {
            float curBlood = ButcherKnifeItem.getBloodiness(mainStack);
            if (prevTrackedKnifeBloodiness > 0.04F && curBlood <= 0.001F && mc.player.isShiftKeyDown()) {
                bladeWipeTicks = BLADE_WIPE_DURATION_TICKS;
                prevBladeWipeTicks = BLADE_WIPE_DURATION_TICKS;
                clientWeaponBloodTicks = 0;
            }
            prevTrackedKnifeBloodiness = curBlood;
        } else {
            prevTrackedKnifeBloodiness = 0.0F;
        }

        // Ambient blood drip particles from any bloodied sharp weapon
        boolean weaponBloody = holdingSharpWeapon && (clientWeaponBloodTicks > 0
                || (holdingButcherKnife && ButcherKnifeItem.getBloodiness(mainStack) > 0.65F));
        if (weaponBloody && !cameraLocked && mc.level.random.nextInt(14) == 0) {
            Basis basis = computePlayerHorizontalBasis(mc.player);
            Vec3 dripOrigin = mc.player.getEyePosition(1.0F)
                    .add(mc.player.getLookAngle().scale(0.55D))
                    .add(basis.right().scale(mc.player.getMainArm() == HumanoidArm.RIGHT ? 0.22D : -0.22D))
                    .add(0.0D, -0.24D, 0.0D);
            mc.level.addParticle(BloodParticleOptions.forTissue(TissueType.RED_MEAT, 0.90F, false),
                    dripOrigin.x, dripOrigin.y, dripOrigin.z, 0.0D, -0.02D, 0.0D);
        }

        if (mc.screen != null || !mc.mouseHandler.isMouseGrabbed()) {
            unlockCamera(mc);
            hoveredCarcassId = -1;
            hoveredPart = null;
            hoveredPrepZone = null;
            reachBlend = Mth.lerp(HAND_LERP_ALPHA, reachBlend, 0.0F);
            wasUseDown = false;
            requireUseKeyRelease = false;
            return;
        }

        boolean useDown = mc.options.keyUse.isDown();
        if (!useDown) {
            requireUseKeyRelease = false;
        }
        boolean justPressed = useDown && !wasUseDown;
        boolean justReleased = !useDown && wasUseDown;
        if (justPressed) {
            emptyTapTicks = 0;
            hadLockedDuringHold = false;
        }

        if (cameraLocked) {
            hadLockedDuringHold = true;
            AbstractCarcassEntity locked = getLockedCarcass(mc);
            boolean modeValid = isLockedModeValid(locked, holdingSharpWeapon, holdingShears, emptyMainHand);
            if (!useDown || locked == null || locked.isTurningOver() || !modeValid || !isWithinLockReach(mc.player, locked)) {
                unlockCamera(mc);
            } else {
                reachBlend = Mth.lerp(HAND_LERP_ALPHA, reachBlend, 1.0F);
                cursorNdcX = Mth.lerp(HAND_LERP_ALPHA, cursorNdcX, targetCursorNdcX);
                cursorNdcY = Mth.lerp(HAND_LERP_ALPHA, cursorNdcY, targetCursorNdcY);
                locked.setClientSlicingPressure(knifeMode && lockedJoint != null && cutProgress > 0.01F);
                locked.setClientPrepTugActive(!knifeMode && !turnMode && lockedPrepZone != null && prepProgress > 0.05F);
                locked.setClientTurnDrag(turnMode ? turnDragProgress : 0.0F, turnDragAxisLocalX, turnDragAxisLocalZ);
                if (knifeMode && lockedJoint != null && cutProgress > 0.01F) {
                    if (--cuttingTickBloodCooldown <= 0) {
                        cuttingTickBloodCooldown = 4;
                        emitActiveCuttingBloodSplurge(mc, locked, lockedJoint, cutProgress, 0.0D, 0.0D, false);
                    }
                    if (locked.getSpecies().tissueType.hasBloodPool && cutProgress >= 0.25F && squirtAudioCooldownTicks <= 0) {
                        playActiveBloodSquirtSound(mc, locked, lockedJoint, cutProgress);
                        squirtAudioCooldownTicks = 7;
                    }
                    if (--cuttingServerSyncCooldown <= 0) {
                        cuttingServerSyncCooldown = 4;
                        PacketDistributor.sendToServer(new CuttingBloodPayload(locked.getId(), lockedJoint.index, cutProgress));
                    }
                }
                updateLockedCollision(mc, locked);
            }
        } else {
            reachBlend = Mth.lerp(HAND_LERP_ALPHA, reachBlend, 0.0F);
            if (reachBlend < 0.005F) {
                reachBlend = 0.0F;
                lastLockedCarcassId = -1;
                lastModeWasKnife = false;
                lastModeWasShears = false;
                lastModeWasKnifeSkin = false;
                lastModeWasTurn = false;
                cursorNdcX = Mth.lerp(HAND_LERP_ALPHA, cursorNdcX, 0.0F);
                cursorNdcY = Mth.lerp(HAND_LERP_ALPHA, cursorNdcY, 0.0F);
            }

            CarcassRayResult hit = raycastCarcass(mc);
            if (hit != null && hit.carcass().isReadyForButchery() && !hit.carcass().isTurningOver()) {
                AbstractCarcassEntity carcass = hit.carcass();
                CarcassSpecies species = carcass.getSpecies();
                hoveredCarcassId = carcass.getId();
                CursorRay hoverRay = computeViewRay(mc, 0.0F, 0.0F, MAX_REACH);
                Vec3 eye = hoverRay.start();
                Vec3 end = hoverRay.end();

                CarcassSpecies.PrepType pt = species.prepType;
                boolean canKnifeSkin = holdingSharpWeapon && !carcass.isPrepared()
                        && (pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL);
                boolean canShear = holdingShears && !carcass.isPrepared()
                        && (pt == CarcassSpecies.PrepType.WOOL || pt == CarcassSpecies.PrepType.MUSHROOMS || pt == CarcassSpecies.PrepType.PUMPKIN);
                boolean canBarePrep = emptyMainHand && species.hasPrepStage() && !carcass.isPrepared() && !mc.player.isShiftKeyDown();
                boolean canDragTurn = emptyMainHand && (carcass.isPrepared() || mc.player.isShiftKeyDown());

                if (holdingSharpWeapon && carcass.isPrepared()) {
                    PartSpec.RayHit partHit = raycastLivePartOBB(carcass, eye, end, 1.0F);
                    hoveredPart = partHit != null ? partHit.part() : null;
                    hoveredPrepZone = null;
                } else if (canKnifeSkin || canShear || canBarePrep) {
                    PrepZoneSpec.RayHit zoneHit = raycastLivePrepOBB(carcass, eye, end, 1.0F);
                    hoveredPrepZone = zoneHit != null ? zoneHit.zone() : null;
                    hoveredPart = null;
                } else {
                    hoveredPart = null;
                    hoveredPrepZone = null;
                }

                boolean canEngage = useDown && !requireUseKeyRelease && (justPressed || actionCooldownTicks == 0);
                if (canEngage) {
                    if (holdingSharpWeapon && carcass.isPrepared()) {
                        if (hoveredPart != null && carcass.isPartUnlocked(hoveredPart)) {
                            enterCameraLock(mc, carcass, hit.hitPos(), true, false, false, false, hoveredPart, null);
                            hadLockedDuringHold = true;
                        }
                    } else if (canKnifeSkin) {
                        if (hoveredPrepZone != null) {
                            enterCameraLock(mc, carcass, hit.hitPos(), false, false, true, false, null, hoveredPrepZone);
                            hadLockedDuringHold = true;
                        }
                    } else if (canShear) {
                        if (hoveredPrepZone != null) {
                            enterCameraLock(mc, carcass, hit.hitPos(), false, true, false, false, null, hoveredPrepZone);
                            hadLockedDuringHold = true;
                        }
                    } else if (canDragTurn) {
                        enterCameraLock(mc, carcass, hit.hitPos(), false, false, false, true, null, null);
                        hadLockedDuringHold = true;
                    } else if (canBarePrep) {
                        if (hoveredPrepZone != null) {
                            enterCameraLock(mc, carcass, hit.hitPos(), false, false, false, false, null, hoveredPrepZone);
                            hadLockedDuringHold = true;
                        }
                    } else if (justPressed && holdingSharpWeapon && !carcass.isPrepared()) {
                        mc.player.displayClientMessage(Component.translatable(species.getPrepRequiredLangKey()), true);
                    }
                }
            } else {
                hoveredCarcassId = -1;
                hoveredPart = null;
                hoveredPrepZone = null;
            }
        }

        if (justReleased) {
            emptyTapTicks = 0;
            hadLockedDuringHold = false;
        }

        updateSmoothedAlignmentTick(mc);
        wasUseDown = useDown;
    }

    private static boolean isLockedModeValid(
            AbstractCarcassEntity locked,
            boolean holdingKnife,
            boolean holdingShears,
            boolean emptyMainHand
    ) {
        if (locked == null) {
            return false;
        }
        CarcassSpecies.PrepType pt = locked.getSpecies().prepType;
        if (knifeMode) {
            return holdingKnife && locked.isPrepared();
        }
        if (knifeSkinMode) {
            return holdingKnife && !locked.isPrepared()
                    && (pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL);
        }
        if (shearsMode) {
            return holdingShears && !locked.isPrepared()
                    && (pt == CarcassSpecies.PrepType.WOOL || pt == CarcassSpecies.PrepType.MUSHROOMS || pt == CarcassSpecies.PrepType.PUMPKIN);
        }
        if (turnMode) {
            return emptyMainHand;
        }
        return emptyMainHand && locked.getSpecies().hasPrepStage() && !locked.isPrepared();
    }

    private static void enterCameraLock(
            Minecraft mc,
            AbstractCarcassEntity carcass,
            Vec3 hitPos,
            boolean isKnife,
            boolean isShears,
            boolean isKnifeSkin,
            boolean isTurn,
            PartSpec initialJoint,
            PrepZoneSpec initialPrepZone
    ) {
        cameraLocked = true;
        knifeMode = isKnife;
        shearsMode = isShears;
        knifeSkinMode = isKnifeSkin;
        turnMode = isTurn;
        lastModeWasKnife = isKnife;
        lastModeWasShears = isShears;
        lastModeWasKnifeSkin = isKnifeSkin;
        lastModeWasTurn = isTurn;
        lockedCarcassId = carcass.getId();
        lastLockedCarcassId = carcass.getId();
        lockedJoint = isKnife ? initialJoint : null;
        lockedPrepZone = (!isKnife && !isTurn) ? initialPrepZone : null;
        hoveredPart = lockedJoint;
        hoveredPrepZone = lockedPrepZone;
        skinPrecision = 1.0F;
        lastFasciaSnapIndex = -1;
        lastSkinDx = 0.0D;
        lastSkinDy = 0.0D;
        strokePixels = 0.0F;
        cutProgress = 0.0F;
        prevCutProgress = 0.0F;
        prepProgress = 0.0F;
        prevPrepProgress = 0.0F;
        turnDragProgress = 0.0F;
        prevTurnDragProgress = 0.0F;
        turnDragSignedX = 0.0F;
        turnDragSignedY = 0.0F;
        lastTurnMilestone = 0;
        if (isTurn && mc.player != null) {
            turnPushRightSign = 1.0F;
            turnPushFwdSign = 0.0F;
            computeTurnAxisLocal(mc.player, carcass, 1.0F, 0.0F);
            carcass.setClientTurnDrag(0.0F, turnDragAxisLocalX, turnDragAxisLocalZ);
        }
        lastMilestone = 0;
        lastSprayPixelMilestone = 0;
        lastSkinSprayMilestone = 0;
        lastCutAudioStep = 0;
        liveSawOffset = 0.0F;
        prevLiveSawOffset = 0.0F;
        liveSkinSweep = 0.0F;
        prevLiveSkinSweep = 0.0F;
        liveSkinLift = 0.0F;
        prevLiveSkinLift = 0.0F;
        upwardEscapePx = 0.0F;

        updateLockedSpatialBounds(mc, carcass);
        float initX = (lockedMinNdcX + lockedMaxNdcX) * 0.5F;
        float initY = (lockedMinNdcY + lockedMaxNdcY) * 0.5F;
        targetCursorNdcX = initX;
        targetCursorNdcY = initY;
        cursorNdcX = initX;
        cursorNdcY = initY;
        prevCursorNdcX = initX;
        prevCursorNdcY = initY;
        cursorWorldHit = hitPos;

        updateLockedCollision(mc, carcass);
    }

    /**
     * Validates live every frame in {@code MouseHandlerMixin} so releasing Right-Click,
     * opening a screen, moving out of range, or switching items restores camera look immediately.
     */
    public static boolean isCameraLocked(Minecraft mc) {
        if (!cameraLocked) {
            return false;
        }
        if (mc == null || mc.player == null || mc.level == null
                || mc.screen != null || !mc.mouseHandler.isMouseGrabbed() || !mc.options.keyUse.isDown()) {
            unlockCamera(mc);
            return false;
        }
        AbstractCarcassEntity locked = getLockedCarcass(mc);
        ItemStack stack = mc.player.getMainHandItem();
        boolean valid = isLockedModeValid(
                locked,
                ButcheryWeapons.isSharpWeapon(stack),
                stack.getItem() instanceof ShearsItem,
                stack.isEmpty()
        );
        if (locked == null || !valid || !isWithinLockReach(mc.player, locked)) {
            unlockCamera(mc);
            return false;
        }
        return true;
    }

    private static boolean isWithinLockReach(LocalPlayer player, AbstractCarcassEntity carcass) {
        if (player == null || carcass == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition(1.0F);
        CarcassSpecies species = carcass.getSpecies();
        float scale = carcass.getVisualTotalScale();
        double halfXZ = Math.max(0.45D, species.entityWidth * 0.85D * scale);
        double cx = carcass.getX();
        double cy = carcass.getY();
        double cz = carcass.getZ();
        double nx = Mth.clamp(eye.x, cx - halfXZ, cx + halfXZ);
        double ny = Mth.clamp(eye.y, cy, cy + species.topSurfaceHeight * scale);
        double nz = Mth.clamp(eye.z, cz - halfXZ, cz + halfXZ);
        double extraReach = Math.max(0.0D, (scale - 1.0F) * 0.9D);
        double maxSq = (MAX_LOCK_REACH + extraReach) * (MAX_LOCK_REACH + extraReach);
        return eye.distanceToSqr(nx, ny, nz) <= maxSq;
    }

    /**
     * Prevents vanilla block/offhand/entity right-click actions from firing while locked onto or
     * initiating a butchery/prep/turn interaction on a carcass (without blocking Lead attachment/detachment).
     */
    public static boolean shouldInterceptUseClick(Minecraft mc) {
        if (isCameraLocked(mc)) {
            return true;
        }
        if (mc == null || mc.player == null || mc.level == null || mc.screen != null) {
            return false;
        }
        ItemStack mainStack = mc.player.getMainHandItem();
        ItemStack offStack = mc.player.getOffhandItem();
        if (mainStack.is(Items.LEAD) || offStack.is(Items.LEAD)) {
            return false;
        }
        if (hoveredCarcassId < 0
                || !(mc.level.getEntity(hoveredCarcassId) instanceof AbstractCarcassEntity carcass)
                || carcass.isRemoved()
                || !carcass.isReadyForButchery()) {
            return false;
        }
        if (carcass.isTurningOver()) {
            return true;
        }
        if (carcass.getLeashHolderId() == mc.player.getId()
                && (mc.player.isShiftKeyDown() || mainStack.isEmpty())) {
            return false;
        }
        CarcassSpecies species = carcass.getSpecies();
        CarcassSpecies.PrepType pt = species.prepType;
        boolean sharp = ButcheryWeapons.isSharpWeapon(mainStack);
        boolean shears = mainStack.getItem() instanceof ShearsItem;
        if (sharp && (carcass.isPrepared() || pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL)) {
            return true;
        }
        if (shears && !carcass.isPrepared()
                && (pt == CarcassSpecies.PrepType.WOOL || pt == CarcassSpecies.PrepType.MUSHROOMS || pt == CarcassSpecies.PrepType.PUMPKIN)) {
            return true;
        }
        return mainStack.isEmpty() && (carcass.isPrepared() || mc.player.isShiftKeyDown() || species.hasPrepStage());
    }

    public static void consumeMouseDelta(Minecraft mc, double dx, double dy) {
        if (!isCameraLocked(mc)) {
            return;
        }
        AbstractCarcassEntity locked = getLockedCarcass(mc);
        if (locked == null) {
            unlockCamera(mc);
            return;
        }

        if (actionCooldownTicks > 0) {
            targetCursorNdcX = Mth.clamp(targetCursorNdcX + (float) (dx * CURSOR_SENSITIVITY_NDC_PER_PX * 0.55F), lockedMinNdcX, lockedMaxNdcX);
            targetCursorNdcY = Mth.clamp(targetCursorNdcY + (float) (dy * CURSOR_SENSITIVITY_NDC_PER_PX * 0.55F), lockedMinNdcY, lockedMaxNdcY);
            updateLockedCollision(mc, locked);
            return;
        }

        if (knifeMode) {
            handleKnifeMouseDelta(mc, locked, dx, dy);
        } else if (turnMode) {
            handleTurnMouseDelta(mc, locked, dx, dy);
        } else {
            handlePrepMouseDelta(mc, locked, dx, dy);
        }
    }

    /**
     * Converts a desired world push direction {@code (pushRight, pushFwd)} relative to the player camera
     * into the unit entity-local horizontal rotation axis {@code (axisLocalX, axisLocalZ)} whose right-hand
     * positive rotation tilts the top of the carcass along that push vector.
     */
    private static void computeTurnAxisLocal(LocalPlayer player, AbstractCarcassEntity carcass, float pushRight, float pushFwd) {
        Basis basis = computePlayerHorizontalBasis(player);
        // axisWorld x +Y = pushDirWorld  =>  Right(+1) -> +forward, Left(-1) -> -forward, Fwd(+1) -> -right, Back(-1) -> +right
        Vec3 axisWorld = basis.forward().scale(pushRight).add(basis.right().scale(-pushFwd));
        if (axisWorld.lengthSqr() < 1.0E-6D) {
            axisWorld = basis.forward();
        } else {
            axisWorld = axisWorld.normalize();
        }
        Vector3f axisEntity = new Vector3f((float) axisWorld.x, 0.0F, (float) axisWorld.z)
                .rotateY(-(180.0F - carcass.getYRot()) * Mth.DEG_TO_RAD);
        if (axisEntity.lengthSquared() < 1.0E-6F) {
            turnDragAxisLocalX = 0.0F;
            turnDragAxisLocalZ = 1.0F;
        } else {
            axisEntity.normalize();
            turnDragAxisLocalX = axisEntity.x();
            turnDragAxisLocalZ = axisEntity.z();
        }
    }

    private static void handleTurnMouseDelta(Minecraft mc, AbstractCarcassEntity carcass, double dx, double dy) {
        if (mc.player == null) {
            return;
        }
        float requiredPx = Mth.clamp(115.0F * carcass.getEffectiveMassScale(), 68.0F, 210.0F);
        turnDragSignedX = Mth.clamp(turnDragSignedX + (float) (dx * 1.15D), -requiredPx, requiredPx);
        turnDragSignedY = Mth.clamp(turnDragSignedY + (float) (dy * 1.15D), -requiredPx, requiredPx);

        float mag = (float) Math.hypot(turnDragSignedX, turnDragSignedY);
        turnDragProgress = Mth.clamp(mag / requiredPx, 0.0F, 1.0F);

        if (mag > 4.0F) {
            if (Math.abs(turnDragSignedX) >= Math.abs(turnDragSignedY)) {
                turnPushRightSign = turnDragSignedX >= 0.0F ? 1.0F : -1.0F;
                turnPushFwdSign = 0.0F;
            } else {
                // Screen dy < 0 = mouse UP -> turn forward; dy > 0 = mouse DOWN -> turn backward
                turnPushRightSign = 0.0F;
                turnPushFwdSign = turnDragSignedY < 0.0F ? 1.0F : -1.0F;
            }
        }
        computeTurnAxisLocal(mc.player, carcass, turnPushRightSign, turnPushFwdSign);
        carcass.setClientTurnDrag(turnDragProgress, turnDragAxisLocalX, turnDragAxisLocalZ);

        targetCursorNdcX = Mth.clamp((turnDragSignedX / requiredPx) * 0.42F, -0.45F, 0.45F);
        targetCursorNdcY = Mth.clamp((turnDragSignedY / requiredPx) * 0.36F, -0.38F, 0.38F);

        int step = (turnDragProgress >= 0.70F) ? 2 : (turnDragProgress >= 0.35F ? 1 : 0);
        if (step > lastTurnMilestone && mc.level != null) {
            lastTurnMilestone = step;
            mc.level.playSound(mc.player, carcass.getX(), carcass.getY(), carcass.getZ(),
                    SoundEvents.WOOL_STEP, SoundSource.PLAYERS,
                    0.32F, 0.78F + 0.14F * step);
        } else if (turnDragProgress < 0.20F && lastTurnMilestone > 0) {
            lastTurnMilestone = 0;
        }

        if (turnDragProgress >= 1.0F) {
            float axisX = turnDragAxisLocalX;
            float axisZ = turnDragAxisLocalZ;
            carcass.startPredictedClientTurn(axisX, axisZ, 42.0F);
            PacketDistributor.sendToServer(new RequestTurnCarcassPayload(carcass.getId(), axisX, axisZ));
            triggerBodyTurn(mc.player.getId(), carcass.getId(), axisX, axisZ, true);
            turnDragProgress = 1.0F;
            requireUseKeyRelease = true;
            unlockCamera(mc);
            actionCooldownTicks = 10;
            return;
        }
        updateLockedCollision(mc, carcass);
    }

    private static void handleKnifeMouseDelta(Minecraft mc, AbstractCarcassEntity carcass, double dx, double dy) {
        if (lockedJoint == null || !carcass.hasPart(lockedJoint)) {
            unlockCamera(mc);
            return;
        }
        CarcassSpecies species = carcass.getSpecies();
        float requiredPx = species.cutStrokePx
                * ButcheryWeapons.getStrokeMultiplier(mc.player.getMainHandItem())
                * (carcass.isBabyCarcass() ? 0.72F : 1.0F);

        // Keep virtual cursor strictly constrained within the locked body part's spatial bounds
        targetCursorNdcX = Mth.clamp(targetCursorNdcX + (float) (dx * CURSOR_SENSITIVITY_NDC_PER_PX), lockedMinNdcX, lockedMaxNdcX);
        targetCursorNdcY = Mth.clamp(targetCursorNdcY + (float) (dy * CURSOR_SENSITIVITY_NDC_PER_PX), lockedMinNdcY, lockedMaxNdcY);

        // Tissue resistance curves across Skin -> Muscle -> Heavy Bone -> Final Snap
        float resistance;
        if (cutProgress < 0.35F) {
            resistance = 1.15F;
        } else if (cutProgress < 0.75F) {
            resistance = 0.95F;
        } else if (cutProgress < 0.92F) {
            resistance = 0.68F;
        } else {
            resistance = 1.35F;
        }

        double strokeStep = (Math.max(0.0D, dy) + Math.abs(dx) * 0.52D) * resistance;
        if (strokeStep <= 0.01D) {
            updateLockedCollision(mc, carcass);
            return;
        }
        strokePixels = Mth.clamp(strokePixels + (float) strokeStep, 0.0F, requiredPx);
        cutProgress = strokePixels / requiredPx;
        float sawPulse = Mth.sin(strokePixels * 0.14F) * 0.055F;
        liveSawOffset = Mth.clamp(sawPulse + (float) (dx * 0.0014D), -0.065F, 0.065F);

        Vec3 jointWorld = getLivePartWorldPos(carcass, lockedJoint, 1.0F);
        carcass.setClientSlicingPressure(cutProgress > 0.01F);

        // Continuous escalating blood splurge during active sawing (camera-projected stroke direction)
        int sprayStep = (int) (strokePixels / 5.5F);
        if (sprayStep > lastSprayPixelMilestone && mc.level != null) {
            lastSprayPixelMilestone = sprayStep;
            emitActiveCuttingBloodSplurge(mc, carcass, lockedJoint, cutProgress, dx, dy, true);
            if (species.tissueType.hasBloodPool && cutProgress >= 0.25F && squirtAudioCooldownTicks <= 0) {
                playActiveBloodSquirtSound(mc, carcass, lockedJoint, cutProgress);
                squirtAudioCooldownTicks = 6;
            }
        }

        int cutAudioStep = (int) (strokePixels / 16.0F);
        if (cutAudioStep > lastCutAudioStep && cutAudioCooldownTicks <= 0 && mc.level != null && mc.player != null) {
            lastCutAudioStep = cutAudioStep;
            cutAudioCooldownTicks = 4;
            playActiveCuttingStrokeSound(mc, carcass, jointWorld, cutProgress);
        }

        int step = Math.min(3, (int) (cutProgress * 4.0F));
        if (step > lastMilestone && mc.level != null && mc.player != null) {
            lastMilestone = step;
            float weightPitch = 1.0F / (float) Math.pow(species.massScale, 0.35D);
            mc.level.playSound(
                    mc.player,
                    jointWorld.x, jointWorld.y, jointWorld.z,
                    SoundEvents.AXE_STRIP,
                    SoundSource.PLAYERS,
                    0.28F,
                    (1.45F + 0.12F * step) * weightPitch
            );
            if (step >= 3) {
                mc.level.playSound(
                        mc.player,
                        jointWorld.x, jointWorld.y, jointWorld.z,
                        SoundEvents.BONE_BLOCK_STEP,
                        SoundSource.PLAYERS,
                        0.55F,
                        Mth.clamp(1.15F / species.massScale, 0.65F, 1.25F)
                );
                shakeIntensity = Math.max(shakeIntensity, 0.28F * species.massScale);
            }
        }

        if (cutProgress >= 1.0F) {
            clientWeaponBloodTicks = 220;
            PacketDistributor.sendToServer(new SeverLimbPayload(
                    carcass.getId(),
                    lockedJoint.index,
                    lockedJoint.defaultSwipeAngleRad,
                    true,
                    true
            ));
            requireUseKeyRelease = true;
            unlockCamera(mc);
            actionCooldownTicks = 8;
            return;
        }
        updateLockedCollision(mc, carcass);
    }

    private static void handlePrepMouseDelta(Minecraft mc, AbstractCarcassEntity carcass, double dx, double dy) {
        if (lockedPrepZone == null || !carcass.hasPrepZone(lockedPrepZone)) {
            unlockCamera(mc);
            return;
        }
        CarcassSpecies species = carcass.getSpecies();
        float requiredPx = Math.max(16.0F, species.getPrepStrokePx(shearsMode) * (carcass.isBabyCarcass() ? 0.72F : 1.0F));
        if (species.prepType == CarcassSpecies.PrepType.HIDE) {
            if (knifeSkinMode) {
                requiredPx *= ButcheryWeapons.getStrokeMultiplier(mc.player.getMainHandItem());
                requiredPx *= 2.65F * Mth.clamp((float) Math.sqrt(species.massScale), 0.85F, 1.30F);
            } else {
                requiredPx *= 2.15F;
            }
        } else if (species.prepType == CarcassSpecies.PrepType.SHELL) {
            if (knifeSkinMode) {
                requiredPx *= ButcheryWeapons.getStrokeMultiplier(mc.player.getMainHandItem());
            }
            requiredPx *= 1.55F;
        } else if (knifeSkinMode) {
            requiredPx *= ButcheryWeapons.getStrokeMultiplier(mc.player.getMainHandItem());
        }

        // Keep virtual cursor strictly constrained within the locked prep zone's spatial bounds
        targetCursorNdcX = Mth.clamp(targetCursorNdcX + (float) (dx * CURSOR_SENSITIVITY_NDC_PER_PX), lockedMinNdcX, lockedMaxNdcX);
        targetCursorNdcY = Mth.clamp(targetCursorNdcY + (float) (dy * CURSOR_SENSITIVITY_NDC_PER_PX), lockedMinNdcY, lockedMaxNdcY);

        double rawMag = Math.hypot(dx, dy);
        if (rawMag < 0.6D) {
            updateLockedCollision(mc, carcass);
            return;
        }
        reboundPrepZone = null;
        reboundCarcassId = -1;

        double pullStep;
        if (species.prepType == CarcassSpecies.PrepType.HIDE) {
            double cappedMag = Math.min(rawMag, 14.0D) + Math.max(0.0D, rawMag - 14.0D) * 0.18D;
            float stageResist;
            if (prepProgress < 0.18F) {
                stageResist = 0.78F;
            } else if (prepProgress < 0.52F) {
                stageResist = 0.55F;
            } else if (prepProgress < 0.88F) {
                stageResist = 0.62F;
            } else {
                stageResist = 0.85F;
            }
            pullStep = cappedMag * stageResist * (knifeSkinMode ? 0.92D : 0.72D);
        } else {
            pullStep = (shearsMode || knifeSkinMode)
                    ? rawMag * 0.92D
                    : Math.max(-dy, rawMag * 0.55D * (dy <= 1.2D ? 1.0D : 0.0D));
        }
        strokePixels = Mth.clamp(strokePixels + (float) pullStep, 0.0F, requiredPx);
        prepProgress = strokePixels / requiredPx;

        if (knifeSkinMode) {
            liveSkinSweep = Mth.clamp(liveSkinSweep + (float) ((dx - dy * 0.35D) * 0.0011D), -0.068F, 0.068F);
            double speed = Math.hypot(dx, dy);
            boolean reversed = (dx * lastSkinDx + dy * lastSkinDy) < -18.0D && speed > 14.0D;
            if (speed > 62.0D || reversed) {
                skinPrecision = Math.max(0.25F, skinPrecision - 0.075F);
                if (mc.level != null) {
                    Vec3 nickPos = getLivePrepWorldPos(carcass, lockedPrepZone, 1.0F);
                    for (int i = 0; i < 3; i++) {
                        mc.level.addParticle(SCRAPE_DROPLET,
                                nickPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                                nickPos.y + 0.04D,
                                nickPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                                (mc.level.random.nextDouble() - 0.5D) * 0.05D, 0.05D, (mc.level.random.nextDouble() - 0.5D) * 0.05D);
                    }
                    if (mc.player != null) {
                        mc.level.playSound(mc.player, nickPos.x, nickPos.y, nickPos.z,
                                SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.22F, 1.15F);
                    }
                }
            } else if (speed > 1.2D) {
                skinPrecision = Math.min(1.0F, skinPrecision + 0.008F);
            }
            lastSkinDx = dx;
            lastSkinDy = dy;
        }

        Vec3 zoneWorld = getLivePrepWorldPos(carcass, lockedPrepZone, 1.0F);
        carcass.setClientPrepTugActive(prepProgress > 0.05F);

        if (knifeSkinMode && mc.level != null) {
            int fasciaIdx = (int) Math.floor((prepProgress - 0.22F) / 0.085F);
            if (prepProgress >= 0.22F && fasciaIdx > lastFasciaSnapIndex && fasciaIdx < 8) {
                lastFasciaSnapIndex = fasciaIdx;
                if (mc.player != null) {
                    mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                            SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.24F, 1.50F + 0.06F * fasciaIdx);
                }
                BloodParticleOptions snapDrop = BloodParticleOptions.forTissue(species.tissueType, 1.0F, false);
                for (int i = 0; i < 4; i++) {
                    double ox = (mc.level.random.nextDouble() - 0.5D) * 0.075D;
                    double oz = (mc.level.random.nextDouble() - 0.5D) * 0.075D;
                    mc.level.addParticle(i == 0 ? FAT_SHAVING_PARTICLE : snapDrop,
                            zoneWorld.x + ox, zoneWorld.y + 0.04D, zoneWorld.z + oz,
                            ox * 1.0D, 0.065D + mc.level.random.nextDouble() * 0.05D, oz * 1.0D);
                }
            }
            boolean isScrapeStage = prepProgress >= 0.18F && prepProgress < 0.52F;
            float sprayInterval = isScrapeStage ? 14.0F : 18.0F;
            int sprayStep = (int) (strokePixels / sprayInterval);
            if (sprayStep > lastSkinSprayMilestone) {
                lastSkinSprayMilestone = sprayStep;
                BloodParticleOptions skinDrop = BloodParticleOptions.forTissue(species.tissueType, 0.88F, false);
                if (isScrapeStage) {
                    for (int i = 0; i < 4; i++) {
                        double ox = (mc.level.random.nextDouble() - 0.5D) * 0.11D;
                        double oy = mc.level.random.nextDouble() * 0.04D;
                        double oz = (mc.level.random.nextDouble() - 0.5D) * 0.11D;
                        mc.level.addParticle(FAT_SHAVING_PARTICLE,
                                zoneWorld.x + ox * 0.5D, zoneWorld.y + 0.03D + oy, zoneWorld.z + oz * 0.5D,
                                ox * 1.15D + dx * 0.004D, 0.065D + mc.level.random.nextDouble() * 0.04D, oz * 1.15D + dy * 0.004D);
                    }
                    for (int i = 0; i < 2; i++) {
                        double ox = (mc.level.random.nextDouble() - 0.5D) * 0.09D;
                        double oz = (mc.level.random.nextDouble() - 0.5D) * 0.09D;
                        mc.level.addParticle(i == 0 ? HIDE_DUST : skinDrop,
                                zoneWorld.x + ox, zoneWorld.y + 0.03D, zoneWorld.z + oz,
                                ox * 0.8D, 0.055D, oz * 0.8D);
                    }
                    if (mc.player != null) {
                        float scrapeFrac = Mth.clamp((prepProgress - 0.18F) / 0.34F, 0.0F, 1.0F);
                        mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                                SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                                0.24F, 1.52F + 0.18F * scrapeFrac);
                        if ((sprayStep & 1) == 0) {
                            mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                                    SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS,
                                    0.14F, 1.25F + 0.20F * scrapeFrac);
                        }
                    }
                } else {
                    for (int i = 0; i < 3; i++) {
                        double ox = (mc.level.random.nextDouble() - 0.5D) * 0.10D;
                        double oy = mc.level.random.nextDouble() * 0.05D;
                        double oz = (mc.level.random.nextDouble() - 0.5D) * 0.10D;
                        mc.level.addParticle(i == 0 ? HIDE_DUST : skinDrop,
                                zoneWorld.x + ox, zoneWorld.y + 0.03D + oy, zoneWorld.z + oz,
                                ox * 0.65D, 0.055D, oz * 0.65D);
                    }
                    if (mc.player != null) {
                        mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                                SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                                0.18F, 1.38F + 0.22F * prepProgress);
                    }
                }
            }
        }

        int step = (prepProgress >= 0.70F) ? 2 : (prepProgress >= 0.35F ? 1 : 0);
        if (step > lastMilestone && mc.level != null && mc.player != null) {
            lastMilestone = step;
            Vec3 emitPos = zoneWorld.add(0.0D, 0.02D, 0.0D);
            emitPrepMilestoneFeedback(mc, carcass, emitPos, step);
        }

        if (prepProgress >= 1.0F) {
            prepSnapTick = PREP_SNAP_DURATION_TICKS;
            prevPrepSnapTick = PREP_SNAP_DURATION_TICKS;
            SKIN_LIFT_SPRING.addImpulse(2.6F);
            SKIN_SWEEP_SPRING.addImpulse(0.32F);
            if (knifeSkinMode && mc.level != null && mc.player != null) {
                mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                        SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.44F, 1.08F);
                mc.level.playSound(mc.player, zoneWorld.x, zoneWorld.y, zoneWorld.z,
                        SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.38F, 0.78F);
            }
            PacketDistributor.sendToServer(new PluckTuftPayload(
                    carcass.getId(),
                    lockedPrepZone.index,
                    true,
                    knifeSkinMode ? skinPrecision : 0.75F
            ));
            triggerPrepImpact(species.massScale);
            if (species.prepType == CarcassSpecies.PrepType.FEATHERS) {
                handFeatherSpecks = Math.min(6, handFeatherSpecks + 2);
            }
            requireUseKeyRelease = true;
            unlockCamera(mc);
            actionCooldownTicks = (species.prepType == CarcassSpecies.PrepType.HIDE) ? 12 : (shearsMode ? 4 : 6);
            return;
        }
        updateLockedCollision(mc, carcass);
    }

    private static void emitPrepMilestoneFeedback(
            Minecraft mc,
            AbstractCarcassEntity carcass,
            Vec3 emitPos,
            int step
    ) {
        CarcassSpecies species = carcass.getSpecies();
        switch (species.prepType) {
            case FEATHERS -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.26F, 1.35F + 0.14F * step);
                int looseCount = 1 + mc.level.random.nextInt(2);
                for (int i = 0; i < looseCount; i++) {
                    mc.level.addParticle(
                            ModParticles.FLOATING_FEATHER.get(),
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.08D,
                            emitPos.y + 0.03D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.08D,
                            (mc.level.random.nextDouble() - 0.5D) * 0.04D,
                            0.05D + mc.level.random.nextDouble() * 0.03D,
                            (mc.level.random.nextDouble() - 0.5D) * 0.04D
                    );
                }
            }
            case HIDE -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.36F, 0.85F + 0.12F * step);
                if (knifeSkinMode) {
                    mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                            SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.24F, 1.48F + 0.14F * step);
                    if (step >= 2) {
                        mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                                SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.26F, 0.72F);
                    }
                }
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(i == 0 ? SCRAPE_DROPLET : HIDE_DUST,
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            emitPos.y + 0.03D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            0.0D, 0.04D, 0.0D);
                }
            }
            case SHELL -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 0.40F, 0.90F + 0.14F * step);
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.ARMOR_EQUIP_TURTLE.value(), SoundSource.PLAYERS, 0.32F, 0.88F + 0.10F * step);
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(HIDE_DUST,
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            emitPos.y + 0.03D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            0.0D, 0.045D, 0.0D);
                }
            }
            case WOOL -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        shearsMode ? SoundEvents.SHEEP_SHEAR : SoundEvents.WOOL_BREAK,
                        SoundSource.PLAYERS, 0.34F, 1.05F + 0.12F * step);
                BlockParticleOption wool = new BlockParticleOption(ParticleTypes.BLOCK,
                        AbstractCarcassEntity.getWoolBlockForColor(carcass.getWoolColor()).defaultBlockState());
                for (int i = 0; i < 3; i++) {
                    mc.level.addParticle(wool,
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            emitPos.y + 0.04D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            0.0D, 0.05D, 0.0D);
                }
            }
            case MUSHROOMS -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.FUNGUS_BREAK, SoundSource.PLAYERS, 0.40F, 1.05F + 0.12F * step);
                boolean brown = carcass instanceof com.realisticbutchery.entity.UniversalCarcassEntity u
                        && u.getVariantTextureString().contains("brown");
                BlockParticleOption shroom = new BlockParticleOption(ParticleTypes.BLOCK,
                        (brown ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK).defaultBlockState());
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(shroom,
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            emitPos.y + 0.04D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            0.0D, 0.05D, 0.0D);
                }
            }
            case PUMPKIN -> {
                mc.level.playSound(mc.player, emitPos.x, emitPos.y, emitPos.z,
                        SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.42F, 1.00F + 0.10F * step);
                BlockParticleOption pumpkin = new BlockParticleOption(ParticleTypes.BLOCK,
                        Blocks.CARVED_PUMPKIN.defaultBlockState());
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(pumpkin,
                            emitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            emitPos.y + 0.04D,
                            emitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.10D,
                            0.0D, 0.05D, 0.0D);
                }
            }
            case NONE -> {
            }
        }
    }

    private record CursorRay(Vec3 start, Vec3 end) {
    }

    private static CursorRay computeCursorRay(Minecraft mc, float ndcX, float ndcY) {
        return computeViewRay(mc, ndcX, ndcY, MAX_REACH + 1.2D);
    }

    private static CursorRay computeViewRay(Minecraft mc, float ndcX, float ndcY, double rayLen) {
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos;
        Vec3 camForward;
        Vec3 camUp;
        Vec3 camRight;
        if (camera.isInitialized()) {
            camPos = camera.getPosition();
            Vector3f lookJ = camera.getLookVector();
            Vector3f upJ = camera.getUpVector();
            Vector3f leftJ = camera.getLeftVector();
            camForward = new Vec3(lookJ.x(), lookJ.y(), lookJ.z()).normalize();
            camUp = new Vec3(upJ.x(), upJ.y(), upJ.z()).normalize();
            camRight = new Vec3(-leftJ.x(), -leftJ.y(), -leftJ.z()).normalize();
        } else {
            camPos = mc.player.getEyePosition(1.0F);
            camForward = mc.player.getViewVector(1.0F).normalize();
            camRight = camForward.cross(WORLD_UP);
            if (camRight.lengthSqr() < 1.0E-4D) {
                camRight = new Vec3(1.0D, 0.0D, 0.0D);
            } else {
                camRight = camRight.normalize();
            }
            camUp = camRight.cross(camForward).normalize();
        }

        if (ndcX == 0.0F && ndcY == 0.0F) {
            return new CursorRay(camPos, camPos.add(camForward.scale(rayLen)));
        }

        double tanHalfFovY = Math.tan(Math.toRadians(lastWorldFovDeg * 0.5D));
        int winW = Math.max(1, mc.getWindow().getScreenWidth());
        int winH = Math.max(1, mc.getWindow().getScreenHeight());
        double aspect = (double) winW / (double) winH;

        Vec3 dir = camForward
                .add(camRight.scale(ndcX * aspect * tanHalfFovY))
                .add(camUp.scale(-ndcY * tanHalfFovY))
                .normalize();
        return new CursorRay(camPos, camPos.add(dir.scale(rayLen)));
    }

    private static Vec3 projectRayToCarcassDepth(Vec3 start, Vec3 end, AbstractCarcassEntity carcass) {
        Vec3 dir = end.subtract(start);
        double lenSq = dir.lengthSqr();
        if (lenSq < 1.0E-8D) {
            return carcass.position().add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.5D, 0.0D);
        }
        dir = dir.scale(1.0D / Math.sqrt(lenSq));
        Vec3 center = new Vec3(
                carcass.getX(),
                carcass.getY() + carcass.getSpecies().topSurfaceHeight * 0.5D,
                carcass.getZ()
        );
        double depth = Mth.clamp(center.subtract(start).dot(dir), 0.35D, MAX_REACH);
        return start.add(dir.scale(depth));
    }

    private static ProjectedHandPoint projectWorldPointToWorldNdc(Minecraft mc, Vec3 worldPoint) {
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.getPosition();
        Vector3f lookJ = camera.getLookVector();
        Vector3f upJ = camera.getUpVector();
        Vector3f leftJ = camera.getLeftVector();

        Vec3 camForward = new Vec3(lookJ.x(), lookJ.y(), lookJ.z()).normalize();
        Vec3 camUp = new Vec3(upJ.x(), upJ.y(), upJ.z()).normalize();
        Vec3 camRight = new Vec3(-leftJ.x(), -leftJ.y(), -leftJ.z()).normalize();

        Vec3 delta = worldPoint.subtract(camPos);
        double depth = Math.max(0.20D, delta.dot(camForward));
        double vx = delta.dot(camRight);
        double vy = delta.dot(camUp);

        double tanHalfFovY = Math.tan(Math.toRadians(lastWorldFovDeg * 0.5D));
        int winW = Math.max(1, mc.getWindow().getScreenWidth());
        int winH = Math.max(1, mc.getWindow().getScreenHeight());
        double aspect = (double) winW / (double) winH;

        float ndcX = Mth.clamp((float) (vx / (depth * Math.max(0.05D, aspect * tanHalfFovY))), -0.58F, 0.58F);
        float ndcY = Mth.clamp((float) (-vy / (depth * Math.max(0.05D, tanHalfFovY))), -0.50F, 0.44F);
        return new ProjectedHandPoint(new Vector3f(ndcX, ndcY, -1.0F), delta.length(), 1.0D);
    }

    private static void updateLockedSpatialBounds(Minecraft mc, AbstractCarcassEntity carcass) {
        if (mc.player == null || carcass == null || turnMode) {
            lockedMinNdcX = -0.45F;
            lockedMaxNdcX = 0.45F;
            lockedMinNdcY = -0.38F;
            lockedMaxNdcY = 0.38F;
            return;
        }
        Vec3 worldCenter = null;
        float radius = 0.16F;
        float scale = carcass.getVisualTotalScale();
        if (knifeMode && lockedJoint != null) {
            worldCenter = getLivePartWorldPos(carcass, lockedJoint, 1.0F);
            radius = Math.max(0.08F, Math.max(lockedJoint.boneHalfW, Math.max(lockedJoint.boneHalfH, lockedJoint.boneHalfD)) * scale);
        } else if (!knifeMode && lockedPrepZone != null) {
            worldCenter = getLivePrepWorldPos(carcass, lockedPrepZone, 1.0F);
            radius = Math.max(0.08F, Math.max(lockedPrepZone.boneHalfW, Math.max(lockedPrepZone.boneHalfH, lockedPrepZone.boneHalfD)) * scale);
        }
        if (worldCenter == null) {
            lockedMinNdcX = -0.20F;
            lockedMaxNdcX = 0.20F;
            lockedMinNdcY = -0.18F;
            lockedMaxNdcY = 0.18F;
            return;
        }
        ProjectedHandPoint proj = projectWorldPointToWorldNdc(mc, worldCenter);
        double tanHalfFovY = Math.tan(Math.toRadians(lastWorldFovDeg * 0.5D));
        int winW = Math.max(1, mc.getWindow().getScreenWidth());
        int winH = Math.max(1, mc.getWindow().getScreenHeight());
        double aspect = (double) winW / (double) winH;
        double depth = Math.max(0.35D, proj.worldDist());
        float halfY = Mth.clamp((float) ((radius * 1.15D) / Math.max(0.08D, depth * tanHalfFovY)), 0.09F, 0.20F);
        float halfX = Mth.clamp((float) ((radius * 1.15D) / Math.max(0.08D, depth * aspect * tanHalfFovY)), 0.09F, 0.22F);
        float cx = Mth.clamp(proj.viewPos().x(), -0.42F, 0.42F);
        float cy = Mth.clamp(proj.viewPos().y(), -0.36F, 0.34F);
        lockedMinNdcX = Mth.clamp(cx - halfX, -0.56F, 0.56F);
        lockedMaxNdcX = Mth.clamp(cx + halfX, -0.56F, 0.56F);
        lockedMinNdcY = Mth.clamp(cy - halfY, -0.48F, 0.42F);
        lockedMaxNdcY = Mth.clamp(cy + halfY, -0.48F, 0.42F);
        targetCursorNdcX = Mth.clamp(targetCursorNdcX, lockedMinNdcX, lockedMaxNdcX);
        targetCursorNdcY = Mth.clamp(targetCursorNdcY, lockedMinNdcY, lockedMaxNdcY);
    }

    private static void updateLockedCollision(Minecraft mc, AbstractCarcassEntity carcass) {
        hoveredCarcassId = carcass.getId();
        if (mc.player == null) {
            hoveredPart = null;
            hoveredPrepZone = null;
            return;
        }

        if (turnMode) {
            hoveredPart = null;
            hoveredPrepZone = null;
            CursorRay ray = computeCursorRay(mc, targetCursorNdcX, targetCursorNdcY);
            cursorWorldHit = projectRayToCarcassDepth(ray.start(), ray.end(), carcass);
            return;
        }

        if (knifeMode) {
            hoveredPrepZone = null;
            if (lockedJoint == null || !carcass.hasPart(lockedJoint)) {
                unlockCamera(mc);
                return;
            }
            hoveredPart = lockedJoint;
            updateLockedSpatialBounds(mc, carcass);
            cursorWorldHit = getLivePartWorldPos(carcass, lockedJoint, 1.0F);
        } else {
            hoveredPart = null;
            if (lockedPrepZone == null || !carcass.hasPrepZone(lockedPrepZone)) {
                unlockCamera(mc);
                return;
            }
            hoveredPrepZone = lockedPrepZone;
            updateLockedSpatialBounds(mc, carcass);
            cursorWorldHit = getLivePrepWorldPos(carcass, lockedPrepZone, 1.0F);
        }
    }

    private record Basis(Vec3 right, Vec3 forward) {
    }

    private static Basis computePlayerHorizontalBasis(LocalPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flatForward = new Vec3(look.x, 0.0D, look.z);
        if (flatForward.lengthSqr() < 1.0E-4D) {
            float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
            flatForward = new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad));
        } else {
            flatForward = flatForward.normalize();
        }
        Vec3 flatRight = flatForward.cross(WORLD_UP);
        if (flatRight.lengthSqr() < 1.0E-4D) {
            flatRight = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            flatRight = flatRight.normalize();
        }
        return new Basis(flatRight, flatForward);
    }

    public static void recordFov(double fovDeg, boolean usedConfiguredFov) {
        double clamped = Mth.clamp(fovDeg, 25.0D, 130.0D);
        if (usedConfiguredFov) {
            lastWorldFovDeg = clamped;
        } else {
            lastHandFovDeg = clamped;
        }
    }

    public static double getLastWorldFovDeg() {
        return lastWorldFovDeg;
    }

    public static void recordLiveBoneLocalOffset(int entityId, String boneName, double ox, double oy, double oz) {
        if (!Double.isFinite(ox) || !Double.isFinite(oy) || !Double.isFinite(oz)) {
            return;
        }
        LIVE_BONE_LOCAL_OFFSETS.computeIfAbsent(entityId, id -> new HashMap<>())
                .put(boneName, new Vec3(ox, oy, oz));
    }

    public static void recordLiveBonePose(int entityId, String boneName, Matrix4f localToEntity) {
        if (localToEntity == null) {
            return;
        }
        Matrix4f forward = new Matrix4f(localToEntity);
        if (Math.abs(forward.determinant()) < 1.0E-8F) {
            return;
        }
        Matrix4f inv = new Matrix4f(forward).invert();
        Vector3f p = forward.transformPosition(new Vector3f(0.0F, 0.0F, 0.0F));
        LIVE_BONE_POSES.computeIfAbsent(entityId, id -> new HashMap<>())
                .put(boneName, new LiveBonePose(forward, inv, new Vec3(p.x(), p.y(), p.z())));
    }

    private static Vec3 transformPos(Matrix4f mat, Vec3 v) {
        Vector3f p = new Vector3f((float) v.x, (float) v.y, (float) v.z);
        mat.transformPosition(p);
        return new Vec3(p.x(), p.y(), p.z());
    }

    public static PartSpec.RayHit raycastLivePartOBB(
            AbstractCarcassEntity carcass,
            Vec3 rayStart,
            Vec3 rayEnd,
            float partialTick
    ) {
        if (carcass == null) {
            return null;
        }
        Map<String, LiveBonePose> poses = LIVE_BONE_POSES.get(carcass.getId());
        if (poses == null || poses.isEmpty() || !poses.containsKey("body")) {
            return CarcassLocalRaycast.raycastPart(carcass, rayStart, rayEnd, partialTick);
        }

        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
        Vec3 relStart = rayStart.subtract(cx, cy, cz);
        Vec3 relEnd = rayEnd.subtract(cx, cy, cz);

        CarcassSpecies species = carcass.getSpecies();
        int partsMask = carcass.getPartsMask();

        PartSpec bestUnlocked = null;
        Vec3 bestUnlockedWorldHit = null;
        double bestUnlockedDistSq = Double.MAX_VALUE;

        // Pass 1: intersect all present & unlocked parts directly in live animated bone space
        for (PartSpec candidate : species.parts()) {
            if ((partsMask & candidate.bit) == 0 || !carcass.isPartUnlocked(candidate)) {
                continue;
            }
            LiveBonePose pose = poses.get(candidate.boneName);
            if (pose == null) {
                continue;
            }
            Vec3 localStart = transformPos(pose.entityToLocal(), relStart);
            Vec3 localEnd = transformPos(pose.entityToLocal(), relEnd);
            float inflate = candidate.isBody ? 0.0F : 0.008F;
            Optional<Vec3> clip = CarcassLocalRaycast.clipOrContains(candidate.getBoneLocalAABB(inflate), localStart, localEnd);
            if (clip.isPresent()) {
                Vec3 inEntity = transformPos(pose.localToEntity(), clip.get());
                Vec3 worldHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                double distSq = rayStart.distanceToSqr(worldHit);
                if (distSq < bestUnlockedDistSq) {
                    bestUnlockedDistSq = distSq;
                    bestUnlocked = candidate;
                    bestUnlockedWorldHit = worldHit;
                }
            }
        }

        // Pass 2: solid inner body occlusion only if the torso center sits clearly in front of an unlocked limb
        if (bestUnlocked != null && !bestUnlocked.isBody) {
            PartSpec bodyPart = species.getBodyPart();
            if ((partsMask & bodyPart.bit) != 0 && !carcass.isPartUnlocked(bodyPart)) {
                LiveBonePose bodyPose = poses.get("body");
                if (bodyPose != null) {
                    Vec3 bodyStart = transformPos(bodyPose.entityToLocal(), relStart);
                    Vec3 bodyEnd = transformPos(bodyPose.entityToLocal(), relEnd);
                    AABB innerBody = bodyPart.getBoneLocalAABB(-0.025F);
                    if (!innerBody.contains(bodyStart)) {
                        Optional<Vec3> bodyClip = innerBody.clip(bodyStart, bodyEnd);
                        if (bodyClip.isPresent()) {
                            Vec3 inEntity = transformPos(bodyPose.localToEntity(), bodyClip.get());
                            Vec3 bodyWorldHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                            double bodyDistSq = rayStart.distanceToSqr(bodyWorldHit);
                            if (bodyDistSq + 0.06D * carcass.getVisualTotalScale() < bestUnlockedDistSq) {
                                return null;
                            }
                        }
                    }
                }
            }
        }

        return bestUnlocked != null ? new PartSpec.RayHit(bestUnlocked, bestUnlockedWorldHit) : null;
    }

    public static PrepZoneSpec.RayHit raycastLivePrepOBB(
            AbstractCarcassEntity carcass,
            Vec3 rayStart,
            Vec3 rayEnd,
            float partialTick
    ) {
        if (carcass == null) {
            return null;
        }
        Map<String, LiveBonePose> poses = LIVE_BONE_POSES.get(carcass.getId());
        if (poses == null || poses.isEmpty() || !poses.containsKey("body")) {
            return CarcassLocalRaycast.raycastPrepZone(carcass, rayStart, rayEnd, partialTick);
        }

        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
        Vec3 relStart = rayStart.subtract(cx, cy, cz);
        Vec3 relEnd = rayEnd.subtract(cx, cy, cz);

        CarcassSpecies species = carcass.getSpecies();
        int prepMask = carcass.getPrepMask();

        PrepZoneSpec best = null;
        Vec3 bestWorldHit = null;
        double bestDistSq = Double.MAX_VALUE;

        // Pass 1: direct hit against inflated live prep flap bones
        for (PrepZoneSpec zone : species.prepZones()) {
            if ((prepMask & zone.bit) == 0) {
                continue;
            }
            LiveBonePose pose = poses.get(zone.boneName);
            if (pose == null) {
                continue;
            }
            Vec3 localStart = transformPos(pose.entityToLocal(), relStart);
            Vec3 localEnd = transformPos(pose.entityToLocal(), relEnd);
            Optional<Vec3> clip = CarcassLocalRaycast.clipOrContains(zone.getBoneLocalAABB(0.048F), localStart, localEnd);
            if (clip.isPresent()) {
                Vec3 inEntity = transformPos(pose.localToEntity(), clip.get());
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
        // cleanly selects the nearest remaining prep zone in world space
        if (prepMask != 0) {
            LiveBonePose bodyPose = poses.get("body");
            if (bodyPose != null) {
                Vec3 bodyStart = transformPos(bodyPose.entityToLocal(), relStart);
                Vec3 bodyEnd = transformPos(bodyPose.entityToLocal(), relEnd);
                AABB hullInBodySpace = species.getPrepHullLocalAABB().move(
                        0.0D,
                        -species.restPivotYPx / 16.0D,
                        -species.rootPivotZPx / 16.0D
                );
                Optional<Vec3> hullClip = CarcassLocalRaycast.clipOrContains(hullInBodySpace, bodyStart, bodyEnd);
                if (hullClip.isPresent()) {
                    Vec3 inEntity = transformPos(bodyPose.localToEntity(), hullClip.get());
                    Vec3 worldHullHit = new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
                    PrepZoneSpec nearestZone = null;
                    double nearestDistSq = Double.MAX_VALUE;
                    for (PrepZoneSpec zone : species.prepZones()) {
                        if ((prepMask & zone.bit) == 0) {
                            continue;
                        }
                        Vec3 zoneWorldPos = getLivePrepWorldPos(carcass, zone, partialTick);
                        double dSq = zoneWorldPos.distanceToSqr(worldHullHit);
                        if (dSq < nearestDistSq) {
                            nearestDistSq = dSq;
                            nearestZone = zone;
                        }
                    }
                    if (nearestZone != null) {
                        return new PrepZoneSpec.RayHit(nearestZone, worldHullHit);
                    }
                }
            }
        }

        return null;
    }

    public static LiveBonePose getLiveBonePose(int entityId, String boneName) {
        Map<String, LiveBonePose> poses = LIVE_BONE_POSES.get(entityId);
        return poses != null ? poses.get(boneName) : null;
    }

    public static float getCursorNdcX(float partialTick) {
        return Mth.lerp(partialTick, prevCursorNdcX, cursorNdcX);
    }

    public static float getCursorNdcY(float partialTick) {
        return Mth.lerp(partialTick, prevCursorNdcY, cursorNdcY);
    }

    public static boolean hasLockedJoint() {
        return cameraLocked && lockedJoint != null;
    }

    public static String getRelativeHeightLabelKey(AbstractCarcassEntity carcass, PartSpec part) {
        if (carcass == null || part == null || part.counterpartBoneName == null) {
            return null;
        }
        PartSpec counterpart = carcass.getSpecies().getPartByBoneName(part.counterpartBoneName);
        if (counterpart == null) {
            return null;
        }
        Vec3 selfCenter = getLiveOrFallbackPartWorldBoxCenter(carcass, part, 1.0F);
        Vec3 otherCenter = getLiveOrFallbackPartWorldBoxCenter(carcass, counterpart, 1.0F);
        double dy = selfCenter.y - otherCenter.y;
        if (dy > 0.03D) {
            return "hud.realisticbutchery.pos_top";
        }
        if (dy < -0.03D) {
            return "hud.realisticbutchery.pos_bottom";
        }
        return null;
    }

    private static Vec3 getLiveOrFallbackPartWorldBoxCenter(AbstractCarcassEntity carcass, PartSpec part, float partialTick) {
        LiveBonePose pose = getLiveBonePose(carcass.getId(), part.boneName);
        if (pose != null && carcass.hasPart(part)) {
            Vec3 localBoxCenter = new Vec3(part.boneBoxCenterX, part.boneBoxCenterY, part.boneBoxCenterZ);
            Vec3 inEntity = transformPos(pose.localToEntity(), localBoxCenter);
            double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
            double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
            double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
            return new Vec3(cx + inEntity.x, cy + inEntity.y, cz + inEntity.z);
        }
        return CarcassDeathAnimation.getPartWorldBoxCenter(carcass, part, partialTick);
    }

    public static Vec3 getLivePartLocalOffset(AbstractCarcassEntity carcass, PartSpec part) {
        Map<String, Vec3> bones = LIVE_BONE_LOCAL_OFFSETS.get(carcass.getId());
        if (bones != null) {
            Vec3 live = bones.get(part.boneName);
            if (live != null) {
                return live;
            }
        }
        return CarcassDeathAnimation.getPartLocalOffset(carcass, part, 1.0F);
    }

    public static Vec3 getLivePartWorldPos(AbstractCarcassEntity carcass, PartSpec part, float partialTick) {
        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
        return new Vec3(cx, cy, cz).add(getLivePartLocalOffset(carcass, part));
    }

    public static Vec3 getLivePrepLocalOffset(AbstractCarcassEntity carcass, PrepZoneSpec zone) {
        Map<String, Vec3> bones = LIVE_BONE_LOCAL_OFFSETS.get(carcass.getId());
        if (bones != null) {
            Vec3 live = bones.get(zone.boneName);
            if (live != null) {
                return live;
            }
        }
        return CarcassDeathAnimation.getPrepLocalOffset(carcass, zone, 1.0F);
    }

    public static Vec3 getLivePrepWorldPos(AbstractCarcassEntity carcass, PrepZoneSpec zone, float partialTick) {
        double cx = Mth.lerp(partialTick, carcass.xo, carcass.getX());
        double cy = Mth.lerp(partialTick, carcass.yo, carcass.getY());
        double cz = Mth.lerp(partialTick, carcass.zo, carcass.getZ());
        return new Vec3(cx, cy, cz).add(getLivePrepLocalOffset(carcass, zone));
    }

    private record ProjectedHandPoint(Vector3f viewPos, double worldDist, double fovScale) {
    }

    private static ProjectedHandPoint projectWorldPointToHandPass(Minecraft mc, Vec3 worldPoint, float targetDepth) {
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.getPosition();
        Vector3f lookJ = camera.getLookVector();
        Vector3f upJ = camera.getUpVector();
        Vector3f leftJ = camera.getLeftVector();

        Vec3 camForward = new Vec3(lookJ.x(), lookJ.y(), lookJ.z()).normalize();
        Vec3 camUp = new Vec3(upJ.x(), upJ.y(), upJ.z()).normalize();
        Vec3 camRight = new Vec3(-leftJ.x(), -leftJ.y(), -leftJ.z()).normalize();

        Vec3 delta = worldPoint.subtract(camPos);
        double depthInFront = Math.max(0.18D, delta.dot(camForward));
        double vx = delta.dot(camRight);
        double vy = delta.dot(camUp);

        double fovScale = Math.tan(Math.toRadians(lastHandFovDeg * 0.5D))
                / Math.max(0.05D, Math.tan(Math.toRadians(lastWorldFovDeg * 0.5D)));

        Vector3f viewPos = new Vector3f(
                (float) ((vx / depthInFront) * fovScale * targetDepth),
                (float) ((vy / depthInFront) * fovScale * targetDepth),
                -targetDepth
        );
        return new ProjectedHandPoint(viewPos, Math.max(0.35D, delta.length()), fovScale);
    }

    private static void updateSmoothedAlignmentTick(Minecraft mc) {
        PartSpec part = getHighlightedPart(hoveredCarcassId);
        float targetRoll = 0.0F;
        float targetYaw = 0.0F;
        float targetPitch = 0.0F;
        float targetBlend = (part != null || (cameraLocked && (knifeMode || knifeSkinMode))) ? 1.0F : 0.0F;

        if (part != null && mc.player != null && mc.level != null) {
            targetRoll = part.knifeTargetRollDeg * 0.45F;
            targetPitch = part.knifeTargetPitchDeg;
            targetYaw = part.knifeTargetYawDeg * 0.55F;

            AbstractCarcassEntity carcass = mc.level.getEntity(hoveredCarcassId) instanceof AbstractCarcassEntity c ? c : null;
            if (carcass != null) {
                Basis basis = computePlayerHorizontalBasis(mc.player);
                Vec3 seam = part.getWorldSeamDirection(carcass);
                if (seam.dot(basis.forward()) < 0.0D) {
                    seam = seam.scale(-1.0D);
                }
                double sx = seam.dot(basis.right());
                double sz = Math.max(0.12D, seam.dot(basis.forward()));
                targetYaw = Mth.clamp((float) Math.toDegrees(Math.atan2(-sx, sz)), -38.0F, 38.0F);
            }
        }

        float step = 0.32F;
        smoothedRoll = Mth.lerp(step, smoothedRoll, targetRoll);
        smoothedYaw = Mth.lerp(step, smoothedYaw, targetYaw);
        smoothedPitch = Mth.lerp(step, smoothedPitch, targetPitch);
        smoothedBlend = Mth.lerp(step, smoothedBlend, targetBlend);
    }

    private record WeaponRenderProfile(
            float baseReachPitchDeg,
            Vector3f edgeLocalUnpitched,
            Vector3f gripLocalUnpitched,
            double reachScaleFactor,
            float minScale,
            float maxScale
    ) {
    }

    private static WeaponRenderProfile getProfileForWeapon(ButcheryWeapons.WeaponKind kind, float side) {
        return switch (kind) {
            case AXE -> new WeaponRenderProfile(
                    -24.0F,
                    new Vector3f(side * 0.07F, 0.30F, -0.20F),
                    new Vector3f(side * 0.07F, 0.08F, 0.30F),
                    1.10D,
                    0.52F,
                    0.80F
            );
            case TRIDENT -> new WeaponRenderProfile(
                    -46.0F,
                    new Vector3f(side * -0.06F, 0.38F, -0.12F),
                    new Vector3f(side * -0.04F, 0.04F, 0.22F),
                    1.05D,
                    0.50F,
                    0.78F
            );
            case SWORD, OTHER_SHARP -> new WeaponRenderProfile(
                    -28.0F,
                    new Vector3f(side * 0.07F, 0.26F, -0.18F),
                    new Vector3f(side * 0.07F, 0.09F, 0.31F),
                    1.10D,
                    0.52F,
                    0.80F
            );
            default -> new WeaponRenderProfile(
                    -8.0F,
                    new Vector3f(side * -0.012F, -0.185F, -0.460F),
                    new Vector3f(0.0F, -0.015F, 0.190F),
                    1.08D,
                    0.52F,
                    0.80F
            );
        };
    }

    private record KnifePose(
            Vector3f handlePos,
            Vector3f edgePos,
            Quaternionf rotation,
            float knifeScale,
            float smoothReachBlend,
            float rollDeg,
            double worldDist,
            double fovScale,
            WeaponRenderProfile profile
    ) {
    }

    private static KnifePose computeWeaponPose(
            Minecraft mc,
            LocalPlayer player,
            HumanoidArm arm,
            float partialTick,
            float equipProcess,
            ButcheryWeapons.WeaponKind kind
    ) {
        boolean isMainHand = (arm == player.getMainArm());
        float side = (arm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        WeaponRenderProfile profile = getProfileForWeapon(kind, side);

        float springReach = Mth.clamp(REACH_SPRING.get(partialTick), 0.0F, 1.12F);
        float blendReach = isMainHand ? Math.max(springReach, Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F)) : 0.0F;
        float clampedBlend = Mth.clamp(blendReach, 0.0F, 1.0F);
        float smoothReach = clampedBlend * clampedBlend * (3.0F - 2.0F * clampedBlend);
        float cut = isMainHand ? Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F) : 0.0F;
        float chopProgress = ClientKnifeAnimationState.getChopProgress(player.getId(), isMainHand, partialTick);

        float curYaw = isMainHand ? Mth.lerp(partialTick, prevSmoothedYaw, smoothedYaw) : 0.0F;
        float curPitch = isMainHand ? Mth.lerp(partialTick, prevSmoothedPitch, smoothedPitch) : 0.0F;
        float curRoll = isMainHand ? Mth.lerp(partialTick, prevSmoothedRoll, smoothedRoll) : 0.0F;

        boolean skinningActive = knifeSkinMode || lastModeWasKnifeSkin;
        float peel = skinningActive ? Mth.clamp(SKIN_LIFT_SPRING.get(partialTick), 0.0F, 1.25F) : 0.0F;
        float sweep = skinningActive ? SKIN_SWEEP_SPRING.get(partialTick) : 0.0F;
        float sweepNorm = Mth.clamp(sweep / 0.068F, -1.0F, 1.0F);
        float snapFrac = (skinningActive && prepSnapTick > 0)
                ? Mth.clamp(Mth.lerp(partialTick, prevPrepSnapTick, prepSnapTick) / (float) PREP_SNAP_DURATION_TICKS, 0.0F, 1.0F)
                : 0.0F;
        float breath = Mth.sin((player.tickCount + partialTick) * 0.14F);

        float yawDeg = curYaw * (1.0F - 0.35F * (1.0F - smoothReach)) + breath * 0.45F * smoothReach;
        float pitchDeg = curPitch * 0.65F - smoothReach * 14.0F - cut * 10.0F + profile.baseReachPitchDeg() * smoothReach + breath * 0.55F * smoothReach;
        float rollDeg = curRoll * side * 0.75F;

        if (isMainHand && bladeWipeTicks > 0) {
            float wt = 1.0F - Mth.clamp(Mth.lerp(partialTick, prevBladeWipeTicks, bladeWipeTicks) / (float) BLADE_WIPE_DURATION_TICKS, 0.0F, 1.0F);
            float env = Mth.sin(wt * Mth.PI);
            float glide = Mth.sin((wt - 0.25F) * Mth.PI * 1.4F);
            yawDeg += -side * 38.0F * env + side * 12.0F * glide * env;
            pitchDeg += -18.0F * env;
            rollDeg += side * 66.0F * env;
            Vector3f wipeHandle = new Vector3f(
                    side * (0.28F - 0.22F * glide * env),
                    -0.36F + 0.06F * env,
                    -0.58F - 0.06F * env
            );
            Quaternionf wipeRot = new Quaternionf()
                    .rotateY(yawDeg * Mth.DEG_TO_RAD)
                    .rotateX(pitchDeg * Mth.DEG_TO_RAD)
                    .rotateZ(rollDeg * Mth.DEG_TO_RAD);
            Vector3f wipeEdge = new Vector3f(profile.edgeLocalUnpitched()).rotate(wipeRot).add(wipeHandle);
            return new KnifePose(wipeHandle, wipeEdge, wipeRot, 0.88F, env, rollDeg, 1.0D, 1.0D, profile);
        }

        if (skinningActive) {
            if (peel < 0.18F) {
                // Stage 1: Tip-first scoring incision
                float inc = Mth.clamp(peel / 0.18F, 0.0F, 1.0F);
                yawDeg += -side * 12.0F * smoothReach;
                pitchDeg += (-16.0F * inc) * smoothReach;
                rollDeg += side * (28.0F + 18.0F * inc) * smoothReach;
            } else if (peel < 0.52F) {
                // Stage 2: Flatten blade (~16 deg fleshing angle) to scrape subcutaneous fat/membrane
                float scrapeFrac = Mth.clamp((peel - 0.18F) / 0.34F, 0.0F, 1.0F);
                float scrapeOsc = Mth.sin(scrapeFrac * Mth.PI * 8.0F);
                yawDeg += (-side * 16.0F + sweepNorm * 14.0F + 11.0F * scrapeOsc) * smoothReach;
                pitchDeg += (5.0F + 3.0F * scrapeOsc) * smoothReach;
                rollDeg += side * (74.0F + 8.0F * scrapeOsc) * smoothReach;
            } else {
                // Stage 3 & 4: Crescent under-cut sweeps rolling hide back & final detach
                float under = Mth.clamp((peel - 0.52F) / 0.36F, 0.0F, 1.0F);
                float skinOsc = Mth.sin(peel * Mth.PI * 5.0F) * under;
                float tensionVib = (peel > 0.84F) ? Mth.sin((player.tickCount + partialTick) * 3.1F) * 2.2F : 0.0F;
                yawDeg += (-side * (26.0F - 18.0F * under) + sweepNorm * 19.0F + 7.5F * skinOsc) * smoothReach;
                pitchDeg += (15.0F + 9.0F * under - 22.0F * snapFrac + tensionVib) * smoothReach;
                rollDeg += side * (62.0F + 16.0F * sweepNorm + 14.0F * snapFrac) * smoothReach;
            }
        } else if (!skinningActive && knifeMode && lockedJoint != null) {
            rollDeg += side * 14.0F * smoothReach;
            if (cut > 0.01F) {
                float sawCadence = Mth.sin(cut * Mth.PI * 4.0F);
                float boneShudder = (cut > 0.72F && cut < 0.94F) ? Mth.sin((player.tickCount + partialTick) * 3.4F) * 2.4F : 0.0F;
                pitchDeg += (sawCadence * 6.0F + boneShudder) * smoothReach;
                rollDeg += side * (sawCadence * 5.2F) * smoothReach;
            }
        }

        float chopOffY = 0.0F;
        float chopOffZ = 0.0F;
        if (chopProgress >= 0.0F) {
            ClientKnifeAnimationState.ChopState chopState = ClientKnifeAnimationState.getChopState(player.getId());
            float angleRad = chopState != null ? chopState.swipeAngleRad() : Mth.HALF_PI;
            float dirX = Mth.cos(angleRad);

            if (chopProgress < 0.24F) {
                float u = chopProgress / 0.24F;
                float ease = u * u;
                chopOffY -= 0.07F * ease;
                chopOffZ -= 0.08F * ease;
                pitchDeg -= 26.0F * ease;
                yawDeg -= dirX * 14.0F * ease;
                rollDeg += side * (12.0F * ease);
            } else if (chopProgress < 0.44F) {
                float u = (chopProgress - 0.24F) / 0.20F;
                float shudder = Mth.sin(u * Mth.PI * 2.5F) * 1.6F * (1.0F - u);
                chopOffY -= 0.07F;
                chopOffZ -= 0.08F;
                pitchDeg -= 26.0F + shudder;
                yawDeg -= dirX * 14.0F;
                rollDeg += side * 12.0F;
            } else {
                float u = (chopProgress - 0.44F) / 0.56F;
                float s = u * u * (3.0F - 2.0F * u);
                chopOffY -= Mth.lerp(s, 0.07F, 0.0F);
                chopOffZ -= Mth.lerp(s, 0.08F, 0.0F);
                pitchDeg -= Mth.lerp(s, 26.0F, 0.0F);
                yawDeg -= Mth.lerp(s, dirX * 14.0F, 0.0F);
                rollDeg += side * Mth.lerp(s, 12.0F, 0.0F);
            }
        }

        Quaternionf rotation = new Quaternionf()
                .rotateY(yawDeg * Mth.DEG_TO_RAD)
                .rotateX(pitchDeg * Mth.DEG_TO_RAD)
                .rotateZ(rollDeg * Mth.DEG_TO_RAD);

        Vector3f idleHandle = new Vector3f(side * 0.56F, -0.52F + equipProcess * -0.6F + chopOffY, -0.72F + chopOffZ);
        float weaponScale = 1.0F;
        Vector3f handlePos = new Vector3f(idleHandle);
        Vector3f edgePos = new Vector3f(idleHandle);
        double worldDist = 1.6D;
        double fovScale = 1.0D;

        float effectiveReach = smoothReach;
        AbstractCarcassEntity carcass = isMainHand ? getActiveOrRetractingCarcass(mc) : null;
        boolean weaponActive = lastModeWasKnife || lastModeWasKnifeSkin || (cameraLocked && (knifeMode || knifeSkinMode));
        if (carcass != null && weaponActive && smoothReach > 0.002F) {
            CarcassSpecies species = carcass.getSpecies();
            Vec3 worldEdgeContact;
            if (knifeSkinMode || lastModeWasKnifeSkin) {
                Vec3 prepPos = computePrepTargetWorldPos(carcass, player, partialTick);
                Basis basis = computePlayerHorizontalBasis(player);
                boolean scrapePhase = peel >= 0.18F && peel < 0.52F;
                double scrapeBackForth = scrapePhase
                        ? Mth.sin(((peel - 0.18F) / 0.34F) * Mth.PI * 8.0F) * 0.048D
                        : Mth.sin(peel * Mth.PI * 5.0F) * 0.036D * Math.min(1.0F, peel);
                double sweepTravel = sweep * (scrapePhase ? 0.92D : 0.78D) + scrapeBackForth;
                double alongSeam = scrapePhase
                        ? (((peel - 0.18F) / 0.34F) - 0.5D) * 0.085D
                        : (peel - 0.5D) * 0.095D;
                double liftY = scrapePhase
                        ? 0.014D + 0.010D * ((peel - 0.18F) / 0.34F)
                        : 0.018D + 0.046D * Mth.clamp((peel - 0.45F) / 0.55F, 0.0F, 1.0F);
                worldEdgeContact = prepPos
                        .add(basis.right().scale(sweepTravel + side * 0.034D * snapFrac))
                        .add(basis.forward().scale(alongSeam))
                        .add(0.0D, liftY + 0.062D * snapFrac + breath * 0.0025D, 0.0D);
            } else if (lockedJoint != null) {
                Vec3 liveJoint = getLivePartWorldPos(carcass, lockedJoint, partialTick);
                Vec3 seamDir = lockedJoint.getWorldSeamDirection(carcass);
                float sawPhase = cut * Mth.PI * 6.0F;
                double sawTravel = KNIFE_SAW_SPRING.get(partialTick)
                        + Mth.sin(sawPhase) * 0.055D * Mth.clamp(species.massScale, 0.65F, 1.25F);
                double carveOval = 0.009D * Mth.sin(sawPhase * 2.0F) * cut;
                double vibY = Mth.cos(cut * Mth.PI * 16.0F) * 0.0030D * cut;
                worldEdgeContact = liveJoint
                        .add(seamDir.scale(sawTravel))
                        .add(0.0D, 0.042D - 0.100D * cut * Mth.clamp(species.massScale, 0.70F, 1.35F) + carveOval + vibY, 0.0D);
            } else {
                float ndcX = Mth.lerp(partialTick, prevCursorNdcX, cursorNdcX);
                float ndcY = Mth.lerp(partialTick, prevCursorNdcY, cursorNdcY);
                CursorRay ray = computeCursorRay(mc, ndcX, ndcY);
                PartSpec.RayHit liveHit = raycastLivePartOBB(carcass, ray.start(), ray.end(), partialTick);
                if (liveHit != null) {
                    worldEdgeContact = liveHit.hitPos().add(0.0D, 0.028D, 0.0D);
                } else if (cursorWorldHit.lengthSqr() > 1.0E-4D) {
                    worldEdgeContact = cursorWorldHit.add(0.0D, 0.032D, 0.0D);
                } else {
                    worldEdgeContact = projectRayToCarcassDepth(ray.start(), ray.end(), carcass);
                }
            }

            double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldEdgeContact);
            float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.92F);
            ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldEdgeContact, targetDepth);
            worldDist = proj.worldDist();
            fovScale = proj.fovScale();

            float reachScale = Mth.clamp(
                    (float) ((targetDepth / worldDist) * fovScale * profile.reachScaleFactor()),
                    profile.minScale(),
                    profile.maxScale()
            );
            weaponScale = Mth.lerp(smoothReach, 1.0F, reachScale);

            Vector3f clampedTargetEdge = new Vector3f(
                    Mth.clamp(proj.viewPos().x(), -0.62F, 0.62F),
                    Mth.clamp(proj.viewPos().y(), -0.50F, 0.44F),
                    proj.viewPos().z()
            );
            clampedTargetEdge.y += chopOffY;
            clampedTargetEdge.z += chopOffZ;

            Vector3f edgeLocal = new Vector3f(profile.edgeLocalUnpitched()).mul(weaponScale);
            Vector3f rotatedEdge = new Vector3f(edgeLocal).rotate(rotation);
            Vector3f reachHandle = new Vector3f(clampedTargetEdge).sub(rotatedEdge);

            handlePos.set(idleHandle).lerp(reachHandle, smoothReach);
            edgePos.set(clampedTargetEdge);
        } else if (isMainHand && chopProgress >= 0.0F && mc.level != null) {
            ClientKnifeAnimationState.ChopState chopState = ClientKnifeAnimationState.getChopState(player.getId());
            if (chopState != null
                    && mc.level.getEntity(chopState.carcassEntityId()) instanceof AbstractCarcassEntity chopCarcass
                    && !chopCarcass.isRemoved()) {
                PartSpec chopPart = chopCarcass.getSpecies().getPart(chopState.partOrdinal());
                Vec3 chopJoint = chopPart != null
                        ? getLivePartWorldPos(chopCarcass, chopPart, partialTick)
                        : chopCarcass.position().add(0.0D, chopCarcass.getSpecies().topSurfaceHeight * 0.5D, 0.0D);

                float chopReach;
                if (chopProgress < 0.18F) {
                    float u = chopProgress / 0.18F;
                    chopReach = u * u * (3.0F - 2.0F * u);
                } else if (chopProgress < 0.52F) {
                    chopReach = 1.0F;
                } else {
                    float u = (chopProgress - 0.52F) / 0.48F;
                    chopReach = 1.0F - (u * u * (3.0F - 2.0F * u));
                }

                double arcY;
                if (chopProgress < 0.18F) {
                    arcY = 0.13D * (chopProgress / 0.18F);
                } else if (chopProgress < 0.46F) {
                    float u = (chopProgress - 0.18F) / 0.28F;
                    arcY = Mth.lerp(u, 0.13D, -0.05D);
                } else {
                    float u = (chopProgress - 0.46F) / 0.54F;
                    arcY = Mth.lerp(u, -0.05D, 0.05D);
                }

                Vec3 chopTarget = chopJoint.add(0.0D, arcY, 0.0D);
                double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(chopTarget);
                float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.92F);
                ProjectedHandPoint proj = projectWorldPointToHandPass(mc, chopTarget, targetDepth);
                worldDist = proj.worldDist();
                fovScale = proj.fovScale();

                float reachScale = Mth.clamp(
                        (float) ((targetDepth / worldDist) * fovScale * profile.reachScaleFactor()),
                        profile.minScale(),
                        profile.maxScale()
                );
                weaponScale = Mth.lerp(chopReach, 1.0F, reachScale);

                Vector3f clampedTargetEdge = new Vector3f(
                        Mth.clamp(proj.viewPos().x(), -0.62F, 0.62F),
                        Mth.clamp(proj.viewPos().y(), -0.50F, 0.44F),
                        proj.viewPos().z()
                );
                clampedTargetEdge.y += chopOffY;
                clampedTargetEdge.z += chopOffZ;

                Vector3f edgeLocal = new Vector3f(profile.edgeLocalUnpitched()).mul(weaponScale);
                Vector3f rotatedEdge = new Vector3f(edgeLocal).rotate(rotation);
                Vector3f reachHandle = new Vector3f(clampedTargetEdge).sub(rotatedEdge);

                handlePos.set(idleHandle).lerp(reachHandle, chopReach);
                edgePos.set(clampedTargetEdge);
                effectiveReach = Math.max(effectiveReach, chopReach);
            }
        }

        return new KnifePose(handlePos, edgePos, rotation, weaponScale, effectiveReach, rollDeg, worldDist, fovScale, profile);
    }

    public static boolean applyKnifeHandRenderTransform(
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            float partialTick,
            float equipProcess
    ) {
        boolean isMainHand = (arm == player.getMainArm());
        Minecraft mc = Minecraft.getInstance();
        if (isMainHand && SableClientCompat.hasKnifePose(mc)) {
            Vec3 target = SableClientCompat.getKnifeTargetWorldPos();
            if (target != null) {
                KnifePose pose = computeExternalWeaponPose(
                        mc,
                        player,
                        arm,
                        partialTick,
                        equipProcess,
                        ButcheryWeapons.WeaponKind.BUTCHER_KNIFE,
                        target,
                        SableClientCompat.getKnifeReachBlend(partialTick),
                        SableClientCompat.getKnifeSawOffset(partialTick),
                        SableClientCompat.getKnifePitchOffsetDeg(),
                        SableClientCompat.getKnifeRollDeg(),
                        SableClientCompat.isKnifeSkinMode(),
                        SableClientCompat.getKnifeActionProgress(partialTick),
                        SableClientCompat.getKnifeSawSweep(),
                        SableClientCompat.getKnifeSeamDir(),
                        SableClientCompat.getSliceMotionScreenX(),
                        SableClientCompat.getSliceMotionScreenY(),
                        SableClientCompat.getSlicePressure()
                );
                poseStack.translate(pose.handlePos().x(), pose.handlePos().y(), pose.handlePos().z());
                poseStack.mulPose(pose.rotation());
                poseStack.scale(pose.knifeScale(), pose.knifeScale(), pose.knifeScale());
                return true;
            }
        }
        float chopProgress = ClientKnifeAnimationState.getChopProgress(player.getId(), isMainHand, partialTick);
        float blendReach = isMainHand ? Mth.lerp(partialTick, prevReachBlend, reachBlend) : 0.0F;
        float aimBlend = isMainHand ? Mth.lerp(partialTick, prevSmoothedBlend, smoothedBlend) : 0.0F;

        if (chopProgress < 0.0F && aimBlend < 0.02F && blendReach < 0.005F && (!isMainHand || bladeWipeTicks <= 0)) {
            return false;
        }

        KnifePose pose = computeWeaponPose(mc, player, arm, partialTick, equipProcess, ButcheryWeapons.WeaponKind.BUTCHER_KNIFE);
        poseStack.translate(pose.handlePos().x(), pose.handlePos().y(), pose.handlePos().z());
        poseStack.mulPose(pose.rotation());
        poseStack.scale(pose.knifeScale(), pose.knifeScale(), pose.knifeScale());
        return true;
    }

    public static void renderCustomWeaponAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProcess,
            ItemStack weaponStack,
            Vec3 targetWorldPos,
            float reachBlendIn,
            float sawOffsetIn,
            float pitchOffsetDeg,
            float rollDeg,
            boolean renderWeaponItem
    ) {
        renderCustomWeaponAtWorldTarget(
                poseStack, bufferSource, packedLight, partialTick, equipProcess, weaponStack,
                targetWorldPos, reachBlendIn, sawOffsetIn, pitchOffsetDeg, rollDeg, renderWeaponItem,
                false, 0.0F, 0.0F, null, 0.0F, 0.0F, 0.0F
        );
    }

    public static void renderCustomWeaponAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProcess,
            ItemStack weaponStack,
            Vec3 targetWorldPos,
            float reachBlendIn,
            float sawOffsetIn,
            float pitchOffsetDeg,
            float rollDeg,
            boolean renderWeaponItem,
            boolean isSkinMode,
            float actionProgress,
            float sawSweep,
            Vec3 seamWorldDir
    ) {
        renderCustomWeaponAtWorldTarget(
                poseStack, bufferSource, packedLight, partialTick, equipProcess, weaponStack,
                targetWorldPos, reachBlendIn, sawOffsetIn, pitchOffsetDeg, rollDeg, renderWeaponItem,
                isSkinMode, actionProgress, sawSweep, seamWorldDir, 0.0F, 0.0F, 0.0F
        );
    }

    public static void renderCustomWeaponAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProcess,
            ItemStack weaponStack,
            Vec3 targetWorldPos,
            float reachBlendIn,
            float sawOffsetIn,
            float pitchOffsetDeg,
            float rollDeg,
            boolean renderWeaponItem,
            boolean isSkinMode,
            float actionProgress,
            float sawSweep,
            Vec3 seamWorldDir,
            float sliceMotionX,
            float sliceMotionY,
            float slicePressure
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || targetWorldPos == null) {
            return;
        }
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        ButcheryWeapons.WeaponKind kind = ButcheryWeapons.classify(weaponStack);
        KnifePose pose = computeExternalWeaponPose(
                mc, player, mainArm, partialTick, equipProcess, kind,
                targetWorldPos, reachBlendIn, sawOffsetIn, pitchOffsetDeg, rollDeg,
                isSkinMode, actionProgress, sawSweep, seamWorldDir, sliceMotionX, sliceMotionY, slicePressure
        );

        if (renderWeaponItem && !weaponStack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(pose.handlePos().x(), pose.handlePos().y(), pose.handlePos().z());
            poseStack.mulPose(pose.rotation());
            poseStack.scale(pose.knifeScale(), pose.knifeScale(), pose.knifeScale());
            mc.getItemRenderer().renderStatic(
                    player,
                    weaponStack,
                    mainArm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    mainArm != HumanoidArm.RIGHT,
                    poseStack,
                    bufferSource,
                    player.level(),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    player.getId()
            );
            poseStack.popPose();
        }

        if (pose.smoothReachBlend() > 0.01F
                && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer) {
            renderWeaponGrippingArmFromPose(poseStack, bufferSource, packedLight, playerRenderer, player, mainArm, side, pose);
        }
    }

    private static KnifePose computeExternalWeaponPose(
            Minecraft mc,
            LocalPlayer player,
            HumanoidArm arm,
            float partialTick,
            float equipProcess,
            ButcheryWeapons.WeaponKind kind,
            Vec3 targetWorldPos,
            float reachBlendIn,
            float sawOffsetIn,
            float pitchOffsetDeg,
            float rollDegIn,
            boolean isSkinMode,
            float actionProgress,
            float sawSweep,
            Vec3 seamWorldDir,
            float sliceMotionX,
            float sliceMotionY,
            float slicePressure
    ) {
        float side = (arm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        WeaponRenderProfile profile = getProfileForWeapon(kind, side);
        float smoothReach = Mth.clamp(reachBlendIn, 0.0F, 1.0F);
        smoothReach = smoothReach * smoothReach * (3.0F - 2.0F * smoothReach);
        float act = Mth.clamp(actionProgress, 0.0F, 1.0F);
        float breath = Mth.sin((player.tickCount + partialTick) * 0.14F);

        Vector3f idleHandle = switch (kind) {
            case AXE -> new Vector3f(side * 0.56F, -0.52F - equipProcess * 0.6F, -0.72F);
            case TRIDENT -> new Vector3f(side * 0.54F, -0.50F - equipProcess * 0.6F, -0.72F);
            case SWORD, OTHER_SHARP -> new Vector3f(side * 0.56F, -0.52F - equipProcess * 0.6F, -0.72F);
            default -> new Vector3f(side * 0.42F, -0.56F - equipProcess * 0.48F, -0.70F);
        };

        Quaternionf idleRot = switch (kind) {
            case AXE -> new Quaternionf()
                    .rotateY(side * -14.0F * Mth.DEG_TO_RAD)
                    .rotateX(-12.0F * Mth.DEG_TO_RAD)
                    .rotateZ(side * 10.0F * Mth.DEG_TO_RAD);
            case TRIDENT -> new Quaternionf()
                    .rotateY(side * -18.0F * Mth.DEG_TO_RAD)
                    .rotateX(-16.0F * Mth.DEG_TO_RAD);
            case SWORD, OTHER_SHARP -> new Quaternionf()
                    .rotateY(side * -10.0F * Mth.DEG_TO_RAD)
                    .rotateX(-8.0F * Mth.DEG_TO_RAD)
                    .rotateZ(side * 8.0F * Mth.DEG_TO_RAD);
            default -> new Quaternionf()
                    .rotateY(side * 6.0F * Mth.DEG_TO_RAD)
                    .rotateX(6.0F * Mth.DEG_TO_RAD);
        };

        float yawDeg = breath * 0.45F * smoothReach;
        float pitchDeg = -smoothReach * 14.0F
                - (isSkinMode ? 0.0F : act * 10.0F)
                + profile.baseReachPitchDeg() * smoothReach
                + pitchOffsetDeg * smoothReach
                + breath * 0.55F * smoothReach;
        float rollDeg = rollDegIn * smoothReach;

        Basis basis = computePlayerHorizontalBasis(player);
        Vec3 worldEdgeContact = targetWorldPos;
        if (isSkinMode) {
            if (act < 0.18F) {
                float inc = Mth.clamp(act / 0.18F, 0.0F, 1.0F);
                yawDeg += -side * 12.0F * smoothReach;
                pitchDeg += (-16.0F * inc) * smoothReach;
                rollDeg += side * (28.0F + 18.0F * inc) * smoothReach;
            } else if (act < 0.52F) {
                float scrapeFrac = Mth.clamp((act - 0.18F) / 0.34F, 0.0F, 1.0F);
                float scrapeOsc = Mth.sin(scrapeFrac * Mth.PI * 8.0F);
                yawDeg += (-side * 16.0F + sawSweep * 14.0F + 11.0F * scrapeOsc) * smoothReach;
                pitchDeg += (5.0F + 3.0F * scrapeOsc) * smoothReach;
                rollDeg += side * (74.0F + 8.0F * scrapeOsc) * smoothReach;
            } else {
                float under = Mth.clamp((act - 0.52F) / 0.36F, 0.0F, 1.0F);
                float skinOsc = Mth.sin(act * Mth.PI * 5.0F) * under;
                float tensionVib = (act > 0.84F) ? Mth.sin((player.tickCount + partialTick) * 3.1F) * 2.2F : 0.0F;
                yawDeg += (-side * (26.0F - 18.0F * under) + sawSweep * 19.0F + 7.5F * skinOsc) * smoothReach;
                pitchDeg += (15.0F + 9.0F * under + tensionVib) * smoothReach;
                rollDeg += side * (62.0F + 16.0F * sawSweep) * smoothReach;
            }
            boolean scrapePhase = act >= 0.18F && act < 0.52F;
            double scrapeBackForth = scrapePhase
                    ? Mth.sin(((act - 0.18F) / 0.34F) * Mth.PI * 8.0F) * 0.045D
                    : Mth.sin(act * Mth.PI * 5.0F) * 0.032D * Math.min(1.0F, act);
            double liftY = scrapePhase
                    ? 0.014D + 0.010D * ((act - 0.18F) / 0.34F)
                    : 0.018D + 0.042D * Mth.clamp((act - 0.45F) / 0.55F, 0.0F, 1.0F);
            worldEdgeContact = targetWorldPos
                    .add(basis.right().scale(sawSweep * 0.045D + scrapeBackForth))
                    .add(0.0D, liftY + breath * 0.0025D, 0.0D);
        } else {
            float press = Mth.clamp(slicePressure, 0.0F, 1.0F);
            // Mirror player's live screen slice motion directly into blade angle & pressure
            yawDeg += (-side * 10.0F - sliceMotionX * 26.0F) * smoothReach;
            pitchDeg += (-10.0F * press - sliceMotionY * 18.0F) * smoothReach;
            rollDeg += (side * 16.0F + sliceMotionX * 32.0F - sliceMotionY * 10.0F) * smoothReach;
            if (act > 0.01F || press > 0.05F) {
                float sawCadence = Mth.sin(act * Mth.PI * 5.0F);
                float boneShudder = (act > 0.70F && act < 0.96F)
                        ? Mth.sin((player.tickCount + partialTick) * 3.8F) * (2.6F + 2.0F * press)
                        : Mth.sin((player.tickCount + partialTick) * 2.6F) * 1.0F * press;
                pitchDeg += (sawCadence * 7.0F + boneShudder) * smoothReach;
                rollDeg += side * (sawCadence * 5.8F) * smoothReach;

                Vec3 seam = (seamWorldDir != null && seamWorldDir.lengthSqr() > 1.0E-4D)
                        ? seamWorldDir.normalize()
                        : basis.right();
                Vec3 fwd = basis.forward();
                double sawTravel = sawOffsetIn * 1.45D + sliceMotionX * 0.095D;
                double fwdSlash = -sliceMotionY * 0.085D;
                double biteDepth = -0.025D - 0.115D * press - 0.095D * act;
                double vibY = Mth.cos(act * Mth.PI * 16.0F) * 0.0035D * (act + press);
                worldEdgeContact = targetWorldPos
                        .add(seam.scale(sawTravel))
                        .add(fwd.scale(fwdSlash))
                        .add(0.0D, biteDepth + vibY, 0.0D);
            } else {
                worldEdgeContact = targetWorldPos.add(0.0D, 0.010D, 0.0D);
            }
        }

        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldEdgeContact);
        float targetDepth = Mth.clamp((float) (rawDist * 0.42D), 0.52F, 0.74F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldEdgeContact, targetDepth);
        double worldDist = proj.worldDist();
        double fovScale = proj.fovScale();

        float reachScale = Mth.clamp(
                (float) ((targetDepth / worldDist) * fovScale * profile.reachScaleFactor() * 1.12D),
                profile.minScale(),
                profile.maxScale() * 1.15F
        );
        float weaponScale = Mth.lerp(smoothReach, 1.0F, reachScale);

        Quaternionf reachRot = new Quaternionf()
                .rotateY(yawDeg * Mth.DEG_TO_RAD)
                .rotateX(pitchDeg * Mth.DEG_TO_RAD)
                .rotateZ(rollDeg * Mth.DEG_TO_RAD);
        Quaternionf rotation = new Quaternionf(idleRot).slerp(reachRot, smoothReach);

        Vector3f clampedTargetEdge = new Vector3f(
                Mth.clamp(proj.viewPos().x(), -0.62F, 0.62F),
                Mth.clamp(proj.viewPos().y(), -0.50F, 0.44F),
                proj.viewPos().z()
        );
        Vector3f edgeLocal = new Vector3f(profile.edgeLocalUnpitched()).mul(weaponScale);
        Vector3f rotatedEdge = new Vector3f(edgeLocal).rotate(rotation);
        Vector3f reachHandle = new Vector3f(clampedTargetEdge).sub(rotatedEdge);
        Vector3f handlePos = new Vector3f(idleHandle).lerp(reachHandle, smoothReach);

        return new KnifePose(handlePos, clampedTargetEdge, rotation, weaponScale, smoothReach, rollDeg, worldDist, fovScale, profile);
    }

    public static boolean shouldRenderKnifeGrippingArm(Minecraft mc) {
        return mc != null
                && mc.player != null
                && mc.player.getMainHandItem().getItem() instanceof ButcherKnifeItem
                && (bladeWipeTicks > 0
                || (cameraLocked && (knifeMode || knifeSkinMode))
                || (!cameraLocked && (lastModeWasKnife || lastModeWasKnifeSkin) && reachBlend > 0.01F)
                || (ClientKnifeAnimationState.getChopProgress(mc.player.getId(), true, 0.0F) >= 0.0F));
    }

    public static boolean shouldRenderCustomSharpWeapon(Minecraft mc) {
        if (mc == null || mc.player == null
                || !ButcheryWeapons.isVanillaOrModdedSharpWeapon(mc.player.getMainHandItem())) {
            return false;
        }
        return (cameraLocked && (knifeMode || knifeSkinMode))
                || (!cameraLocked && (lastModeWasKnife || lastModeWasKnifeSkin) && reachBlend > 0.01F)
                || ((hoveredPart != null || hoveredPrepZone != null) && smoothedBlend > 0.02F)
                || (ClientKnifeAnimationState.getChopProgress(mc.player.getId(), true, 0.0F) >= 0.0F);
    }

    public static void renderCustomSharpWeaponHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProcess,
            ItemStack weaponStack
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        ButcheryWeapons.WeaponKind kind = ButcheryWeapons.classify(weaponStack);
        KnifePose pose = computeWeaponPose(mc, player, mainArm, partialTick, equipProcess, kind);

        poseStack.pushPose();
        poseStack.translate(pose.handlePos().x(), pose.handlePos().y(), pose.handlePos().z());
        poseStack.mulPose(pose.rotation());
        poseStack.scale(pose.knifeScale(), pose.knifeScale(), pose.knifeScale());
        mc.getItemRenderer().renderStatic(
                player,
                weaponStack,
                mainArm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                mainArm != HumanoidArm.RIGHT,
                poseStack,
                bufferSource,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        poseStack.popPose();

        if (pose.smoothReachBlend() > 0.01F
                && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer) {
            renderWeaponGrippingArmFromPose(poseStack, bufferSource, packedLight, playerRenderer, player, mainArm, side, pose);
        }
    }

    public static void renderKnifeGrippingArm(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProcess
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        KnifePose pose = computeWeaponPose(mc, player, mainArm, partialTick, equipProcess, ButcheryWeapons.WeaponKind.BUTCHER_KNIFE);
        renderWeaponGrippingArmFromPose(poseStack, bufferSource, packedLight, playerRenderer, player, mainArm, side, pose);
    }

    private static void renderWeaponGrippingArmFromPose(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            PlayerRenderer playerRenderer,
            LocalPlayer player,
            HumanoidArm mainArm,
            float side,
            KnifePose pose
    ) {
        float s = pose.knifeScale();
        Vector3f gripTarget = new Vector3f(pose.profile().gripLocalUnpitched())
                .mul(s)
                .rotate(pose.rotation())
                .add(pose.handlePos());
        Vector3f hiddenAnchor = new Vector3f(side * 0.72F, -0.68F, -0.40F);
        Vector3f armTarget = new Vector3f(hiddenAnchor).lerp(gripTarget, pose.smoothReachBlend());

        float armWidthScale = Mth.clamp(
                (float) ((Math.abs(armTarget.z()) / pose.worldDist()) * pose.fovScale() * 0.76D),
                0.28F,
                0.40F
        );

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                armTarget,
                armWidthScale,
                side * 28.0F + pose.rollDeg() * 0.5F,
                -10.0F,
                false
        );
    }

    public static boolean shouldRenderCustomEmptyHand(Minecraft mc) {
        if (mc == null || mc.player == null || !mc.player.getMainHandItem().isEmpty()) {
            return false;
        }
        return (cameraLocked && !knifeMode && !shearsMode && !turnMode)
                || (!cameraLocked && !lastModeWasKnife && !lastModeWasShears && !lastModeWasTurn && reachBlend > 0.01F);
    }

    public static boolean shouldRenderCustomShears(Minecraft mc) {
        if (mc == null || mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof ShearsItem)) {
            return false;
        }
        return (cameraLocked && shearsMode) || (!cameraLocked && lastModeWasShears && reachBlend > 0.01F);
    }

    public static void renderCustomShearsHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            ItemStack shearsStack
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        float rawBlend = Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float snip = Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F);
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        Vector3f idleShears = new Vector3f(side * 0.44F, -0.40F, -0.62F);
        Vector3f reachTarget = new Vector3f(side * 0.06F, -0.22F, -0.78F);
        double worldDist = 1.6D;
        double fovScale = 1.0D;

        AbstractCarcassEntity carcass = getActiveOrRetractingCarcass(mc);
        if (carcass != null && (shearsMode || lastModeWasShears)) {
            Vec3 worldTarget = computePrepTargetWorldPos(carcass, player, partialTick);
            if (snip > 0.05F) {
                double snipOsc = Mth.sin(snip * Mth.PI * 6.0F) * 0.025D;
                worldTarget = worldTarget.add(0.0D, snipOsc * 0.35D, 0.0D);
            }
            double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldTarget);
            float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
            ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldTarget, targetDepth);
            worldDist = proj.worldDist();
            fovScale = proj.fovScale();
            reachTarget.set(
                    Mth.clamp(proj.viewPos().x(), -0.48F, 0.48F),
                    Mth.clamp(proj.viewPos().y(), -0.42F, 0.38F),
                    proj.viewPos().z()
            );
        }

        Vector3f shearsPos = new Vector3f(idleShears).lerp(reachTarget, blend);
        float snipRoll = Mth.sin(snip * Mth.PI * 6.0F) * 18.0F * snip;
        float itemScale = Mth.clamp((float) ((Math.abs(shearsPos.z()) / worldDist) * fovScale * 0.95D), 0.44F, 0.68F);

        poseStack.pushPose();
        poseStack.translate(shearsPos.x(), shearsPos.y(), shearsPos.z());
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -18.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-32.0F - snip * 12.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * (-24.0F + snipRoll)));
        poseStack.scale(itemScale, itemScale, itemScale);
        mc.getItemRenderer().renderStatic(
                player,
                shearsStack,
                mainArm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                mainArm != HumanoidArm.RIGHT,
                poseStack,
                bufferSource,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        poseStack.popPose();

        // Render gripping arm behind the shears handle
        Vector3f wristPos = new Vector3f(shearsPos.x() + side * 0.05F * blend, shearsPos.y() - 0.04F * blend, shearsPos.z() + 0.08F);
        float armScale = Mth.clamp((float) ((Math.abs(wristPos.z()) / worldDist) * fovScale * 0.76D), 0.28F, 0.40F);
        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                wristPos,
                Mth.lerp(blend, 0.48F, armScale),
                side * 28.0F + snipRoll * 0.35F,
                -14.0F,
                false
        );
    }

    /**
     * Triggers the first-person arm roll-over gesture synchronized with the server-side carcass turn animation.
     */
    public static void triggerBodyTurn(
            int playerEntityId,
            int carcassEntityId,
            float axisLocalX,
            float axisLocalZ,
            boolean isPredicted
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.getId() != playerEntityId || mc.level == null) {
            return;
        }
        boolean fromDrag = isPredicted || (turnMode || lastModeWasTurn);
        if (!isPredicted && turnCarcassId == carcassEntityId && turnTick > 0) {
            return;
        }
        if (cameraLocked) {
            unlockCamera(mc);
        }
        turnCarcassId = carcassEntityId;
        turnTick = fromDrag ? 3 : 0;
        prevTurnTick = turnTick;
        if (fromDrag) {
            turnAnimPushRight = turnPushRightSign;
            turnAnimPushFwd = turnPushFwdSign;
        } else if (mc.level.getEntity(carcassEntityId) instanceof AbstractCarcassEntity carcass) {
            Vector3f axisWorld = new Vector3f(axisLocalX, 0.0F, axisLocalZ)
                    .rotateY((180.0F - carcass.getYRot()) * Mth.DEG_TO_RAD);
            Basis basis = computePlayerHorizontalBasis(mc.player);
            float rightProj = (float) (axisWorld.x() * basis.forward().x + axisWorld.z() * basis.forward().z);
            float fwdProj = (float) (-(axisWorld.x() * basis.right().x + axisWorld.z() * basis.right().z));
            if (Math.abs(rightProj) >= Math.abs(fwdProj)) {
                turnAnimPushRight = rightProj >= 0.0F ? 1.0F : -1.0F;
                turnAnimPushFwd = 0.0F;
            } else {
                turnAnimPushRight = 0.0F;
                turnAnimPushFwd = fwdProj >= 0.0F ? 1.0F : -1.0F;
            }
        } else {
            turnAnimPushRight = 1.0F;
            turnAnimPushFwd = 0.0F;
        }
    }

    public static boolean shouldRenderCustomTurnHand(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null || !mc.player.getMainHandItem().isEmpty()) {
            return false;
        }
        if (turnCarcassId >= 0
                && mc.level.getEntity(turnCarcassId) instanceof AbstractCarcassEntity active && !active.isRemoved()) {
            return true;
        }
        return (cameraLocked && turnMode) || (!cameraLocked && lastModeWasTurn && reachBlend > 0.01F);
    }

    /**
     * Renders the player's actual first-person 3D hand bracing, heaving during mouse-drag,
     * and rolling the carcass onto its opposite flank.
     */
    public static void renderCustomTurnHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }
        AbstractCarcassEntity carcass = (turnCarcassId >= 0
                && mc.level.getEntity(turnCarcassId) instanceof AbstractCarcassEntity c && !c.isRemoved())
                ? c
                : getActiveOrRetractingCarcass(mc);
        if (carcass == null || carcass.isRemoved()) {
            return;
        }

        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        float blend;
        float pushFrac;
        float arcLift;
        float activePushRight;
        float activePushFwd;

        if (turnCarcassId >= 0) {
            float t = Mth.clamp(Mth.lerp(partialTick, prevTurnTick, turnTick) / (float) TURN_HAND_DURATION_TICKS, 0.0F, 1.0F);
            activePushRight = turnAnimPushRight;
            activePushFwd = turnAnimPushFwd;
            if (t < 0.22F) {
                float u = t / 0.22F;
                blend = u * u * (3.0F - 2.0F * u);
                pushFrac = 0.0F;
                arcLift = 0.0F;
            } else if (t < 0.68F) {
                float u = (t - 0.22F) / 0.46F;
                blend = 1.0F;
                pushFrac = u * u * (3.0F - 2.0F * u);
                arcLift = Mth.sin(u * Mth.PI);
            } else {
                float u = (t - 0.68F) / 0.32F;
                float smooth = u * u * (3.0F - 2.0F * u);
                blend = 1.0F - smooth;
                pushFrac = 1.0F;
                arcLift = 0.0F;
            }
        } else {
            float rawBlend = Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F);
            blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
            float heave = Mth.clamp(Mth.lerp(partialTick, prevTurnDragProgress, turnDragProgress), 0.0F, 1.0F);
            pushFrac = heave * 0.42F;
            arcLift = heave * 0.72F;
            activePushRight = turnPushRightSign;
            activePushFwd = turnPushFwdSign;
        }

        float scale = carcass.getVisualTotalScale();
        Basis basis = computePlayerHorizontalBasis(player);
        LiveBonePose bodyPose = getLiveBonePose(carcass.getId(), "body");
        Vec3 bodyWorldCenter = bodyPose != null
                ? carcass.position().add(transformPos(bodyPose.localToEntity(), new Vec3(0.0D, 0.0D, 0.0D)))
                : carcass.position().add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.52D * scale, 0.0D);
        Vec3 flankCenter;
        float rollTwist;
        float wristPitch;
        if (Math.abs(activePushRight) >= Math.abs(activePushFwd)) {
            float pushOffset = (-0.28F + 0.56F * pushFrac) * activePushRight * scale;
            flankCenter = bodyWorldCenter
                    .add(0.0D, (0.08D + 0.14D * arcLift) * scale, 0.0D)
                    .add(basis.right().scale(pushOffset))
                    .add(basis.forward().scale(0.14D * scale));
            rollTwist = side * (30.0F - 46.0F * pushFrac * activePushRight) * blend;
            wristPitch = (-14.0F + 22.0F * arcLift) * blend;
        } else {
            float pushFwdOffset = (-0.26F + 0.52F * pushFrac) * activePushFwd * scale;
            flankCenter = bodyWorldCenter
                    .add(0.0D, (0.09D + 0.15D * arcLift) * scale, 0.0D)
                    .add(basis.right().scale(side * 0.20F * scale))
                    .add(basis.forward().scale(pushFwdOffset));
            rollTwist = side * 22.0F * blend;
            wristPitch = (-18.0F + 26.0F * arcLift * activePushFwd) * blend;
        }

        Vector3f idlePalm = new Vector3f(side * 0.52F, -0.46F, -0.56F);
        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(flankCenter);
        float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, flankCenter, targetDepth);
        Vector3f reachTarget = new Vector3f(
                Mth.clamp(proj.viewPos().x(), -0.54F, 0.54F),
                Mth.clamp(proj.viewPos().y(), -0.46F, 0.38F),
                proj.viewPos().z()
        );
        float targetScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.78D), 0.28F, 0.40F);

        Vector3f handPos = new Vector3f(idlePalm).lerp(reachTarget, blend);
        float widthScale = Mth.lerp(blend, 0.48F, targetScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                handPos,
                widthScale,
                rollTwist,
                wristPitch,
                false
        );
    }

    /**
     * Explicitly renders the player's first-person 3D right arm via {@code PlayerRenderer#renderRightHand}
     * at normal world-matched proportions reaching onto the targeted prep zone on the ground carcass.
     */
    public static void renderCustomPluckingHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        float rawBlend = Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float pull = Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F);
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        Vector3f idleFist = new Vector3f(side * 0.40F, -0.38F, -0.58F);
        Vector3f reachTarget = new Vector3f(side * 0.08F, -0.22F + pull * 0.08F, -0.78F);
        float armWidthScale = 0.48F;

        AbstractCarcassEntity carcass = getActiveOrRetractingCarcass(mc);
        if (carcass != null && (!knifeMode && !lastModeWasKnife && !shearsMode && !lastModeWasShears)) {
            Vec3 worldFingertip = computePrepTargetWorldPos(carcass, player, partialTick);
            if (pull > 0.15F) {
                float time = (player.tickCount + partialTick) * 1.4F;
                worldFingertip = worldFingertip.add(
                        Mth.sin(time * 2.1F) * 0.004D * pull,
                        Mth.cos(time * 1.7F) * 0.003D * pull,
                        0.0D
                );
            }

            double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldFingertip);
            float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
            ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldFingertip, targetDepth);
            reachTarget.set(
                    Mth.clamp(proj.viewPos().x() + side * 0.035F, -0.54F, 0.54F),
                    Mth.clamp(proj.viewPos().y() - 0.025F, -0.46F, 0.36F),
                    proj.viewPos().z()
            );
            armWidthScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.78D), 0.28F, 0.40F);
        }

        Vector3f fistPos = new Vector3f(idleFist).lerp(reachTarget, blend);
        float normalScale = Mth.lerp(blend, 0.48F, armWidthScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                fistPos,
                normalScale,
                side * (34.0F + 12.0F * pull),
                -10.0F * pull,
                true
        );
    }

    public static void renderBareHandPrepAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            Vec3 worldTarget,
            float reachBlendIn,
            float pullProgress
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || worldTarget == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }
        float rawBlend = Mth.clamp(reachBlendIn, 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float pull = Mth.clamp(pullProgress, 0.0F, 1.0F);
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        Vec3 worldFingertip = worldTarget.add(0.0D, 0.025D, 0.0D);
        if (pull > 0.15F) {
            float time = (player.tickCount + partialTick) * 1.4F;
            worldFingertip = worldFingertip.add(
                    Mth.sin(time * 2.1F) * 0.004D * pull,
                    Mth.cos(time * 1.7F) * 0.003D * pull,
                    0.0D
            );
        }

        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldFingertip);
        float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldFingertip, targetDepth);
        Vector3f idleFist = new Vector3f(side * 0.40F, -0.38F, -0.58F);
        Vector3f reachTarget = new Vector3f(
                Mth.clamp(proj.viewPos().x() + side * 0.035F, -0.54F, 0.54F),
                Mth.clamp(proj.viewPos().y() - 0.025F, -0.46F, 0.36F),
                proj.viewPos().z()
        );
        float armWidthScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.78D), 0.28F, 0.40F);
        Vector3f fistPos = new Vector3f(idleFist).lerp(reachTarget, blend);
        float normalScale = Mth.lerp(blend, 0.48F, armWidthScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                fistPos,
                normalScale,
                side * (34.0F + 12.0F * pull),
                -10.0F * pull,
                true
        );
    }

    public static void renderMainTurnHandAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            Vec3 bodyWorldCenter,
            float scale,
            float reachBlendIn,
            float dragProgress,
            float activePushRight,
            float activePushFwd
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || bodyWorldCenter == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }
        HumanoidArm mainArm = player.getMainArm();
        float side = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        float rawBlend = Mth.clamp(reachBlendIn, 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float heave = Mth.clamp(dragProgress, 0.0F, 1.0F);
        float pushFrac = heave * 0.42F;
        float arcLift = heave * 0.72F;

        Basis basis = computePlayerHorizontalBasis(player);
        Vec3 flankCenter;
        float rollTwist;
        float wristPitch;
        if (Math.abs(activePushRight) >= Math.abs(activePushFwd)) {
            float pushOffset = (-0.28F + 0.56F * pushFrac) * activePushRight * scale;
            flankCenter = bodyWorldCenter
                    .add(0.0D, (0.08D + 0.14D * arcLift) * scale, 0.0D)
                    .add(basis.right().scale(pushOffset))
                    .add(basis.forward().scale(0.14D * scale));
            rollTwist = side * (30.0F - 46.0F * pushFrac * activePushRight) * blend;
            wristPitch = (-14.0F + 22.0F * arcLift) * blend;
        } else {
            float pushFwdOffset = (-0.26F + 0.52F * pushFrac) * activePushFwd * scale;
            flankCenter = bodyWorldCenter
                    .add(0.0D, (0.09D + 0.15D * arcLift) * scale, 0.0D)
                    .add(basis.right().scale(side * 0.20F * scale))
                    .add(basis.forward().scale(pushFwdOffset));
            rollTwist = side * 22.0F * blend;
            wristPitch = (-18.0F + 26.0F * arcLift * activePushFwd) * blend;
        }

        Vector3f idlePalm = new Vector3f(side * 0.52F, -0.46F, -0.56F);
        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(flankCenter);
        float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, flankCenter, targetDepth);
        Vector3f reachTarget = new Vector3f(
                Mth.clamp(proj.viewPos().x(), -0.54F, 0.54F),
                Mth.clamp(proj.viewPos().y(), -0.46F, 0.38F),
                proj.viewPos().z()
        );
        float targetScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.78D), 0.28F, 0.40F);

        Vector3f handPos = new Vector3f(idlePalm).lerp(reachTarget, blend);
        float widthScale = Mth.lerp(blend, 0.48F, targetScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                mainArm,
                handPos,
                widthScale,
                rollTwist,
                wristPitch,
                false
        );
    }

    private static Vec3 computePrepTargetWorldPos(AbstractCarcassEntity carcass, LocalPlayer player, float partialTick) {
        if (lockedPrepZone != null) {
            return getLivePrepWorldPos(carcass, lockedPrepZone, partialTick).add(0.0D, 0.025D, 0.0D);
        }
        Minecraft mc = Minecraft.getInstance();
        float ndcX = Mth.lerp(partialTick, prevCursorNdcX, cursorNdcX);
        float ndcY = Mth.lerp(partialTick, prevCursorNdcY, cursorNdcY);
        CursorRay ray = computeCursorRay(mc, ndcX, ndcY);
        PrepZoneSpec.RayHit liveHit = raycastLivePrepOBB(carcass, ray.start(), ray.end(), partialTick);
        if (liveHit != null) {
            return liveHit.hitPos().add(0.0D, 0.032D, 0.0D);
        }
        if (cursorWorldHit.lengthSqr() > 1.0E-4D) {
            return cursorWorldHit.add(0.0D, 0.040D, 0.0D);
        }
        return projectRayToCarcassDepth(ray.start(), ray.end(), carcass);
    }

    private static void renderFirstPersonArmToPoint(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            PlayerRenderer playerRenderer,
            LocalPlayer player,
            HumanoidArm arm,
            Vector3f targetPos,
            float armWidthScale,
            float twistDeg,
            float wristPitchDeg,
            boolean renderSpecks
    ) {
        float side = (arm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        float armCenterX = slim ? 0.34375F : 0.375F;
        float armTipY = 0.745F;

        Vector3f shoulderPos = new Vector3f(
                side * (0.78F + targetPos.x() * 0.14F),
                -0.70F + targetPos.y() * 0.12F,
                -0.08F
        );
        Vector3f armDir = new Vector3f(targetPos).sub(shoulderPos);
        if (armDir.lengthSquared() < 1.0E-4F) {
            armDir.set(-side * 0.2F, 0.2F, -0.95F);
        }
        armDir.normalize();

        float tanHalfHandFov = (float) Math.tan(Math.toRadians(lastHandFovDeg * 0.5D));
        float denom = armDir.y() - armDir.z() * tanHalfHandFov;
        float neededArmMeters = 0.75F * armWidthScale * 1.25F;
        if (denom > 0.08F) {
            float numer = targetPos.y() - targetPos.z() * tanHalfHandFov + 0.045F;
            if (numer > neededArmMeters * denom) {
                neededArmMeters = numer / denom;
            }
        }
        float armLengthScale = Mth.clamp(neededArmMeters / 0.75F, armWidthScale * 1.15F, armWidthScale * 2.15F);

        Quaternionf armOrient = new Quaternionf().rotateTo(new Vector3f(0.0F, 1.0F, 0.0F), armDir);

        poseStack.pushPose();
        poseStack.translate(targetPos.x(), targetPos.y(), targetPos.z());
        poseStack.mulPose(armOrient);
        poseStack.mulPose(Axis.YP.rotationDegrees(twistDeg));
        if (Math.abs(wristPitchDeg) > 0.01F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(wristPitchDeg * 0.45F));
        }
        poseStack.scale(armWidthScale, armLengthScale, armWidthScale);
        poseStack.translate(side * armCenterX, -armTipY, 0.0F);

        if (arm == HumanoidArm.RIGHT) {
            playerRenderer.renderRightHand(poseStack, bufferSource, packedLight, player);
        } else {
            playerRenderer.renderLeftHand(poseStack, bufferSource, packedLight, player);
        }

        if (renderSpecks && handFeatherSpecks > 0) {
            renderHandFeatherSpecksOnModelArm(poseStack, bufferSource, packedLight, armCenterX * side, armTipY, handFeatherSpecks);
        }

        poseStack.popPose();
    }

    public static boolean shouldHideVanillaOffHand(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) {
            return false;
        }
        return bladeWipeTicks > 0
                || shouldRenderCustomTurnHand(mc)
                || shouldRenderCustomEmptyHand(mc)
                || shouldRenderCustomShears(mc)
                || shouldRenderKnifeGrippingArm(mc)
                || shouldRenderCustomSharpWeapon(mc)
                || (reachBlend > 0.01F && (cameraLocked || lastLockedCarcassId >= 0));
    }

    public static void renderCinematicOffHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        HumanoidArm mainArm = player.getMainArm();
        HumanoidArm offArm = mainArm.getOpposite();
        float mainSide = (mainArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        float offSide = -mainSide;

        if (bladeWipeTicks > 0) {
            float wt = 1.0F - Mth.clamp(Mth.lerp(partialTick, prevBladeWipeTicks, bladeWipeTicks) / (float) BLADE_WIPE_DURATION_TICKS, 0.0F, 1.0F);
            float env = Mth.sin(wt * Mth.PI);
            Vector3f wipeArmTarget = new Vector3f(offSide * (0.28F - 0.18F * env), -0.38F + 0.08F * env, -0.58F);
            renderFirstPersonArmToPoint(
                    poseStack, bufferSource, packedLight, playerRenderer, player, offArm,
                    wipeArmTarget, 0.56F, offSide * 54.0F * env, -18.0F * env, false
            );
            return;
        }

        AbstractCarcassEntity carcass = getCinematicCarcass(mc);
        if (carcass == null || carcass.isRemoved()) {
            return;
        }

        Basis basis = computePlayerHorizontalBasis(player);
        float scale = carcass.getVisualTotalScale();

        float rawBlend = Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float twistDeg = offSide * 26.0F;
        float wristPitchDeg = -10.0F;
        Vec3 worldGripTarget;

        if (isCinematicTurnActive()) {
            float pushFrac;
            float arcLift;
            float activePushRight;
            float activePushFwd;
            if (turnCarcassId >= 0) {
                float t = Mth.clamp(Mth.lerp(partialTick, prevTurnTick, turnTick) / (float) TURN_HAND_DURATION_TICKS, 0.0F, 1.0F);
                activePushRight = turnAnimPushRight;
                activePushFwd = turnAnimPushFwd;
                if (t < 0.22F) {
                    float u = t / 0.22F;
                    blend = u * u * (3.0F - 2.0F * u);
                    pushFrac = 0.0F;
                    arcLift = 0.0F;
                } else if (t < 0.68F) {
                    float u = (t - 0.22F) / 0.46F;
                    blend = 1.0F;
                    pushFrac = u * u * (3.0F - 2.0F * u);
                    arcLift = Mth.sin(u * Mth.PI);
                } else {
                    float u = (t - 0.68F) / 0.32F;
                    float smooth = u * u * (3.0F - 2.0F * u);
                    blend = 1.0F - smooth;
                    pushFrac = 1.0F;
                    arcLift = 0.0F;
                }
            } else {
                float heave = Mth.clamp(Mth.lerp(partialTick, prevTurnDragProgress, turnDragProgress), 0.0F, 1.0F);
                pushFrac = heave * 0.42F;
                arcLift = heave * 0.72F;
                activePushRight = turnPushRightSign;
                activePushFwd = turnPushFwdSign;
            }
            LiveBonePose bodyPose = getLiveBonePose(carcass.getId(), "body");
            Vec3 bodyWorldCenter = bodyPose != null
                    ? carcass.position().add(transformPos(bodyPose.localToEntity(), new Vec3(0.0D, 0.0D, 0.0D)))
                    : carcass.position().add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.52D * scale, 0.0D);
            if (Math.abs(activePushRight) >= Math.abs(activePushFwd)) {
                float pushOffset = (-0.28F + 0.56F * pushFrac) * activePushRight * scale;
                worldGripTarget = bodyWorldCenter
                        .add(0.0D, (0.06D + 0.13D * arcLift) * scale, 0.0D)
                        .add(basis.right().scale(pushOffset))
                        .add(basis.forward().scale(-0.14D * scale));
                twistDeg = offSide * (28.0F - 44.0F * pushFrac * activePushRight) * blend;
                wristPitchDeg = (-12.0F + 20.0F * arcLift) * blend;
            } else {
                float pushFwdOffset = (-0.26F + 0.52F * pushFrac) * activePushFwd * scale;
                worldGripTarget = bodyWorldCenter
                        .add(0.0D, (0.08D + 0.14D * arcLift) * scale, 0.0D)
                        .add(basis.right().scale(offSide * 0.20F * scale))
                        .add(basis.forward().scale(pushFwdOffset));
                twistDeg = offSide * 22.0F * blend;
                wristPitchDeg = (-16.0F + 24.0F * arcLift * activePushFwd) * blend;
            }
        } else if (knifeSkinMode || lastModeWasKnifeSkin) {
            float peel = Mth.clamp(SKIN_LIFT_SPRING.get(partialTick), 0.0F, 1.25F);
            float snapFrac = (prepSnapTick > 0)
                    ? Mth.clamp(Mth.lerp(partialTick, prevPrepSnapTick, prepSnapTick) / (float) PREP_SNAP_DURATION_TICKS, 0.0F, 1.0F)
                    : 0.0F;
            Vec3 prepPos = computePrepTargetWorldPos(carcass, player, partialTick);
            float tremor = peel > 0.14F ? Mth.sin((player.tickCount + partialTick) * 2.1F) * 0.005F * Math.min(1.0F, peel) : 0.0F;
            float tautPull = Mth.clamp((peel - 0.10F) / 0.42F, 0.0F, 1.0F) * 0.032F;
            float liftPhase = Mth.clamp((peel - 0.45F) / 0.55F, 0.0F, 1.15F);
            worldGripTarget = prepPos
                    .add(0.0D, 0.026D + tautPull + 0.135D * liftPhase + 0.095D * snapFrac + tremor, 0.0D)
                    .add(basis.right().scale(-mainSide * (0.040D + 0.025D * tautPull + 0.095D * liftPhase + 0.065D * snapFrac)))
                    .add(basis.forward().scale(0.055D * liftPhase));
            twistDeg = offSide * (32.0F + 36.0F * Math.min(1.0F, liftPhase));
            wristPitchDeg = -8.0F * tautPull * 25.0F - 18.0F * Math.min(1.0F, liftPhase) - 16.0F * snapFrac;
        } else if (shearsMode || lastModeWasShears) {
            float snip = Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F);
            Vec3 prepPos = computePrepTargetWorldPos(carcass, player, partialTick);
            worldGripTarget = prepPos
                    .add(0.0D, 0.035D + 0.04D * snip, 0.0D)
                    .add(basis.right().scale(-mainSide * 0.14D * Math.min(1.3D, scale)));
            twistDeg = offSide * (24.0F + 12.0F * snip);
            wristPitchDeg = -8.0F - 10.0F * snip;
        } else if (knifeMode || lastModeWasKnife) {
            float cut = Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F);
            float chopProgress = ClientKnifeAnimationState.getChopProgress(player.getId(), true, partialTick);
            if (blend < 0.02F && chopProgress >= 0.0F) {
                blend = Mth.sin(Mth.clamp(chopProgress, 0.0F, 1.0F) * Mth.PI);
            }
            if (blend < 0.01F) {
                return;
            }
            Vec3 jointPos = lockedJoint != null
                    ? getLivePartWorldPos(carcass, lockedJoint, partialTick)
                    : carcass.position().add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.5D * scale, 0.0D);
            Vec3 carcassCenter = carcass.position().add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.48D * scale, 0.0D);
            Vec3 awayRaw = carcassCenter.subtract(jointPos);
            Vec3 awayXZ = new Vec3(awayRaw.x, 0.0D, awayRaw.z);
            if (awayXZ.lengthSqr() < 1.0E-4D) {
                awayXZ = basis.right().scale(offSide);
            } else {
                awayXZ = awayXZ.normalize();
            }
            double outerReach = Math.max(0.24D, carcass.getSpecies().entityWidth * 0.45D * scale);
            float recoilDip = chopProgress >= 0.20F && chopProgress < 0.55F ? -0.025F : 0.0F;
            worldGripTarget = carcassCenter
                    .add(awayXZ.scale(outerReach))
                    .add(basis.right().scale(offSide * 0.16D))
                    .add(0.0D, -0.015D * cut + recoilDip, 0.0D);
            twistDeg = offSide * 18.0F;
            wristPitchDeg = -14.0F - 8.0F * cut;
        } else {
            // Bare-hand plucking: off-hand braces opposite outer torso away from active prep zone
            float pull = Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F);
            Vec3 prepPos = computePrepTargetWorldPos(carcass, player, partialTick);
            double outerReach = Math.max(0.22D, carcass.getSpecies().entityWidth * 0.42D * scale);
            worldGripTarget = carcass.position()
                    .add(0.0D, carcass.getSpecies().topSurfaceHeight * 0.48D * scale, 0.0D)
                    .lerp(prepPos, 0.20D)
                    .add(basis.right().scale(offSide * outerReach))
                    .add(0.0D, -0.015D * pull, 0.0D);
            twistDeg = offSide * 22.0F;
            wristPitchDeg = -12.0F;
        }

        if (blend < 0.01F) {
            return;
        }

        Vector3f idleOffHand = new Vector3f(offSide * 0.56F, -0.50F, -0.54F);
        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldGripTarget);
        float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldGripTarget, targetDepth);
        float rx = proj.viewPos().x();
        if (!isCinematicTurnActive() && !(knifeSkinMode || lastModeWasKnifeSkin)) {
            rx = (offSide < 0.0F) ? Mth.clamp(rx, -0.62F, -0.22F) : Mth.clamp(rx, 0.22F, 0.62F);
        } else {
            rx = Mth.clamp(rx, -0.56F, 0.56F);
        }
        float ry = Mth.clamp(proj.viewPos().y() - 0.04F, -0.48F, 0.36F);
        Vector3f reachTarget = new Vector3f(rx, ry, proj.viewPos().z());
        float targetScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.76D), 0.28F, 0.38F);

        Vector3f handPos = new Vector3f(idleOffHand).lerp(reachTarget, blend);
        float widthScale = Mth.lerp(blend, 0.46F, targetScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                offArm,
                handPos,
                widthScale,
                twistDeg * blend,
                wristPitchDeg * blend,
                false
        );
    }

    public static void renderStabilizingOffHandAtWorldTarget(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            Vec3 worldGripTarget,
            float blend,
            float twistDeg,
            float wristPitchDeg,
            boolean wideXClamp
    ) {
        if (blend < 0.01F || worldGripTarget == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }
        HumanoidArm offArm = player.getMainArm().getOpposite();
        float offSide = (offArm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        Vector3f idleOffHand = new Vector3f(offSide * 0.56F, -0.50F, -0.54F);
        double rawDist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(worldGripTarget);
        float targetDepth = Mth.clamp((float) (rawDist * 0.48D), 0.72F, 0.90F);
        ProjectedHandPoint proj = projectWorldPointToHandPass(mc, worldGripTarget, targetDepth);
        float rx = proj.viewPos().x();
        if (!wideXClamp) {
            rx = (offSide < 0.0F) ? Mth.clamp(rx, -0.62F, -0.22F) : Mth.clamp(rx, 0.22F, 0.62F);
        } else {
            rx = Mth.clamp(rx, -0.56F, 0.56F);
        }
        float ry = Mth.clamp(proj.viewPos().y() - 0.04F, -0.48F, 0.36F);
        Vector3f reachTarget = new Vector3f(rx, ry, proj.viewPos().z());
        float targetScale = Mth.clamp((float) ((targetDepth / proj.worldDist()) * proj.fovScale() * 0.76D), 0.28F, 0.38F);

        Vector3f handPos = new Vector3f(idleOffHand).lerp(reachTarget, blend);
        float widthScale = Mth.lerp(blend, 0.46F, targetScale);

        renderFirstPersonArmToPoint(
                poseStack,
                bufferSource,
                packedLight,
                playerRenderer,
                player,
                offArm,
                handPos,
                widthScale,
                twistDeg * blend,
                wristPitchDeg * blend,
                false
        );
    }

    public static boolean isCinematicActive(Minecraft mc) {
        if (isCameraLocked(mc)) {
            return true;
        }
        return turnCarcassId >= 0
                && mc != null
                && mc.level != null
                && mc.level.getEntity(turnCarcassId) instanceof AbstractCarcassEntity c
                && !c.isRemoved();
    }

    public static AbstractCarcassEntity getCinematicCarcass(Minecraft mc) {
        if (turnCarcassId >= 0 && mc != null && mc.level != null
                && mc.level.getEntity(turnCarcassId) instanceof AbstractCarcassEntity active && !active.isRemoved()) {
            return active;
        }
        return getActiveOrRetractingCarcass(mc);
    }

    public static Vec3 getCinematicFocusWorldPos(Minecraft mc) {
        AbstractCarcassEntity carcass = getCinematicCarcass(mc);
        if (carcass == null) {
            return null;
        }
        if (knifeMode && lockedJoint != null) {
            return getLivePartWorldPos(carcass, lockedJoint, 1.0F);
        }
        if ((knifeSkinMode || shearsMode || (!knifeMode && !turnMode)) && lockedPrepZone != null) {
            return getLivePrepWorldPos(carcass, lockedPrepZone, 1.0F);
        }
        if (hoveredPart != null) {
            return getLivePartWorldPos(carcass, hoveredPart, 1.0F);
        }
        if (hoveredPrepZone != null) {
            return getLivePrepWorldPos(carcass, hoveredPrepZone, 1.0F);
        }
        if (cursorWorldHit.lengthSqr() > 1.0E-4D) {
            return cursorWorldHit;
        }
        return null;
    }

    public static float getCinematicActionProgress(float partialTick) {
        if (knifeMode) {
            return lockedJoint != null ? Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F) : 0.0F;
        }
        if (turnMode || turnCarcassId >= 0) {
            if (turnCarcassId >= 0) {
                float t = Mth.clamp(Mth.lerp(partialTick, prevTurnTick, turnTick) / (float) TURN_HAND_DURATION_TICKS, 0.0F, 1.0F);
                return Mth.sin(t * Mth.PI);
            }
            return Mth.clamp(Mth.lerp(partialTick, prevTurnDragProgress, turnDragProgress), 0.0F, 1.0F);
        }
        return lockedPrepZone != null ? Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F) : 0.0F;
    }

    public static boolean isCinematicKnifeMode() {
        return cameraLocked ? knifeMode : lastModeWasKnife;
    }

    public static boolean isCinematicSkinMode() {
        return cameraLocked ? knifeSkinMode : lastModeWasKnifeSkin;
    }

    public static boolean isCinematicTurnActive() {
        return turnCarcassId >= 0 || (cameraLocked ? turnMode : lastModeWasTurn);
    }

    public static float getCinematicSawOffset() {
        return liveSawOffset;
    }

    public static float getCinematicTurnPushRight() {
        return turnCarcassId >= 0 ? turnAnimPushRight : turnPushRightSign;
    }

    public static float getCinematicTurnPushFwd() {
        return turnCarcassId >= 0 ? turnAnimPushFwd : turnPushFwdSign;
    }

    public static float getHudTurnPushRight() {
        return turnPushRightSign;
    }

    public static float getHudTurnPushFwd() {
        return turnPushFwdSign;
    }

    public static boolean isHudKnifeSkinMode() {
        return knifeSkinMode;
    }

    public static float getHudSkinPrecision() {
        return skinPrecision;
    }

    public static String getHudSkinPhaseLangKey(float progress) {
        if (progress < 0.18F) {
            return "hud.realisticbutchery.skin_incision";
        }
        if (progress < 0.52F) {
            return "hud.realisticbutchery.skin_scrape";
        }
        if (progress < 0.88F) {
            return "hud.realisticbutchery.skin_peel";
        }
        return skinPrecision >= 0.78F
                ? "hud.realisticbutchery.skin_clean"
                : "hud.realisticbutchery.skin_nicked";
    }

    public static boolean isBladeWipeActive() {
        return bladeWipeTicks > 0;
    }

    public static float getCinematicTurnProgress(float partialTick) {
        if (turnCarcassId >= 0) {
            return Mth.clamp(Mth.lerp(partialTick, prevTurnTick, turnTick) / (float) TURN_HAND_DURATION_TICKS, 0.0F, 1.0F);
        }
        return Mth.clamp(Mth.lerp(partialTick, prevTurnDragProgress, turnDragProgress), 0.0F, 1.0F);
    }

    public static void renderIdleHandFeatherSpecks(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        if (handFeatherSpecks <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float side = (mc.player.getMainArm() == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(side * 0.38F, -0.26F, -0.58F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 42.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
        renderSpeckQuads(poseStack, bufferSource, packedLight, Math.min(4, handFeatherSpecks), 0.032F);
        poseStack.popPose();
    }

    private static void renderHandFeatherSpecksOnModelArm(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float signedCenterX,
            float armTipY,
            int specks
    ) {
        poseStack.pushPose();
        poseStack.translate(-signedCenterX, armTipY - 0.11F, -0.135F);
        renderSpeckQuads(poseStack, bufferSource, packedLight, Math.min(5, specks), 0.044F);
        poseStack.popPose();
    }

    private static void renderSpeckQuads(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int count,
            float halfSize
    ) {
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_FEATHER_SPECK));
        float[][] offsets = {
                {-0.03F, -0.02F, 0.002F, 18.0F},
                {0.035F, 0.03F, 0.003F, -32.0F},
                {-0.015F, 0.05F, 0.001F, 48.0F},
                {0.04F, -0.04F, 0.002F, -14.0F},
                {0.005F, -0.06F, 0.003F, 65.0F}
        };
        for (int i = 0; i < Math.min(count, offsets.length); i++) {
            poseStack.pushPose();
            poseStack.translate(offsets[i][0], offsets[i][1], offsets[i][2]);
            poseStack.mulPose(Axis.ZP.rotationDegrees(offsets[i][3]));
            PoseStack.Pose pose = poseStack.last();
            consumer.addVertex(pose, -halfSize, -halfSize, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.95F).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0, 0, 1);
            consumer.addVertex(pose, halfSize, -halfSize, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.95F).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0, 0, 1);
            consumer.addVertex(pose, halfSize, halfSize, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.95F).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0, 0, 1);
            consumer.addVertex(pose, -halfSize, halfSize, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.95F).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0, 0, 1);
            poseStack.popPose();
        }
    }

    public static boolean hasHandFeatherSpecks() {
        return handFeatherSpecks > 0;
    }

    private static AbstractCarcassEntity getLockedCarcass(Minecraft mc) {
        if (mc == null || mc.level == null || lockedCarcassId < 0) {
            return null;
        }
        if (mc.level.getEntity(lockedCarcassId) instanceof AbstractCarcassEntity carcass && !carcass.isRemoved()) {
            return carcass;
        }
        return null;
    }

    private static AbstractCarcassEntity getActiveOrRetractingCarcass(Minecraft mc) {
        AbstractCarcassEntity locked = getLockedCarcass(mc);
        if (locked != null) {
            return locked;
        }
        if (mc == null || mc.level == null || lastLockedCarcassId < 0) {
            return null;
        }
        if (mc.level.getEntity(lastLockedCarcassId) instanceof AbstractCarcassEntity carcass && !carcass.isRemoved()) {
            return carcass;
        }
        return null;
    }

    private record CarcassRayResult(AbstractCarcassEntity carcass, Vec3 hitPos) {
    }

    private static AABB getCarcassVisualAABB(AbstractCarcassEntity carcass) {
        CarcassSpecies species = carcass.getSpecies();
        float scale = carcass.getVisualTotalScale();
        double halfXZ = Math.max(0.40D, species.entityWidth * 0.72D * scale);
        double cx = carcass.getX();
        double cy = carcass.getY();
        double cz = carcass.getZ();
        return new AABB(
                cx - halfXZ, cy - 0.05D, cz - halfXZ,
                cx + halfXZ, cy + species.topSurfaceHeight * scale + 0.12D * scale, cz + halfXZ
        );
    }

    private static CarcassRayResult raycastCarcass(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return null;
        }
        CursorRay viewRay = computeViewRay(mc, 0.0F, 0.0F, MAX_REACH);
        Vec3 eye = viewRay.start();
        Vec3 end = viewRay.end();
        Vec3 look = end.subtract(eye).normalize();

        AABB searchBox = mc.player.getBoundingBox().expandTowards(look.scale(MAX_REACH)).inflate(1.5D);
        List<AbstractCarcassEntity> nearby = mc.level.getEntitiesOfClass(AbstractCarcassEntity.class, searchBox,
                e -> !e.isRemoved() && e.isPickable());

        AbstractCarcassEntity closest = null;
        Vec3 closestHit = null;
        double closestDistSq = MAX_REACH * MAX_REACH;

        for (AbstractCarcassEntity carcass : nearby) {
            AABB broad = carcass.getBoundingBox().inflate(Math.max(1.25D, carcass.getVisualTotalScale() * 1.25D));
            if (!broad.contains(eye) && broad.clip(eye, end).isEmpty()) {
                continue;
            }
            // Prefer exact live-bone OBB hit so splayed heads/hooves/wings are selectable accurately
            Vec3 exactHit = null;
            if (carcass.isPrepared()) {
                PartSpec.RayHit partHit = raycastLivePartOBB(carcass, eye, end, 1.0F);
                if (partHit != null) {
                    exactHit = partHit.hitPos();
                }
            } else {
                PrepZoneSpec.RayHit zoneHit = raycastLivePrepOBB(carcass, eye, end, 1.0F);
                if (zoneHit != null) {
                    exactHit = zoneHit.hitPos();
                }
            }
            if (exactHit == null) {
                AABB visualBox = getCarcassVisualAABB(carcass);
                if (visualBox.contains(eye)) {
                    exactHit = projectRayToCarcassDepth(eye, end, carcass);
                } else {
                    Optional<Vec3> tightClip = visualBox.clip(eye, end);
                    if (tightClip.isPresent()) {
                        exactHit = tightClip.get();
                    }
                }
            }
            if (exactHit != null) {
                double distSq = eye.distanceToSqr(exactHit);
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    closest = carcass;
                    closestHit = exactHit;
                }
            }
        }

        return closest != null ? new CarcassRayResult(closest, closestHit) : null;
    }

    public static void triggerPrepImpact(float massScale) {
        hitstopTicks = 1.5F;
        shakeIntensity = Math.max(shakeIntensity, 0.55F * Math.min(1.45F, massScale));
        recoilPitchVel -= 0.75F;
    }

    public static void triggerSeverImpact(boolean gestureSwipe, float swipeAngleRad) {
        Minecraft mc = Minecraft.getInstance();
        float weaponMult = mc.player != null ? ButcheryWeapons.getRecoilMultiplier(mc.player.getMainHandItem()) : 1.0F;
        hitstopTicks = 1.5F;
        shakeIntensity = Math.max(shakeIntensity, 1.35F * weaponMult);
        recoilPitchVel += (gestureSwipe ? 2.4F : 1.8F) * weaponMult;
        recoilRollVel += (gestureSwipe ? 1.4F : 0.9F) * Mth.cos(swipeAngleRad) * weaponMult;
    }

    public static boolean isInHitstop() {
        return hitstopTicks > 0.0F;
    }

    public static void spawnSlashTrail(int carcassEntityId, int partIndex, float swipeAngleRad) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (!(mc.level.getEntity(carcassEntityId) instanceof AbstractCarcassEntity carcass)) {
            return;
        }
        PartSpec part = carcass.getSpecies().getPart(partIndex);
        if (part == null) {
            return;
        }
        ACTIVE_TRAILS.add(new SlashTrail(carcassEntityId, part, swipeAngleRad, mc.level.getGameTime()));
    }

    public static List<SlashTrail> getTrailsForCarcass(int carcassEntityId) {
        List<SlashTrail> list = null;
        for (SlashTrail trail : ACTIVE_TRAILS) {
            if (trail.carcassEntityId() == carcassEntityId) {
                if (list == null) {
                    list = new ArrayList<>(2);
                }
                list.add(trail);
            }
        }
        return list != null ? list : List.of();
    }

    private static void pruneTrails(long gameTime) {
        Iterator<SlashTrail> it = ACTIVE_TRAILS.iterator();
        while (it.hasNext()) {
            if (gameTime - it.next().startTick() > 9L) {
                it.remove();
            }
        }
    }

    public static PartSpec getHighlightedPart(int entityId) {
        if (cameraLocked && lockedCarcassId == entityId && lockedJoint != null) {
            return lockedJoint;
        }
        return (hoveredCarcassId == entityId) ? hoveredPart : null;
    }

    public static PrepZoneSpec getHighlightedPrepZone(int entityId) {
        if (cameraLocked && lockedCarcassId == entityId && lockedPrepZone != null) {
            return lockedPrepZone;
        }
        return (hoveredCarcassId == entityId) ? hoveredPrepZone : null;
    }

    public static float getCutProgressForEntity(int entityId, float partialTick) {
        if (!cameraLocked || lockedCarcassId != entityId || lockedJoint == null) {
            return 0.0F;
        }
        return Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F);
    }

    public static float getLimbFlexForEntity(int entityId, String boneName, float partialTick) {
        if (!cameraLocked || lockedCarcassId != entityId || lockedJoint == null || !lockedJoint.boneName.equals(boneName)) {
            return 0.0F;
        }
        return Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F);
    }

    public static float getPrepProgressForEntity(int entityId, float partialTick) {
        if (!cameraLocked || lockedCarcassId != entityId || lockedPrepZone == null) {
            return 0.0F;
        }
        return Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F);
    }

    /**
     * Returns dynamic upward stretch (0..1) for a specific prep zone bone, supporting both
     * active pulling and elastic {@code easeOutBounce} snap-back when released mid-pull.
     */
    public static float getPrepStretchForEntity(int entityId, String boneName, float partialTick) {
        if (cameraLocked && lockedCarcassId == entityId && lockedPrepZone != null && lockedPrepZone.boneName.equals(boneName)) {
            return getPrepProgressForEntity(entityId, partialTick);
        }
        if (reboundPrepZone != null && reboundCarcassId == entityId && reboundPrepZone.boneName.equals(boneName)) {
            float u = Mth.clamp(Mth.lerp(partialTick, (float) prevReboundTick, (float) reboundTick) / REBOUND_DURATION_TICKS, 0.0F, 1.0F);
            return reboundStartStretch * Math.max(0.0F, 1.0F - easeOutBounce(u));
        }
        return 0.0F;
    }

    private static float easeOutBounce(float x) {
        float n1 = 7.5625F;
        float d1 = 2.75F;
        if (x < 1.0F / d1) {
            return n1 * x * x;
        } else if (x < 2.0F / d1) {
            x -= 1.5F / d1;
            return n1 * x * x + 0.75F;
        } else if (x < 2.5F / d1) {
            x -= 2.25F / d1;
            return n1 * x * x + 0.9375F;
        } else {
            x -= 2.625F / d1;
            return n1 * x * x + 0.984375F;
        }
    }

    public static boolean isLockedOnEntity(int entityId) {
        return cameraLocked && lockedCarcassId == entityId;
    }

    // HUD Read-Only Accessors
    public static AbstractCarcassEntity getHudTargetCarcass(Minecraft mc) {
        if (mc == null || mc.level == null) {
            return null;
        }
        if (cameraLocked && lockedCarcassId >= 0) {
            return getLockedCarcass(mc);
        }
        if (hoveredCarcassId >= 0 && mc.level.getEntity(hoveredCarcassId) instanceof AbstractCarcassEntity c && !c.isRemoved()) {
            return c;
        }
        return null;
    }

    public static PartSpec getHudHighlightedPart() {
        return lockedJoint != null ? lockedJoint : hoveredPart;
    }

    public static PrepZoneSpec getHudHighlightedPrepZone() {
        return lockedPrepZone != null ? lockedPrepZone : hoveredPrepZone;
    }

    public static float getHudCutProgress(float partialTick) {
        return lockedJoint != null ? Mth.clamp(Mth.lerp(partialTick, prevCutProgress, cutProgress), 0.0F, 1.0F) : 0.0F;
    }

    public static float getHudPrepProgress(float partialTick) {
        return lockedPrepZone != null ? Mth.clamp(Mth.lerp(partialTick, prevPrepProgress, prepProgress), 0.0F, 1.0F) : 0.0F;
    }

    public static boolean isHudLocked() {
        return cameraLocked;
    }

    public static boolean isHudKnifeMode() {
        return knifeMode;
    }

    public static boolean isHudShearsMode() {
        return shearsMode;
    }

    public static boolean isHudTurnMode() {
        return turnMode;
    }

    public static float getHudTurnProgress(float partialTick) {
        return turnMode ? Mth.clamp(Mth.lerp(partialTick, prevTurnDragProgress, turnDragProgress), 0.0F, 1.0F) : 0.0F;
    }

    public static String getCuttingPhaseLangKey(float progress) {
        if (progress < 0.35F) {
            return "hud.realisticbutchery.phase_skin";
        }
        if (progress < 0.75F) {
            return "hud.realisticbutchery.phase_muscle";
        }
        return "hud.realisticbutchery.phase_bone";
    }

    public static float getInterpolatedRecoilPitch(float partialTick) {
        float shake = Mth.lerp(partialTick, prevShakeIntensity, shakeIntensity);
        float micro = shake * Mth.sin(shakePhase + partialTick * 2.35F);
        return Mth.lerp(partialTick, prevRecoilPitch, recoilPitch) + micro;
    }

    public static float getInterpolatedRecoilYaw(float partialTick) {
        float shake = Mth.lerp(partialTick, prevShakeIntensity, shakeIntensity);
        return shake * 0.75F * Mth.cos(shakePhase * 1.15F + partialTick * 2.5F);
    }

    public static float getInterpolatedRecoilRoll(float partialTick) {
        float shake = Mth.lerp(partialTick, prevShakeIntensity, shakeIntensity);
        return Mth.lerp(partialTick, prevRecoilRoll, recoilRoll) + shake * 0.55F * Mth.sin(shakePhase * 0.9F + partialTick * 2.0F);
    }

    private static void clearCutLock(AbstractCarcassEntity carcass) {
        lockedJoint = null;
        strokePixels = 0.0F;
        cutProgress = 0.0F;
        prevCutProgress = 0.0F;
        lastMilestone = 0;
        lastSprayPixelMilestone = 0;
        lastSkinSprayMilestone = 0;
        lastCutAudioStep = 0;
        liveSawOffset = 0.0F;
        prevLiveSawOffset = 0.0F;
        liveSkinSweep = 0.0F;
        prevLiveSkinSweep = 0.0F;
        liveSkinLift = 0.0F;
        prevLiveSkinLift = 0.0F;
        upwardEscapePx = 0.0F;
        cuttingTickBloodCooldown = 0;
        cuttingServerSyncCooldown = 0;
        cutAudioCooldownTicks = 0;
        squirtAudioCooldownTicks = 0;
        if (carcass != null) {
            carcass.setClientSlicingPressure(false);
        }
    }

    private static void clearPrepLock(AbstractCarcassEntity carcass) {
        lockedPrepZone = null;
        strokePixels = 0.0F;
        prepProgress = 0.0F;
        prevPrepProgress = 0.0F;
        liveSkinSweep = 0.0F;
        prevLiveSkinSweep = 0.0F;
        lastMilestone = 0;
        lastSkinSprayMilestone = 0;
        if (carcass != null) {
            carcass.setClientPrepTugActive(false);
        }
    }

    private static void playActiveCuttingStrokeSound(
            Minecraft mc,
            AbstractCarcassEntity carcass,
            Vec3 pos,
            float progress
    ) {
        if (carcass != null) {
            playSpeciesStrokeSound(mc, carcass.getSpecies(), pos, progress);
        }
    }

    public static void playSpeciesStrokeSound(
            Minecraft mc,
            CarcassSpecies species,
            Vec3 pos,
            float progress
    ) {
        if (mc.level == null || species == null || pos == null) {
            return;
        }
        float weightPitch = 1.0F / (float) Math.pow(species.massScale, 0.35D);
        float rand = mc.level.random.nextFloat();
        switch (species.tissueType) {
            case RED_MEAT, POULTRY, ROTTEN_UNDEAD, SEA_FISH, SLIME_GEL -> {
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS,
                        0.28F, (0.64F + 0.16F * progress + rand * 0.08F) * weightPitch, false);
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.MUD_STEP, SoundSource.PLAYERS,
                        0.36F, (0.95F + 0.25F * progress + rand * 0.10F) * weightPitch, false);
                if (progress >= 0.35F) {
                    mc.level.playLocalSound(pos.x, pos.y, pos.z,
                            SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS,
                            0.28F, 1.18F + 0.22F * progress, false);
                }
                if (progress >= 0.72F) {
                    mc.level.playLocalSound(pos.x, pos.y, pos.z,
                            SoundEvents.BONE_BLOCK_STEP, SoundSource.PLAYERS,
                            0.38F, Mth.clamp(1.10F / species.massScale, 0.70F, 1.30F), false);
                }
            }
            case SKELETAL_BONE -> {
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.BONE_BLOCK_STEP, SoundSource.PLAYERS,
                        0.40F, (1.00F + 0.18F * progress) * weightPitch, false);
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                        0.22F, 1.35F * weightPitch, false);
            }
            case IRON_CONSTRUCT -> mc.level.playLocalSound(pos.x, pos.y, pos.z,
                    SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS,
                    0.30F, 1.10F + 0.15F * progress, false);
            case SNOW_CONSTRUCT -> mc.level.playLocalSound(pos.x, pos.y, pos.z,
                    SoundEvents.SNOW_STEP, SoundSource.PLAYERS,
                    0.38F, 1.05F + 0.15F * progress, false);
            case ARTHROPOD_CHITIN -> {
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS,
                        0.30F, 1.05F + 0.20F * progress, false);
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS,
                        0.26F, 1.25F, false);
            }
            default -> {
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        species.tissueType.cutFleshSound, SoundSource.PLAYERS,
                        0.30F, (1.05F + 0.18F * progress) * weightPitch, false);
                mc.level.playLocalSound(pos.x, pos.y, pos.z,
                        SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                        0.24F, 1.32F * weightPitch, false);
            }
        }
    }

    private static void playActiveBloodSquirtSound(
            Minecraft mc,
            AbstractCarcassEntity carcass,
            PartSpec part,
            float progress
    ) {
        if (carcass != null && part != null) {
            playBloodSquirtSoundAtPos(mc, getLivePartWorldPos(carcass, part, 1.0F), progress);
        }
    }

    public static void playBloodSquirtSoundAtPos(
            Minecraft mc,
            Vec3 pos,
            float progress
    ) {
        if (mc.level == null || pos == null) {
            return;
        }
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        float rand = mc.level.random.nextFloat();
        mc.level.playLocalSound(pos.x, pos.y, pos.z,
                SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS,
                0.26F + 0.14F * p, 1.42F + 0.28F * p + rand * 0.12F, false);
        mc.level.playLocalSound(pos.x, pos.y, pos.z,
                SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS,
                0.24F + 0.12F * p, 1.20F + 0.22F * p + rand * 0.10F, false);
    }

    private static void emitActiveCuttingBloodSplurge(
            Minecraft mc,
            AbstractCarcassEntity carcass,
            PartSpec part,
            float progress,
            double dx,
            double dy,
            boolean strokeBurst
    ) {
        if (mc.level == null || mc.player == null || carcass == null || part == null) {
            return;
        }
        CarcassSpecies species = carcass.getSpecies();
        Vec3 jointWorld = getLivePartWorldPos(carcass, part, 1.0F);
        Vec3 outDir = carcass.computeOutwardStumpDir(part);
        Vec3 look = mc.player.getLookAngle();
        Vec3 sprayBase = jointWorld.add(
                outDir.x * 0.06D - look.x * 0.04D,
                0.075D,
                outDir.z * 0.06D - look.z * 0.04D
        );
        Basis basis = computePlayerHorizontalBasis(mc.player);
        Vec3 swipeWorld = basis.right().scale(Mth.clamp((float) dx * 0.025F, -0.25F, 0.25F))
                .add(basis.forward().scale(Mth.clamp((float) (-dy) * 0.020F, -0.20F, 0.20F)));

        if (species.tissueType.hasBloodPool) {
            boolean deepCut = progress >= 0.35F;
            boolean bonePhase = progress >= 0.75F;
            float depthScale = 0.78F + 0.40F * progress;
            BloodParticleOptions droplet = BloodParticleOptions.forTissue(species.tissueType, depthScale, deepCut);
            BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 0.70F + 0.32F * progress);

            int dropCount = strokeBurst
                    ? (bonePhase ? 6 : (deepCut ? 4 : 3))
                    : (bonePhase ? 4 : (deepCut ? 3 : 2));
            double minOutSpd = bonePhase ? 0.14D : (deepCut ? 0.11D : 0.08D);
            double minVy = bonePhase ? 0.21D : (deepCut ? 0.17D : 0.13D);
            double extraVy = bonePhase ? 0.15D : (deepCut ? 0.13D : 0.09D);

            for (int i = 0; i < dropCount; i++) {
                double ox = (mc.level.random.nextDouble() - 0.5D) * 0.08D;
                double oy = mc.level.random.nextDouble() * 0.04D;
                double oz = (mc.level.random.nextDouble() - 0.5D) * 0.08D;
                double outSpd = minOutSpd + mc.level.random.nextDouble() * 0.08D;
                double arcVx = outDir.x * outSpd + swipeWorld.x * 0.55D + (mc.level.random.nextDouble() - 0.5D) * 0.08D;
                double arcVy = minVy + mc.level.random.nextDouble() * extraVy;
                double arcVz = outDir.z * outSpd + swipeWorld.z * 0.55D + (mc.level.random.nextDouble() - 0.5D) * 0.08D;
                mc.level.addParticle(droplet,
                        sprayBase.x + ox, sprayBase.y + oy, sprayBase.z + oz,
                        arcVx, arcVy, arcVz);
            }

            int mistCount = (strokeBurst && deepCut) ? 2 : (deepCut ? 1 : 0);
            for (int i = 0; i < mistCount; i++) {
                double ox = (mc.level.random.nextDouble() - 0.5D) * 0.09D;
                double oz = (mc.level.random.nextDouble() - 0.5D) * 0.09D;
                mc.level.addParticle(mist,
                        sprayBase.x + ox, sprayBase.y + 0.02D, sprayBase.z + oz,
                        outDir.x * 0.055D + ox * 0.5D,
                        0.05D + mc.level.random.nextDouble() * 0.05D,
                        outDir.z * 0.055D + oz * 0.5D);
            }

            if (progress >= 0.45F && (strokeBurst || mc.level.random.nextBoolean())) {
                net.minecraft.world.level.block.Block chunkBlock = switch (species.tissueType) {
                    case CREEPER_GUNPOWDER -> Blocks.GRAVEL;
                    case SLIME_GEL -> Blocks.SLIME_BLOCK;
                    case SCULK_SOUL -> Blocks.SCULK;
                    case ENDER_VOID -> Blocks.PURPUR_BLOCK;
                    default -> Blocks.REDSTONE_BLOCK;
                };
                BlockParticleOption fleshChips = new BlockParticleOption(ParticleTypes.BLOCK, chunkBlock.defaultBlockState());
                int chunkCount = bonePhase ? 2 : 1;
                for (int i = 0; i < chunkCount; i++) {
                    mc.level.addParticle(fleshChips,
                            sprayBase.x, sprayBase.y, sprayBase.z,
                            outDir.x * 0.11D + swipeWorld.x * 0.35D + (mc.level.random.nextDouble() - 0.5D) * 0.07D,
                            0.12D + mc.level.random.nextDouble() * 0.08D,
                            outDir.z * 0.11D + swipeWorld.z * 0.35D + (mc.level.random.nextDouble() - 0.5D) * 0.07D);
                }
            }
            if (bonePhase && strokeBurst) {
                BlockParticleOption boneChips = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
                for (int i = 0; i < 2; i++) {
                    mc.level.addParticle(boneChips,
                            sprayBase.x, sprayBase.y + 0.02D, sprayBase.z,
                            outDir.x * 0.10D + (mc.level.random.nextDouble() - 0.5D) * 0.08D,
                            0.13D + mc.level.random.nextDouble() * 0.07D,
                            outDir.z * 0.10D + (mc.level.random.nextDouble() - 0.5D) * 0.08D);
                }
            }
        } else {
            net.minecraft.world.level.block.Block debrisBlock = switch (species.tissueType) {
                case SKELETAL_BONE -> Blocks.BONE_BLOCK;
                case IRON_CONSTRUCT -> Blocks.IRON_BLOCK;
                case SNOW_CONSTRUCT -> Blocks.SNOW_BLOCK;
                default -> null;
            };
            int count = strokeBurst ? 5 : 2;
            if (debrisBlock != null) {
                BlockParticleOption chipOpt = new BlockParticleOption(ParticleTypes.BLOCK, debrisBlock.defaultBlockState());
                for (int i = 0; i < count; i++) {
                    mc.level.addParticle(chipOpt,
                            sprayBase.x, sprayBase.y, sprayBase.z,
                            outDir.x * 0.09D + (mc.level.random.nextDouble() - 0.5D) * 0.07D,
                            0.10D + mc.level.random.nextDouble() * 0.07D,
                            outDir.z * 0.09D + (mc.level.random.nextDouble() - 0.5D) * 0.07D);
                }
            } else {
                DustParticleOptions windDust = new DustParticleOptions(species.tissueType.dropletColor, 0.85F);
                for (int i = 0; i < count; i++) {
                    mc.level.addParticle(windDust,
                            sprayBase.x, sprayBase.y, sprayBase.z,
                            outDir.x * 0.08D + (mc.level.random.nextDouble() - 0.5D) * 0.06D,
                            0.08D + mc.level.random.nextDouble() * 0.06D,
                            outDir.z * 0.08D + (mc.level.random.nextDouble() - 0.5D) * 0.06D);
                }
            }
        }
    }

    private static void unlockCamera(Minecraft mc) {
        AbstractCarcassEntity locked = getLockedCarcass(mc);
        if (locked != null && !knifeMode && !turnMode && lockedPrepZone != null && prepProgress > 0.04F) {
            reboundCarcassId = lockedCarcassId;
            reboundPrepZone = lockedPrepZone;
            reboundStartStretch = prepProgress;
            reboundTick = 0;
            prevReboundTick = 0;
        }
        if (locked != null && turnMode && turnDragProgress > 0.08F && turnDragProgress < 0.99F && mc.level != null && mc.player != null) {
            mc.level.playSound(mc.player, locked.getX(), locked.getY(), locked.getZ(),
                    SoundEvents.WOOL_STEP, SoundSource.PLAYERS, 0.28F, 0.75F);
        }
        if (locked != null) {
            locked.setClientSlicingPressure(false);
            locked.setClientPrepTugActive(false);
            locked.setClientTurnDrag(0.0F, turnDragAxisLocalX, turnDragAxisLocalZ);
        }
        cameraLocked = false;
        lockedCarcassId = -1;
        knifeMode = false;
        shearsMode = false;
        knifeSkinMode = false;
        turnMode = false;
        turnDragProgress = 0.0F;
        prevTurnDragProgress = 0.0F;
        turnDragSignedX = 0.0F;
        turnDragSignedY = 0.0F;
        turnPushRightSign = 1.0F;
        turnPushFwdSign = 0.0F;
        turnDragAxisLocalX = 0.0F;
        turnDragAxisLocalZ = 1.0F;
        lastTurnMilestone = 0;
        clearCutLock(null);
        clearPrepLock(null);
        prepSnapTick = 0;
        prevPrepSnapTick = 0;
        targetCursorNdcX = 0.0F;
        targetCursorNdcY = 0.0F;
        cursorWorldHit = Vec3.ZERO;
    }

    public static void reset() {
        Minecraft mc = Minecraft.getInstance();
        AbstractCarcassEntity locked = getLockedCarcass(mc);
        if (locked != null) {
            locked.setClientSlicingPressure(false);
            locked.setClientPrepTugActive(false);
            locked.setClientTurnDrag(0.0F, 1.0F);
        }
        cameraLocked = false;
        lockedCarcassId = -1;
        lastLockedCarcassId = -1;
        knifeMode = false;
        shearsMode = false;
        knifeSkinMode = false;
        turnMode = false;
        lastModeWasKnife = false;
        lastModeWasShears = false;
        lastModeWasKnifeSkin = false;
        lastModeWasTurn = false;
        turnDragProgress = 0.0F;
        prevTurnDragProgress = 0.0F;
        turnDragSignedX = 0.0F;
        turnDragSignedY = 0.0F;
        turnPushRightSign = 1.0F;
        turnPushFwdSign = 0.0F;
        turnDragAxisLocalX = 0.0F;
        turnDragAxisLocalZ = 1.0F;
        lastTurnMilestone = 0;
        skinPrecision = 1.0F;
        lastFasciaSnapIndex = -1;
        lastSkinDx = 0.0D;
        lastSkinDy = 0.0D;
        bladeWipeTicks = 0;
        prevBladeWipeTicks = 0;
        prevTrackedKnifeBloodiness = 0.0F;
        REACH_SPRING.snap(0.0F);
        KNIFE_SAW_SPRING.snap(0.0F);
        SKIN_SWEEP_SPRING.snap(0.0F);
        SKIN_LIFT_SPRING.snap(0.0F);
        emptyTapTicks = 0;
        hadLockedDuringHold = false;
        clearCutLock(null);
        clearPrepLock(null);
        prepSnapTick = 0;
        prevPrepSnapTick = 0;
        reboundCarcassId = -1;
        reboundPrepZone = null;
        reboundStartStretch = 0.0F;
        reboundTick = 0;
        prevReboundTick = 0;
        ACTIVE_TRAILS.clear();
        LIVE_BONE_LOCAL_OFFSETS.clear();
        LIVE_BONE_POSES.clear();
        hoveredCarcassId = -1;
        hoveredPart = null;
        hoveredPrepZone = null;
        actionCooldownTicks = 0;
        wasUseDown = false;
        requireUseKeyRelease = false;
        lockedMinNdcX = -0.20F;
        lockedMaxNdcX = 0.20F;
        lockedMinNdcY = -0.18F;
        lockedMaxNdcY = 0.18F;
        targetCursorNdcX = 0.0F;
        targetCursorNdcY = 0.0F;
        cursorNdcX = 0.0F;
        cursorNdcY = 0.0F;
        prevCursorNdcX = 0.0F;
        prevCursorNdcY = 0.0F;
        cursorWorldHit = Vec3.ZERO;
        clientWeaponBloodTicks = 0;
        reachBlend = 0.0F;
        prevReachBlend = 0.0F;
        smoothedRoll = 0.0F;
        prevSmoothedRoll = 0.0F;
        smoothedYaw = 0.0F;
        prevSmoothedYaw = 0.0F;
        smoothedPitch = 0.0F;
        prevSmoothedPitch = 0.0F;
        smoothedBlend = 0.0F;
        prevSmoothedBlend = 0.0F;
        handFeatherSpecks = 0;
        hitstopTicks = 0.0F;
        shakeIntensity = 0.0F;
        prevShakeIntensity = 0.0F;
        shakePhase = 0.0F;
        recoilPitch = 0.0F;
        prevRecoilPitch = 0.0F;
        recoilPitchVel = 0.0F;
        recoilRoll = 0.0F;
        prevRecoilRoll = 0.0F;
        recoilRollVel = 0.0F;
        turnCarcassId = -1;
        turnTick = 0;
        prevTurnTick = 0;
        turnAnimPushRight = 1.0F;
        turnAnimPushFwd = 0.0F;
    }
}
