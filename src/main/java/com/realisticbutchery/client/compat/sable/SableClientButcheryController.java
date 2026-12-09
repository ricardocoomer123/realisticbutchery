package com.realisticbutchery.client.compat.sable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.DeathRestPose;
import com.realisticbutchery.butchery.MobCarcassCatalog;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.client.ClientButcheryGestureController;
import com.realisticbutchery.client.physics.OrganPhysicsSimulation;
import com.realisticbutchery.network.SableRagdollCutBloodPayload;
import com.realisticbutchery.network.SableRagdollPushPayload;
import com.realisticbutchery.network.SableRagdollSeverPartPayload;
import com.realisticbutchery.network.SableRagdollSkinZonePayload;
import com.realisticbutchery.network.SableRagdollSyncPayload;
import com.realisticbutchery.network.SableRagdollSyncPayload.PartEntry;
import com.realisticbutchery.particle.BloodParticleOptions;
import com.realisticbutchery.client.render.DynamicSkinnedTextureCompositor;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side controller for aiming, skinning, sawing, blood splurges, empty-hand rolling,
 * villager appearance restoration, progressive flayed textures, and zero-gap spawn rendering
 * on active Sable mob ragdolls.
 */
public final class SableClientButcheryController {
    private static final int ZERO_GAP_HOLD_TICKS = 18;
    private static final double HOVER_REACH_SQ = 5.6D * 5.6D;
    private static final double LOCK_REACH_SQ = 6.8D * 6.8D;
    private static final DustParticleOptions FAT_SHAVING =
            new DustParticleOptions(new Vector3f(0.95F, 0.88F, 0.72F), 0.55F);

    private enum LockMode {
        NONE,
        KNIFE_CUT,
        KNIFE_SKIN,
        PREP_HAND_SHEARS,
        EMPTY_TURN
    }

    private static final class ClientSableSession {
        final UUID sessionId;
        final UUID sourceEntityUuid;
        final int sourceEntityId;
        final CarcassSpecies species;
        final boolean isBaby;
        final boolean onFire;
        final DyeColor woolColor;
        @Nullable final ResourceLocation villagerType;
        @Nullable final ResourceLocation villagerProfession;
        final int villagerLevel;
        int prepMask;
        int partsMask;
        final Map<UUID, PartEntry> partsBySubLevel = new HashMap<>();
        final Map<UUID, AABB> localBoxesBySubLevel = new HashMap<>();
        final Map<String, Matrix4f> liveTorsoBonePoses = new ConcurrentHashMap<>();
        @Nullable UUID torsoSubLevelId;
        @Nullable OrganPhysicsSimulation.OrganState organState;

        ClientSableSession(SableRagdollSyncPayload p, CarcassSpecies species) {
            this.sessionId = p.sessionId();
            this.sourceEntityUuid = p.sourceEntityUuid();
            this.sourceEntityId = p.sourceEntityId();
            this.species = species;
            this.isBaby = p.isBaby();
            this.onFire = p.onFire();
            this.woolColor = DyeColor.byId(p.woolColorId());
            this.villagerType = !p.villagerType().isEmpty() ? ResourceLocation.tryParse(p.villagerType()) : null;
            this.villagerProfession = !p.villagerProfession().isEmpty() ? ResourceLocation.tryParse(p.villagerProfession()) : null;
            this.villagerLevel = p.villagerLevel();
            updateFrom(p);
        }

        void updateFrom(SableRagdollSyncPayload p) {
            this.prepMask = p.prepMask();
            this.partsMask = p.partsMask();
            this.partsBySubLevel.clear();
            this.torsoSubLevelId = null;
            for (PartEntry e : p.parts()) {
                this.partsBySubLevel.put(e.partSubLevelId(), e);
                if (e.isTorso() && this.torsoSubLevelId == null) {
                    this.torsoSubLevelId = e.partSubLevelId();
                }
            }
        }
    }

    private static final Map<UUID, ClientSableSession> BY_SESSION = new ConcurrentHashMap<>();
    private static final Map<UUID, ClientSableSession> BY_PART_SUBLEVEL = new ConcurrentHashMap<>();
    private static final Map<UUID, ClientSableSession> BY_SOURCE_UUID = new ConcurrentHashMap<>();
    private static final Map<Integer, ClientSableSession> BY_SOURCE_ID = new ConcurrentHashMap<>();

    // Zero-gap spawn hold: keep source mob rendered until the first Sable part actually renders
    private static final Map<UUID, Long> PENDING_ZERO_GAP_UNTIL = new ConcurrentHashMap<>();
    private static final Set<UUID> RENDERED_SOURCE_UUIDS = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static boolean cameraLocked;
    private static boolean requireUseKeyRelease;
    private static LockMode lockMode = LockMode.NONE;
    @Nullable private static ClientSableSession activeSession;
    @Nullable private static UUID lockedPartSubLevelId;
    @Nullable private static PartEntry lockedPartEntry;
    @Nullable private static PartSpec lockedPartSpec;
    private static boolean lockedIsExtraLimb;
    @Nullable private static PrepZoneSpec lockedPrepZone;
    @Nullable private static Vec3 targetWorldHit;
    private static float lockedMinNdcX = -0.20F;
    private static float lockedMaxNdcX = 0.20F;
    private static float lockedMinNdcY = -0.18F;
    private static float lockedMaxNdcY = 0.18F;

    @Nullable private static ClientSableSession hoveredSession;
    @Nullable private static UUID hoveredPartSubLevelId;
    @Nullable private static PartEntry hoveredPartEntry;
    @Nullable private static PartSpec hoveredPartSpec;
    private static boolean hoveredIsExtraLimb;
    @Nullable private static PrepZoneSpec hoveredPrepZone;
    private static boolean hoveredIsSeveredPiece;
    @Nullable private static String activeHudLabel;
    private static int activeHudRgb = 0xFFF2CC;

    private static float strokePixels;
    private static float cutProgress;
    private static float prevCutProgress;
    private static float prepProgress;
    private static float prevPrepProgress;
    private static float skinPrecision = 1.0F;
    private static float turnDragAccumX;
    private static float turnDragAccumY;
    private static long lastPushSentTick = -100L;

    private static float cursorNdcX;
    private static float cursorNdcY;
    private static float prevCursorNdcX;
    private static float prevCursorNdcY;
    private static float targetCursorNdcX;
    private static float targetCursorNdcY;

    private static float reachBlend;
    private static float prevReachBlend;
    private static float sawOffset;
    private static float prevSawOffset;
    private static float recoilPitch;
    private static float prevRecoilPitch;
    private static float recoilPitchVel;
    private static float recoilRoll;
    private static float prevRecoilRoll;
    private static float recoilRollVel;

    private static int actionCooldownTicks;
    private static int lastCutBloodMilestone;
    private static int lastCutAudioStep;
    private static int lastCutBoneMilestone;
    private static int lastSkinSprayMilestone;
    private static int lastFasciaSnapIndex = -1;
    private static boolean lockedJointActive;
    private static float upwardEscapePx;
    private static double lastSkinDx;
    private static double lastSkinDy;
    private static float lastTurnPushRight;
    private static float lastTurnPushFwd;
    private static float turnDragProgress;
    @Nullable private static Vec3 localCursorTorsoHit;

    // Directional slice minigame state (projected from live 3D corpse orientation)
    private static float sliceGuideAngleRad = Mth.HALF_PI;
    private static boolean slicePassFlip;
    private static float slicePassProgress;
    private static float sliceAlignment;
    private static float slicePressure;
    private static float sliceMotionScreenX;
    private static float sliceMotionScreenY;

    private static final DustParticleOptions SCRAPE_DROPLET =
            new DustParticleOptions(new Vector3f(0.84F, 0.24F, 0.22F), 0.50F);

    private SableClientButcheryController() {
    }

    public static void handleSync(SableRagdollSyncPayload payload) {
        CarcassSpecies species = MobCarcassCatalog.getById(payload.speciesId());
        if (species == null) {
            return;
        }
        if (payload.removed()) {
            ClientSableSession old = BY_SESSION.remove(payload.sessionId());
            if (old != null) {
                for (UUID pid : old.partsBySubLevel.keySet()) {
                    BY_PART_SUBLEVEL.remove(pid, old);
                }
                BY_SOURCE_UUID.remove(old.sourceEntityUuid, old);
                BY_SOURCE_ID.remove(old.sourceEntityId, old);
                PENDING_ZERO_GAP_UNTIL.remove(old.sourceEntityUuid);
                RENDERED_SOURCE_UUIDS.remove(old.sourceEntityUuid);
                if (activeSession == old) {
                    unlockCamera();
                }
            }
            return;
        }

        ClientSableSession existing = BY_SESSION.get(payload.sessionId());
        boolean isNew = (existing == null);
        if (existing == null) {
            existing = new ClientSableSession(payload, species);
            BY_SESSION.put(payload.sessionId(), existing);
        } else {
            for (UUID oldPid : existing.partsBySubLevel.keySet()) {
                BY_PART_SUBLEVEL.remove(oldPid, existing);
            }
            existing.updateFrom(payload);
        }

        for (UUID pid : existing.partsBySubLevel.keySet()) {
            BY_PART_SUBLEVEL.put(pid, existing);
        }
        if (payload.sourceEntityUuid().getMostSignificantBits() != 0L || payload.sourceEntityUuid().getLeastSignificantBits() != 0L) {
            BY_SOURCE_UUID.put(payload.sourceEntityUuid(), existing);
        }
        if (payload.sourceEntityId() > 0) {
            BY_SOURCE_ID.put(payload.sourceEntityId(), existing);
        }

        if (isNew && !RENDERED_SOURCE_UUIDS.contains(payload.sourceEntityUuid())) {
            Minecraft mc = Minecraft.getInstance();
            long now = mc.level != null ? mc.level.getGameTime() : 0L;
            PENDING_ZERO_GAP_UNTIL.put(payload.sourceEntityUuid(), now + ZERO_GAP_HOLD_TICKS);
        }
    }

    public static boolean shouldKeepSourceVisible(@Nullable Entity entity) {
        if (entity == null || !entity.level().isClientSide()) {
            return false;
        }
        UUID uuid = entity.getUUID();
        if (RENDERED_SOURCE_UUIDS.contains(uuid)) {
            return false;
        }
        Long deadline = PENDING_ZERO_GAP_UNTIL.get(uuid);
        if (deadline == null) {
            return false;
        }
        if (entity.level().getGameTime() < deadline) {
            return true;
        }
        PENDING_ZERO_GAP_UNTIL.remove(uuid);
        return false;
    }

    public static void onPartRendered(MobRagdollPartBlockEntity blockEntity) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session != null) {
            RENDERED_SOURCE_UUIDS.add(session.sourceEntityUuid);
            PENDING_ZERO_GAP_UNTIL.remove(session.sourceEntityUuid);
            UUID subId = resolvePartSubLevelId(blockEntity, session);
            if (subId != null) {
                float hx = Math.max(0.08F, blockEntity.xSize() * 0.5F);
                float hy = Math.max(0.08F, blockEntity.ySize() * 0.5F);
                float hz = Math.max(0.08F, blockEntity.zSize() * 0.5F);
                session.localBoxesBySubLevel.put(subId, new AABB(
                        0.5D - hx, 0.5D - hy, 0.5D - hz,
                        0.5D + hx, 0.5D + hy, 0.5D + hz
                ));
            }
        } else if (blockEntity.sourceEntityId() != null) {
            RENDERED_SOURCE_UUIDS.add(blockEntity.sourceEntityId());
            PENDING_ZERO_GAP_UNTIL.remove(blockEntity.sourceEntityId());
        } else if (blockEntity.ragdollIdentity().source() != null) {
            RENDERED_SOURCE_UUIDS.add(blockEntity.ragdollIdentity().source());
            PENDING_ZERO_GAP_UNTIL.remove(blockEntity.ragdollIdentity().source());
        }
    }

    public static void applySyncedVillagerData(MobRagdollPartBlockEntity blockEntity, LivingEntity fallback) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session == null) {
            return;
        }
        if (fallback instanceof Sheep sheep) {
            sheep.setColor(session.woolColor);
            sheep.setSheared(session.prepMask == 0);
        }
        if (!(fallback instanceof VillagerDataHolder holder)) {
            return;
        }
        if (session.villagerType == null && session.villagerProfession == null) {
            return;
        }
        VillagerType vType = session.villagerType != null
                ? BuiltInRegistries.VILLAGER_TYPE.getOptional(session.villagerType).orElse(holder.getVillagerData().getType())
                : holder.getVillagerData().getType();
        VillagerProfession vProf = session.villagerProfession != null
                ? BuiltInRegistries.VILLAGER_PROFESSION.getOptional(session.villagerProfession).orElse(holder.getVillagerData().getProfession())
                : holder.getVillagerData().getProfession();
        int level = Mth.clamp(session.villagerLevel, 1, 5);
        holder.setVillagerData(new VillagerData(vType, vProf, level));
    }

    public static boolean isVillagerFlayed(MobRagdollPartBlockEntity blockEntity) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session == null) {
            return false;
        }
        String spId = session.species.id;
        return ("villager".equals(spId) || "zombie_villager".equals(spId))
                && session.prepMask != session.species.allPrepMask();
    }

    public static ResourceLocation resolveSkinnedTexture(
            MobRagdollPartBlockEntity blockEntity,
            ResourceLocation originalTex
    ) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session == null) {
            return originalTex;
        }
        String spId = session.species.id;
        boolean isVillager = "villager".equals(spId) || "zombie_villager".equals(spId);
        ResourceLocation baseTex = isVillager ? session.species.defaultTexture : originalTex;
        return DynamicSkinnedTextureCompositor.getOrBuildSableTexture(
                session.species,
                baseTex,
                session.prepMask,
                session.isBaby,
                session.villagerType,
                session.villagerProfession,
                session.villagerLevel
        );
    }

    @Nullable
    private static ClientSableSession findSessionForBlockEntity(MobRagdollPartBlockEntity blockEntity) {
        UUID owner = blockEntity.ragdollIdentity().owner();
        if (owner != null) {
            ClientSableSession s = BY_SESSION.get(owner);
            if (s != null) {
                return s;
            }
        }
        UUID limb = blockEntity.ragdollIdentity().limb();
        if (limb != null) {
            ClientSableSession s = BY_PART_SUBLEVEL.get(limb);
            if (s != null) {
                return s;
            }
        }
        if (blockEntity.sourceEntityNetworkId() > 0) {
            ClientSableSession s = BY_SOURCE_ID.get(blockEntity.sourceEntityNetworkId());
            if (s != null) {
                return s;
            }
        }
        if (blockEntity.sourceEntityId() != null) {
            return BY_SOURCE_UUID.get(blockEntity.sourceEntityId());
        }
        return null;
    }

    public static void tick(Minecraft mc) {
        prevCursorNdcX = cursorNdcX;
        prevCursorNdcY = cursorNdcY;
        prevReachBlend = reachBlend;
        prevSawOffset = sawOffset;
        prevCutProgress = cutProgress;
        prevPrepProgress = prepProgress;
        prevRecoilPitch = recoilPitch;
        prevRecoilRoll = recoilRoll;

        sawOffset *= 0.70F;
        if (Math.abs(sawOffset) < 0.001F) {
            sawOffset = 0.0F;
        }
        sliceMotionScreenX *= 0.72F;
        sliceMotionScreenY *= 0.72F;
        slicePressure = Math.max(0.0F, slicePressure - 0.10F);
        sliceAlignment = Mth.lerp(0.18F, sliceAlignment, 0.0F);
        cursorNdcX = Mth.lerp(0.55F, cursorNdcX, targetCursorNdcX);
        cursorNdcY = Mth.lerp(0.55F, cursorNdcY, targetCursorNdcY);
        reachBlend = Mth.lerp(0.30F, reachBlend, cameraLocked ? 1.0F : 0.0F);
        if (!cameraLocked && reachBlend < 0.01F) {
            reachBlend = 0.0F;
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

        if (mc.level == null || mc.player == null) {
            unlockCamera();
            clearHover();
            requireUseKeyRelease = false;
            return;
        }
        if (mc.screen != null || !mc.mouseHandler.isMouseGrabbed() || !mc.options.keyUse.isDown()) {
            requireUseKeyRelease = false;
        }

        long now = mc.level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = PENDING_ZERO_GAP_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            if (now >= it.next().getValue()) {
                it.remove();
            }
        }

        if (cameraLocked) {
            if (!isLockStillValid(mc)) {
                unlockCamera();
            } else {
                refreshLockedPartTarget(mc);
                if (!cameraLocked) {
                    tickSableOrgans(mc);
                    return;
                }
                updateLockedSpatialBounds(mc);
                updateSliceGuideAngle(mc);
                updateLockedHud();
                tickSableOrgans(mc);
                return;
            }
        }

        tickSableOrgans(mc);
        updateHoverFromCrosshair(mc);
    }

    private static void tickSableOrgans(Minecraft mc) {
        if (mc.level == null || BY_SESSION.isEmpty()) {
            return;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
        if (container == null) {
            return;
        }
        OrganPhysicsSimulation.SurfaceHeightQuery query = (x, y, z) ->
                OrganPhysicsSimulation.sampleSurfaceY(mc.level, x, y, z);

        for (ClientSableSession session : BY_SESSION.values()) {
            if (session.prepMask != 0 || session.torsoSubLevelId == null || !isTorsoOpened(session)) {
                session.organState = null;
                continue;
            }
            if (!OrganPhysicsSimulation.isOrganicTissue(session.species.tissueType)) {
                session.organState = null;
                continue;
            }
            SubLevel torsoSub = container.getSubLevel(session.torsoSubLevelId);
            if (!(torsoSub instanceof ClientSubLevel cSub) || cSub.isRemoved()) {
                continue;
            }
            float totalScale = session.species.visualScale * (session.isBaby ? 0.55F : 1.0F);
            if (session.organState == null) {
                session.organState = new OrganPhysicsSimulation.OrganState(
                        session.species.massScale, totalScale, session.partsMask, 0);
            }
            Matrix4f bodyToWorld = buildSubLevelCenterToWorldMatrix(cSub);
            boolean humanoid = DeathRestPose.usesHumanoidOrientation(session.species.rigType);
            boolean playerSawing = cameraLocked && activeSession == session && lockMode == LockMode.KNIFE_CUT;
            session.organState.step(
                    bodyToWorld,
                    session.species.massScale,
                    humanoid,
                    totalScale,
                    session.partsMask,
                    0,
                    0.0F,
                    0.0F,
                    playerSawing,
                    query
            );
        }
    }

    private static Matrix4f buildSubLevelCenterToWorldMatrix(ClientSubLevel sub) {
        BlockPos centerBlock = sub.getPlot().getCenterBlock();
        Vec3 c = Vec3.atCenterOf(centerBlock);
        Vec3 p0 = sub.logicalPose().transformPosition(c);
        Vec3 px = sub.logicalPose().transformPosition(c.add(1.0D, 0.0D, 0.0D)).subtract(p0);
        Vec3 py = sub.logicalPose().transformPosition(c.add(0.0D, 1.0D, 0.0D)).subtract(p0);
        Vec3 pz = sub.logicalPose().transformPosition(c.add(0.0D, 0.0D, 1.0D)).subtract(p0);
        return new Matrix4f(
                (float) px.x, (float) px.y, (float) px.z, 0.0F,
                (float) py.x, (float) py.y, (float) py.z, 0.0F,
                (float) pz.x, (float) pz.y, (float) pz.z, 0.0F,
                (float) p0.x, (float) p0.y, (float) p0.z, 1.0F
        );
    }

    private static void updateHoverFromCrosshair(Minecraft mc) {
        clearHover();
        if (mc.screen != null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult bhr)) {
            return;
        }
        if (!(mc.level.getBlockEntity(bhr.getBlockPos()) instanceof MobRagdollPartBlockEntity part)) {
            return;
        }

        Vec3 worldPos = projectHitWorldPos(mc, bhr, part);
        if (worldPos == null || mc.player.getEyePosition().distanceToSqr(worldPos) > HOVER_REACH_SQ) {
            return;
        }

        ClientSableSession session = findSessionForBlockEntity(part);
        UUID subId = resolvePartSubLevelId(part, session);
        if (session == null && subId != null) {
            session = BY_PART_SUBLEVEL.get(subId);
        }
        if (session == null) {
            return;
        }

        PartEntry entry = subId != null ? session.partsBySubLevel.get(subId) : null;
        if (part.ragdollIdentity().severed() || (entry != null && entry.severed())) {
            hoveredSession = session;
            hoveredPartSubLevelId = subId;
            hoveredPartEntry = entry;
            hoveredIsSeveredPiece = true;
            PartSpec ps = entry != null && entry.partOrdinal() >= 0 ? session.species.getPart(entry.partOrdinal()) : null;
            String partName = ps != null
                    ? Component.translatable(ps.langKey).getString()
                    : Component.translatable(session.species.getDisplayNameLangKey()).getString();
            activeHudLabel = Component.translatable("hud.realisticbutchery.collect_piece", partName).getString();
            activeHudRgb = 0xFFA8F0A8;
            targetWorldHit = worldPos;
            return;
        }

        hoveredSession = session;
        hoveredPartSubLevelId = subId != null ? subId : session.torsoSubLevelId;
        hoveredPartEntry = entry;
        targetWorldHit = worldPos;

        if (session.prepMask != 0) {
            PrepZoneSpec zone = pickPrepZoneAlongBlockRay(mc, session, bhr, subId, worldPos);
            hoveredPrepZone = zone;
            if (mc.player.getMainHandItem().isEmpty() && mc.player.isShiftKeyDown()) {
                activeHudLabel = mc.player.isShiftKeyDown()
                        ? Component.translatable("hud.realisticbutchery.turn_body").getString()
                        : (zone != null ? Component.translatable(zone.langKey).getString() : null);
                activeHudRgb = mc.player.isShiftKeyDown() ? 0xFFD8CCB8 : 0xFFF2CC;
            } else {
                activeHudLabel = zone != null ? Component.translatable(zone.langKey).getString() : null;
                activeHudRgb = 0xFFF2CC;
            }
        } else {
            boolean isExtraLimb = entry != null && !entry.isTorso() && entry.partOrdinal() < 0;
            hoveredIsExtraLimb = isExtraLimb;
            PartSpec partSpec = isExtraLimb ? null : pickPartAlongCrosshair(mc, session, entry, subId);
            hoveredPartSpec = partSpec;
            if (mc.player.getMainHandItem().isEmpty()) {
                activeHudLabel = Component.translatable("hud.realisticbutchery.turn_body").getString();
                activeHudRgb = 0xFFD8CCB8;
            } else if (isExtraLimb) {
                activeHudLabel = formatExtraLimbLabel(entry.partName());
                activeHudRgb = 0xFFF2CC;
            } else if (entry != null && entry.isTorso() && partSpec == null && hasRemainingOuterParts(session)) {
                activeHudLabel = Component.translatable("hud.realisticbutchery.sever_limbs_first").getString();
                activeHudRgb = 0xFFFF9858;
            } else {
                activeHudLabel = partSpec != null ? Component.translatable(partSpec.langKey).getString() : null;
                activeHudRgb = 0xFFF2CC;
            }
        }

        // Enter camera lock when player holds Right-Click on a valid target (require RMB release after completing a task)
        boolean emptyShiftTurn = mc.player.getMainHandItem().isEmpty() && mc.player.isShiftKeyDown();
        if (mc.options.keyUse.isDown() && !requireUseKeyRelease && actionCooldownTicks == 0
                && (!mc.player.isShiftKeyDown() || emptyShiftTurn)) {
            LockMode desired = determineLockMode(mc.player.getMainHandItem(), session, emptyShiftTurn);
            boolean validTarget = switch (desired) {
                case KNIFE_CUT -> hoveredIsExtraLimb
                        || (hoveredPartSpec != null && (!hoveredPartSpec.isBody || !hasRemainingOuterParts(session)));
                case KNIFE_SKIN, PREP_HAND_SHEARS -> hoveredPrepZone != null;
                case EMPTY_TURN -> true;
                default -> false;
            };
            if (desired != LockMode.NONE && validTarget) {
                enterCameraLock(mc, desired, session, hoveredPartSubLevelId, entry, hoveredPartSpec, hoveredIsExtraLimb, hoveredPrepZone, worldPos);
            }
        }
    }

    private static LockMode determineLockMode(ItemStack mainStack, ClientSableSession session, boolean shiftPressed) {
        if (mainStack.is(Items.LEAD)) {
            return LockMode.NONE;
        }
        CarcassSpecies.PrepType pt = session.species.prepType;
        boolean sharp = ButcheryWeapons.isSharpWeapon(mainStack);
        boolean shears = mainStack.getItem() instanceof ShearsItem;
        if (session.prepMask == 0) {
            if (sharp) {
                return LockMode.KNIFE_CUT;
            }
            if (mainStack.isEmpty()) {
                return LockMode.EMPTY_TURN;
            }
            return LockMode.NONE;
        }
        if (mainStack.isEmpty()) {
            if (shiftPressed || !session.species.hasPrepStage()) {
                return LockMode.EMPTY_TURN;
            }
            return LockMode.PREP_HAND_SHEARS;
        }
        if (sharp && (pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL)) {
            return LockMode.KNIFE_SKIN;
        }
        if (shears && (pt == CarcassSpecies.PrepType.WOOL || pt == CarcassSpecies.PrepType.MUSHROOMS || pt == CarcassSpecies.PrepType.PUMPKIN)) {
            return LockMode.PREP_HAND_SHEARS;
        }
        return LockMode.NONE;
    }

    private static void enterCameraLock(
            Minecraft mc,
            LockMode mode,
            ClientSableSession session,
            @Nullable UUID partSubId,
            @Nullable PartEntry entry,
            @Nullable PartSpec partSpec,
            boolean isExtraLimb,
            @Nullable PrepZoneSpec prepZone,
            Vec3 hitPos
    ) {
        if (partSubId == null) {
            return;
        }
        cameraLocked = true;
        lockMode = mode;
        activeSession = session;
        lockedPartSubLevelId = partSubId;
        lockedPartEntry = entry;
        lockedPartSpec = isExtraLimb ? null : partSpec;
        lockedIsExtraLimb = isExtraLimb;
        lockedPrepZone = prepZone;
        targetWorldHit = hitPos;

        strokePixels = 0.0F;
        cutProgress = 0.0F;
        prevCutProgress = 0.0F;
        prepProgress = 0.0F;
        prevPrepProgress = 0.0F;
        skinPrecision = 1.0F;
        turnDragAccumX = 0.0F;
        turnDragAccumY = 0.0F;
        turnDragProgress = 0.0F;
        lastTurnPushRight = 0.0F;
        lastTurnPushFwd = 0.0F;
        lastCutBloodMilestone = 0;
        lastCutAudioStep = 0;
        lastCutBoneMilestone = 0;
        lastSkinSprayMilestone = 0;
        lastFasciaSnapIndex = -1;
        lockedJointActive = (mode == LockMode.KNIFE_CUT);
        upwardEscapePx = 0.0F;
        lastSkinDx = 0.0D;
        lastSkinDy = 0.0D;
        localCursorTorsoHit = null;
        slicePassFlip = false;
        slicePassProgress = 0.0F;
        sliceAlignment = 0.0F;
        slicePressure = 0.0F;
        sliceMotionScreenX = 0.0F;
        sliceMotionScreenY = 0.0F;
        refreshLockedPartTarget(mc);
        updateLockedSpatialBounds(mc);
        float initX = (lockedMinNdcX + lockedMaxNdcX) * 0.5F;
        float initY = (lockedMinNdcY + lockedMaxNdcY) * 0.5F;
        cursorNdcX = initX;
        cursorNdcY = initY;
        prevCursorNdcX = initX;
        prevCursorNdcY = initY;
        targetCursorNdcX = initX;
        targetCursorNdcY = initY;
        updateSliceGuideAngle(mc);
        updateLockedHud();
    }

    private static void updateSliceGuideAngle(Minecraft mc) {
        if (!cameraLocked || activeSession == null || lockMode != LockMode.KNIFE_CUT
                || lockedPartSubLevelId == null || mc.level == null) {
            return;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
        if (container == null || !(container.getSubLevel(lockedPartSubLevelId) instanceof ClientSubLevel cSub) || cSub.isRemoved()) {
            return;
        }
        BlockPos center = cSub.getPlot().getCenterBlock();
        Vec3 c = Vec3.atCenterOf(center);
        Vec3 p0 = cSub.logicalPose().transformPosition(c);
        // Project the part's anatomical cross-seam axis (local X for limbs/head/loin, local Z for ribs) onto screen space
        boolean useZAxis = lockedPartSpec != null && (lockedPartSpec.boneName.startsWith("ribs_")
                || lockedPartSpec.boneName.startsWith("breast_")
                || lockedPartSpec.boneName.startsWith("gunpowder_"));
        Vec3 pAxis = cSub.logicalPose().transformPosition(useZAxis ? c.add(0.0D, 0.0D, 1.0D) : c.add(1.0D, 0.0D, 0.0D));
        Vec3 worldAxis = pAxis.subtract(p0);
        if (worldAxis.lengthSqr() < 1.0E-5D) {
            return;
        }
        worldAxis = worldAxis.normalize();

        Camera cam = mc.gameRenderer.getMainCamera();
        Vector3f left3 = cam.getLeftVector();
        Vector3f up3 = cam.getUpVector();
        Vec3 camRight = new Vec3(-left3.x(), -left3.y(), -left3.z());
        Vec3 camDown = new Vec3(-up3.x(), -up3.y(), -up3.z());

        double sx = worldAxis.dot(camRight);
        double sy = worldAxis.dot(camDown);
        if (Math.hypot(sx, sy) < 0.12D) {
            sx = 0.707D;
            sy = 0.707D;
        }
        float baseAngle = (float) Math.atan2(sy, sx);
        sliceGuideAngleRad = slicePassFlip ? (baseAngle + Mth.PI) : baseAngle;
    }

    private static boolean isLockStillValid(Minecraft mc) {
        if (!cameraLocked || activeSession == null || lockedPartSubLevelId == null) {
            return false;
        }
        if (mc.screen != null || !mc.mouseHandler.isMouseGrabbed() || !mc.options.keyUse.isDown()) {
            return false;
        }
        if (!BY_SESSION.containsKey(activeSession.sessionId)) {
            return false;
        }
        ItemStack stack = mc.player.getMainHandItem();
        boolean sharp = ButcheryWeapons.isSharpWeapon(stack);
        boolean shears = stack.getItem() instanceof ShearsItem;
        CarcassSpecies.PrepType pt = activeSession.species.prepType;

        boolean validItem = switch (lockMode) {
            case KNIFE_CUT -> sharp && activeSession.prepMask == 0;
            case KNIFE_SKIN -> sharp && activeSession.prepMask != 0
                    && (pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL);
            case PREP_HAND_SHEARS -> (stack.isEmpty() || shears) && activeSession.prepMask != 0;
            case EMPTY_TURN -> stack.isEmpty();
            default -> false;
        };
        if (!validItem) {
            return false;
        }
        if (targetWorldHit != null && mc.player.getEyePosition().distanceToSqr(targetWorldHit) > LOCK_REACH_SQ) {
            return false;
        }
        return true;
    }

    private static void refreshLockedPartTarget(Minecraft mc) {
        if (mc.level == null || activeSession == null || lockedPartSubLevelId == null) {
            return;
        }
        if (lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) {
            if (lockedPrepZone == null || (activeSession.prepMask & (1 << lockedPrepZone.index)) == 0) {
                unlockCamera();
                return;
            }
        } else if (lockMode == LockMode.KNIFE_CUT) {
            PartEntry latest = activeSession.partsBySubLevel.get(lockedPartSubLevelId);
            if (latest == null || latest.severed()) {
                unlockCamera();
                return;
            }
            lockedPartEntry = latest;
            if (!lockedIsExtraLimb) {
                if (lockedPartSpec == null || (activeSession.partsMask & (1 << lockedPartSpec.index)) == 0) {
                    unlockCamera();
                    return;
                }
            }
        }

        SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
        if (container == null) {
            return;
        }

        // Anchor world target strictly to the locked bone/part's live 3D center
        if ((lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) && lockedPrepZone != null
                && activeSession.torsoSubLevelId != null
                && container.getSubLevel(activeSession.torsoSubLevelId) instanceof ClientSubLevel tSub
                && !tSub.isRemoved()) {
            Matrix4f boneToSub = activeSession.liveTorsoBonePoses.get(lockedPrepZone.boneName);
            if (boneToSub != null) {
                Matrix4f subToWorld = buildSubLevelBlockOriginToWorldMatrix(tSub, tSub.getPlot().getCenterBlock());
                Vec3 wPos = transformPoint(subToWorld, transformPoint(boneToSub, Vec3.ZERO));
                if (Double.isFinite(wPos.x) && Double.isFinite(wPos.y) && Double.isFinite(wPos.z)) {
                    targetWorldHit = wPos;
                    return;
                }
            }
        } else if (lockMode == LockMode.KNIFE_CUT && lockedPartEntry != null && lockedPartEntry.isTorso()
                && lockedPartSpec != null
                && container.getSubLevel(lockedPartSubLevelId) instanceof ClientSubLevel tSub
                && !tSub.isRemoved()) {
            Matrix4f boneToSub = activeSession.liveTorsoBonePoses.get(lockedPartSpec.boneName);
            if (boneToSub == null && lockedPartSpec.isBody) {
                boneToSub = activeSession.liveTorsoBonePoses.get("body_core");
            }
            if (boneToSub != null) {
                Matrix4f subToWorld = buildSubLevelBlockOriginToWorldMatrix(tSub, tSub.getPlot().getCenterBlock());
                Vec3 wPos = transformPoint(subToWorld, transformPoint(boneToSub, Vec3.ZERO));
                if (Double.isFinite(wPos.x) && Double.isFinite(wPos.y) && Double.isFinite(wPos.z)) {
                    targetWorldHit = wPos;
                    return;
                }
            }
        }

        SubLevel sub = container.getSubLevel(lockedPartSubLevelId);
        if (sub != null && !sub.isRemoved()) {
            try {
                Vec3 center = sub.logicalPose().transformPosition(Vec3.atCenterOf(sub.getPlot().getCenterBlock()));
                if (Double.isFinite(center.x) && Double.isFinite(center.y) && Double.isFinite(center.z)) {
                    targetWorldHit = center;
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void updateLockedSpatialBounds(Minecraft mc) {
        if (!cameraLocked || activeSession == null || lockMode == LockMode.EMPTY_TURN || targetWorldHit == null) {
            lockedMinNdcX = -0.45F;
            lockedMaxNdcX = 0.45F;
            lockedMinNdcY = -0.38F;
            lockedMaxNdcY = 0.38F;
            return;
        }
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 camPos = cam.getPosition();
        Vector3f look3 = cam.getLookVector();
        Vector3f left3 = cam.getLeftVector();
        Vector3f up3 = cam.getUpVector();
        Vec3 forward = new Vec3(look3.x(), look3.y(), look3.z()).normalize();
        Vec3 right = new Vec3(-left3.x(), -left3.y(), -left3.z()).normalize();
        Vec3 up = new Vec3(up3.x(), up3.y(), up3.z()).normalize();

        Vec3 delta = targetWorldHit.subtract(camPos);
        double depth = Math.max(0.35D, delta.dot(forward));
        double vx = delta.dot(right);
        double vy = delta.dot(up);

        double tanHalfY = Math.tan(Math.toRadians(ClientButcheryGestureController.getLastWorldFovDeg() * 0.5D));
        double aspect = (double) Math.max(1, mc.getWindow().getWidth()) / (double) Math.max(1, mc.getWindow().getHeight());

        float cx = Mth.clamp((float) (vx / Math.max(0.05D, depth * aspect * tanHalfY)), -0.42F, 0.42F);
        float cy = Mth.clamp((float) (-vy / Math.max(0.05D, depth * tanHalfY)), -0.36F, 0.34F);

        float radius = 0.16F;
        float scale = getCinematicScale();
        if (lockMode == LockMode.KNIFE_CUT && lockedPartSpec != null) {
            radius = Math.max(0.09F, Math.max(lockedPartSpec.boneHalfW, Math.max(lockedPartSpec.boneHalfH, lockedPartSpec.boneHalfD)) * scale);
        } else if ((lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) && lockedPrepZone != null) {
            radius = Math.max(0.09F, Math.max(lockedPrepZone.boneHalfW, Math.max(lockedPrepZone.boneHalfH, lockedPrepZone.boneHalfD)) * scale);
        } else if (lockedPartSubLevelId != null) {
            AABB localBox = activeSession.localBoxesBySubLevel.get(lockedPartSubLevelId);
            if (localBox != null) {
                radius = (float) Math.max(0.09D, Math.max(localBox.getXsize(), Math.max(localBox.getYsize(), localBox.getZsize())) * 0.5D);
            }
        }

        float halfY = Mth.clamp((float) ((radius * 1.15D) / Math.max(0.08D, depth * tanHalfY)), 0.09F, 0.20F);
        float halfX = Mth.clamp((float) ((radius * 1.15D) / Math.max(0.08D, depth * aspect * tanHalfY)), 0.09F, 0.22F);

        lockedMinNdcX = Mth.clamp(cx - halfX, -0.56F, 0.56F);
        lockedMaxNdcX = Mth.clamp(cx + halfX, -0.56F, 0.56F);
        lockedMinNdcY = Mth.clamp(cy - halfY, -0.48F, 0.42F);
        lockedMaxNdcY = Mth.clamp(cy + halfY, -0.48F, 0.42F);
        targetCursorNdcX = Mth.clamp(targetCursorNdcX, lockedMinNdcX, lockedMaxNdcX);
        targetCursorNdcY = Mth.clamp(targetCursorNdcY, lockedMinNdcY, lockedMaxNdcY);
    }

    private record PrepHit(PrepZoneSpec zone, Vec3 worldPos) {
    }

    private record TorsoPartHit(PartSpec part, Vec3 subLevelHit) {
    }

    @Nullable
    private static PrepZoneSpec pickPrepZoneAlongBlockRay(
            Minecraft mc,
            ClientSableSession session,
            BlockHitResult bhr,
            @Nullable UUID hitSubId,
            Vec3 fallbackWorldPos
    ) {
        if (mc.level != null && session.torsoSubLevelId != null) {
            SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
            if (container != null && container.getSubLevel(session.torsoSubLevelId) instanceof ClientSubLevel tSub && !tSub.isRemoved()) {
                Vec3 eye = mc.player.getEyePosition(1.0F);
                Vec3 end = eye.add(mc.player.getLookAngle().scale(6.0D));
                PrepHit hit = pickPrepZoneAlongWorldRay(session, tSub, eye, end);
                if (hit != null) {
                    return hit.zone();
                }
            }
        }
        return findFirstRemainingPrepZone(session);
    }

    @Nullable
    private static PrepHit pickPrepZoneAlongWorldRay(
            ClientSableSession session,
            ClientSubLevel torsoSub,
            Vec3 worldRayStart,
            Vec3 worldRayEnd
    ) {
        if (session.prepMask == 0 || session.liveTorsoBonePoses.isEmpty()) {
            PrepZoneSpec first = findFirstRemainingPrepZone(session);
            return first != null ? new PrepHit(first, worldRayStart.lerp(worldRayEnd, 0.35D)) : null;
        }
        BlockPos centerBlock = torsoSub.getPlot().getCenterBlock();
        Matrix4f subToWorld = buildSubLevelBlockOriginToWorldMatrix(torsoSub, centerBlock);
        Matrix4f worldToSub = new Matrix4f(subToWorld).invert();
        Vec3 subStart = transformPoint(worldToSub, worldRayStart);
        Vec3 subEnd = transformPoint(worldToSub, worldRayEnd);

        PrepZoneSpec bestZone = null;
        Vec3 bestWorldHit = null;
        double bestDistSq = Double.MAX_VALUE;

        for (PrepZoneSpec zone : session.species.prepZones()) {
            if ((session.prepMask & zone.bit) == 0) {
                continue;
            }
            Matrix4f boneToSub = session.liveTorsoBonePoses.get(zone.boneName);
            if (boneToSub == null || Math.abs(boneToSub.determinant()) < 1.0E-8F) {
                continue;
            }
            Matrix4f subToBone = new Matrix4f(boneToSub).invert();
            Vec3 bStart = transformPoint(subToBone, subStart);
            Vec3 bEnd = transformPoint(subToBone, subEnd);
            AABB box = zone.getBoneLocalAABB(0.055F);
            Optional<Vec3> clip = box.clip(bStart, bEnd);
            if (clip.isPresent()) {
                Vec3 sHit = transformPoint(boneToSub, clip.get());
                Vec3 wHit = transformPoint(subToWorld, sHit);
                double dSq = wHit.distanceToSqr(worldRayStart);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    bestZone = zone;
                    bestWorldHit = wHit;
                }
            }
        }
        if (bestZone != null) {
            return new PrepHit(bestZone, bestWorldHit);
        }
        // Nearest remaining prep zone center to the crosshair ray
        PrepZoneSpec nearest = null;
        Vec3 nearestWorld = null;
        double bestRayDistSq = Double.MAX_VALUE;
        Vec3 rayDir = worldRayEnd.subtract(worldRayStart).normalize();
        for (PrepZoneSpec zone : session.species.prepZones()) {
            if ((session.prepMask & zone.bit) == 0) {
                continue;
            }
            Matrix4f boneToSub = session.liveTorsoBonePoses.get(zone.boneName);
            if (boneToSub == null) {
                continue;
            }
            Vec3 wCenter = transformPoint(subToWorld, transformPoint(boneToSub, Vec3.ZERO));
            Vec3 toCenter = wCenter.subtract(worldRayStart);
            double projLen = Math.max(0.0D, toCenter.dot(rayDir));
            double perpSq = toCenter.subtract(rayDir.scale(projLen)).lengthSqr();
            if (perpSq < bestRayDistSq) {
                bestRayDistSq = perpSq;
                nearest = zone;
                nearestWorld = wCenter;
            }
        }
        if (nearest != null) {
            return new PrepHit(nearest, nearestWorld);
        }
        return null;
    }

    @Nullable
    private static PartSpec pickPartAlongCrosshair(
            Minecraft mc,
            ClientSableSession session,
            @Nullable PartEntry entry,
            @Nullable UUID subId
    ) {
        if (entry != null && entry.isTorso()
                && mc.level != null && subId != null && !session.liveTorsoBonePoses.isEmpty()) {
            SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
            if (container != null && container.getSubLevel(subId) instanceof ClientSubLevel tSub && !tSub.isRemoved()) {
                BlockPos centerBlock = tSub.getPlot().getCenterBlock();
                Matrix4f localToWorld = buildSubLevelBlockOriginToWorldMatrix(tSub, centerBlock);
                Matrix4f worldToLocal = new Matrix4f(localToWorld).invert();
                Vec3 eye = mc.player.getEyePosition(1.0F);
                Vec3 end = eye.add(mc.player.getLookAngle().scale(6.0D));
                TorsoPartHit hit = pickTorsoPartInSubLevel(session, transformPoint(worldToLocal, eye), transformPoint(worldToLocal, end));
                if (hit != null) {
                    return hit.part();
                }
            }
        }
        return resolveTargetedPartSpec(session, entry, null);
    }

    @Nullable
    private static TorsoPartHit pickTorsoPartInSubLevel(
            ClientSableSession session,
            Vec3 subStart,
            Vec3 subEnd
    ) {
        if (session.liveTorsoBonePoses.isEmpty()) {
            return null;
        }
        boolean allowBody = !hasRemainingNonBodyTorsoParts(session) && !hasRemainingOuterParts(session);
        PartSpec best = null;
        Vec3 bestSubHit = null;
        double bestDistSq = Double.MAX_VALUE;

        for (PartSpec part : session.species.parts()) {
            if ((session.partsMask & part.bit) == 0 || !isTorsoOnlyPart(part)) {
                continue;
            }
            if (part.isBody && !allowBody) {
                continue;
            }
            String poseKey = part.boneName;
            Matrix4f boneToSub = session.liveTorsoBonePoses.get(poseKey);
            if (boneToSub == null && part.isBody) {
                boneToSub = session.liveTorsoBonePoses.get("body_core");
            }
            if (boneToSub == null || Math.abs(boneToSub.determinant()) < 1.0E-8F) {
                continue;
            }
            Matrix4f subToBone = new Matrix4f(boneToSub).invert();
            Vec3 bStart = transformPoint(subToBone, subStart);
            Vec3 bEnd = transformPoint(subToBone, subEnd);
            AABB box = part.getBoneLocalAABB(0.035F);
            Optional<Vec3> clip = box.clip(bStart, bEnd);
            if (clip.isPresent()) {
                Vec3 sHit = transformPoint(boneToSub, clip.get());
                double dSq = sHit.distanceToSqr(subStart);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    best = part;
                    bestSubHit = sHit;
                }
            }
        }
        return best != null ? new TorsoPartHit(best, bestSubHit) : null;
    }

    private static Matrix4f buildSubLevelBlockOriginToWorldMatrix(ClientSubLevel sub, BlockPos blockPos) {
        Vec3 b = new Vec3(blockPos.getX(), blockPos.getY(), blockPos.getZ());
        Vec3 p0 = sub.logicalPose().transformPosition(b);
        Vec3 px = sub.logicalPose().transformPosition(b.add(1.0D, 0.0D, 0.0D)).subtract(p0);
        Vec3 py = sub.logicalPose().transformPosition(b.add(0.0D, 1.0D, 0.0D)).subtract(p0);
        Vec3 pz = sub.logicalPose().transformPosition(b.add(0.0D, 0.0D, 1.0D)).subtract(p0);
        return new Matrix4f(
                (float) px.x, (float) px.y, (float) px.z, 0.0F,
                (float) py.x, (float) py.y, (float) py.z, 0.0F,
                (float) pz.x, (float) pz.y, (float) pz.z, 0.0F,
                (float) p0.x, (float) p0.y, (float) p0.z, 1.0F
        );
    }

    private static Vec3 transformPoint(Matrix4f mat, Vec3 p) {
        Vector3f v = mat.transformPosition(new Vector3f((float) p.x, (float) p.y, (float) p.z));
        return new Vec3(v.x(), v.y(), v.z());
    }

    private static void updateLockedHud() {
        if (activeSession == null) {
            activeHudLabel = null;
            return;
        }
        if (lockMode == LockMode.EMPTY_TURN) {
            String dirKey = "hud.realisticbutchery.turning_body";
            if (turnDragProgress > 0.08F) {
                if (Math.abs(lastTurnPushRight) >= Math.abs(lastTurnPushFwd)) {
                    dirKey = lastTurnPushRight >= 0.0F ? "hud.realisticbutchery.turning_right" : "hud.realisticbutchery.turning_left";
                } else {
                    dirKey = lastTurnPushFwd >= 0.0F ? "hud.realisticbutchery.turning_forward" : "hud.realisticbutchery.turning_backward";
                }
            }
            activeHudLabel = Component.translatable(dirKey).getString();
            activeHudRgb = 0xFFE8B8;
            return;
        }
        if (lockMode == LockMode.KNIFE_SKIN && lockedPrepZone != null) {
            if (prepProgress > 0.02F) {
                String key = ClientButcheryGestureController.getHudSkinPhaseLangKey(prepProgress);
                activeHudLabel = Component.translatable(key).getString();
                activeHudRgb = skinPrecision >= 0.78F ? 0xFFE598 : 0xFF9F5A;
            } else {
                activeHudLabel = Component.translatable(lockedPrepZone.langKey).getString();
                activeHudRgb = 0xFFF2CC;
            }
            return;
        }
        if (lockMode == LockMode.PREP_HAND_SHEARS && lockedPrepZone != null) {
            activeHudLabel = Component.translatable(lockedPrepZone.langKey).getString();
            activeHudRgb = 0xFFF2CC;
            return;
        }
        if (lockMode == LockMode.KNIFE_CUT) {
            if (lockedIsExtraLimb && lockedPartEntry != null) {
                String partName = formatExtraLimbLabel(lockedPartEntry.partName());
                if (lockedJointActive && cutProgress > 0.015F) {
                    String phaseName = Component.translatable(
                            ClientButcheryGestureController.getCuttingPhaseLangKey(cutProgress)).getString();
                    activeHudLabel = partName + " — " + phaseName;
                } else {
                    activeHudLabel = partName;
                }
                int g = Mth.lerpInt(cutProgress, 242, 64);
                int b = Mth.lerpInt(cutProgress, 204, 64);
                activeHudRgb = (255 << 16) | (g << 8) | b;
                return;
            }
            if (lockedPartEntry != null && lockedPartEntry.isTorso() && lockedPartSpec == null && hasRemainingOuterParts(activeSession)) {
                activeHudLabel = Component.translatable("hud.realisticbutchery.sever_limbs_first").getString();
                activeHudRgb = 0xFFFF9858;
                return;
            }
            if (lockedPartSpec != null) {
                String partName = Component.translatable(lockedPartSpec.langKey).getString();
                if (lockedJointActive && cutProgress > 0.015F) {
                    String phaseName = Component.translatable(
                            ClientButcheryGestureController.getCuttingPhaseLangKey(cutProgress)).getString();
                    activeHudLabel = partName + " — " + phaseName;
                } else {
                    activeHudLabel = partName;
                }
                int g = Mth.lerpInt(cutProgress, 242, 64);
                int b = Mth.lerpInt(cutProgress, 204, 64);
                activeHudRgb = (255 << 16) | (g << 8) | b;
                return;
            }
        }
        activeHudLabel = null;
    }

    public static boolean isCameraLocked(Minecraft mc) {
        if (!cameraLocked) {
            return false;
        }
        if (!isLockStillValid(mc)) {
            unlockCamera();
            return false;
        }
        return true;
    }

    public static void consumeMouseDelta(Minecraft mc, double dx, double dy) {
        if (!isCameraLocked(mc) || activeSession == null || lockedPartSubLevelId == null) {
            return;
        }
        targetCursorNdcX = Mth.clamp(targetCursorNdcX + (float) (dx * 0.0022F), lockedMinNdcX, lockedMaxNdcX);
        targetCursorNdcY = Mth.clamp(targetCursorNdcY + (float) (dy * 0.0022F), lockedMinNdcY, lockedMaxNdcY);

        if (actionCooldownTicks > 0) {
            return;
        }

        if (lockMode == LockMode.EMPTY_TURN) {
            handleTurnDelta(mc, dx, dy);
        } else if (lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) {
            handleSkinPrepDelta(mc, dx, dy);
        } else if (lockMode == LockMode.KNIFE_CUT) {
            handleKnifeCutDelta(mc, dx, dy);
        }
    }

    private static void handleTurnDelta(Minecraft mc, double dx, double dy) {
        turnDragAccumX += (float) dx;
        turnDragAccumY += (float) dy;
        float mag = (float) Math.hypot(turnDragAccumX, turnDragAccumY);
        turnDragProgress = Mth.clamp(mag / 40.0F, 0.0F, 1.0F);
        if (mag > 4.0F) {
            if (Math.abs(turnDragAccumX) >= Math.abs(turnDragAccumY)) {
                lastTurnPushRight = turnDragAccumX >= 0.0F ? 1.0F : -1.0F;
                lastTurnPushFwd = 0.0F;
            } else {
                lastTurnPushRight = 0.0F;
                lastTurnPushFwd = turnDragAccumY < 0.0F ? 1.0F : -1.0F;
            }
        }
        long now = mc.level != null ? mc.level.getGameTime() : 0L;
        if (mag < 40.0F && (now - lastPushSentTick) < 5L) {
            return;
        }
        HorizBasis b = computeHorizontalBasis(mc.player);
        float nx = Mth.clamp(turnDragAccumX / 80.0F, -1.0F, 1.0F);
        float ny = Mth.clamp(-turnDragAccumY / 80.0F, -1.0F, 1.0F);
        Vec3 worldPush = b.right().scale(nx).add(b.forward().scale(ny));
        PacketDistributor.sendToServer(new SableRagdollPushPayload(
                activeSession.sessionId,
                (float) worldPush.x * 1.4F,
                0.55F,
                (float) worldPush.z * 1.4F
        ));
        turnDragAccumX = 0.0F;
        turnDragAccumY = 0.0F;
        lastPushSentTick = now;
        actionCooldownTicks = 4;
    }

    private static void handleSkinPrepDelta(Minecraft mc, double dx, double dy) {
        if (lockedPrepZone == null || (activeSession.prepMask & (1 << lockedPrepZone.index)) == 0) {
            unlockCamera();
            return;
        }
        CarcassSpecies sp = activeSession.species;
        boolean hideWork = sp.prepType == CarcassSpecies.PrepType.HIDE || sp.prepType == CarcassSpecies.PrepType.SHELL;
        double rawMag = Math.hypot(dx, dy);
        if (rawMag < 0.8D) {
            return;
        }

        float massFactor = Mth.clamp((float) Math.sqrt(sp.massScale), 0.85F, 1.30F);
        float requiredPx;
        double strokeGain;
        if (hideWork) {
            float mult = lockMode == LockMode.KNIFE_SKIN ? 2.65F : 2.15F;
            if (sp.prepType == CarcassSpecies.PrepType.SHELL) {
                mult = 1.55F;
            }
            requiredPx = sp.getPrepStrokePx(false) * mult * massFactor;
            double cappedMag = Math.min(rawMag, 14.0D) + Math.max(0.0D, rawMag - 14.0D) * 0.18D;
            float stageResistance = prepProgress < 0.18F ? 0.78F
                    : (prepProgress < 0.52F ? 0.55F : (prepProgress < 0.88F ? 0.62F : 0.85F));
            strokeGain = cappedMag * stageResistance;
        } else {
            boolean usingShears = mc.player.getMainHandItem().getItem() instanceof ShearsItem;
            requiredPx = sp.getPrepStrokePx(usingShears);
            strokeGain = Math.min(rawMag, 26.0D);
        }

        strokePixels += (float) strokeGain;
        prepProgress = Mth.clamp(strokePixels / Math.max(20.0F, requiredPx), 0.0F, 1.0F);
        sawOffset = Mth.clamp((float) (dx * 0.0014F + Mth.sin(strokePixels * 0.14F) * 0.045F), -0.068F, 0.068F);

        if (hideWork && mc.level != null && lockMode == LockMode.KNIFE_SKIN) {
            double speed = Math.hypot(dx, dy);
            boolean reversed = (dx * lastSkinDx + dy * lastSkinDy) < -18.0D && speed > 14.0D;
            Vec3 hitPos = targetWorldHit != null ? targetWorldHit : mc.player.getEyePosition().add(mc.player.getLookAngle());
            if (speed > 62.0D || reversed) {
                skinPrecision = Math.max(0.25F, skinPrecision - 0.075F);
                for (int i = 0; i < 3; i++) {
                    mc.level.addParticle(SCRAPE_DROPLET,
                            hitPos.x + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            hitPos.y + 0.04D,
                            hitPos.z + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            (mc.level.random.nextDouble() - 0.5D) * 0.05D, 0.05D, (mc.level.random.nextDouble() - 0.5D) * 0.05D);
                }
                mc.level.playLocalSound(hitPos.x, hitPos.y, hitPos.z,
                        SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.22F, 1.15F, false);
            } else if (speed > 1.2D) {
                skinPrecision = Math.min(1.0F, skinPrecision + 0.008F);
            }
            lastSkinDx = dx;
            lastSkinDy = dy;

            int fasciaIdx = (int) Math.floor((prepProgress - 0.22F) / 0.085F);
            if (prepProgress >= 0.22F && fasciaIdx > lastFasciaSnapIndex && fasciaIdx < 8) {
                lastFasciaSnapIndex = fasciaIdx;
                mc.level.playLocalSound(hitPos.x, hitPos.y, hitPos.z,
                        SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.24F, 1.50F + 0.06F * fasciaIdx, false);
            }
        }

        int sprayInterval = hideWork ? 14 : 18;
        int sprayMilestone = (int) (strokePixels / sprayInterval);
        if (sprayMilestone > lastSkinSprayMilestone) {
            lastSkinSprayMilestone = sprayMilestone;
            Vec3 hit = targetWorldHit != null ? targetWorldHit : mc.player.getEyePosition().add(mc.player.getLookAngle());
            if (mc.level != null) {
                if (sp.prepType == CarcassSpecies.PrepType.HIDE) {
                    mc.level.addParticle(FAT_SHAVING, hit.x, hit.y + 0.06D, hit.z,
                            (mc.level.random.nextDouble() - 0.5D) * 0.05D, 0.04D, (mc.level.random.nextDouble() - 0.5D) * 0.05D);
                    if (sp.tissueType.hasBloodPool) {
                        BloodParticleOptions drop = BloodParticleOptions.forTissue(sp.tissueType, 0.55F, false);
                        mc.level.addParticle(drop, hit.x, hit.y + 0.05D, hit.z,
                                (mc.level.random.nextDouble() - 0.5D) * 0.06D, 0.05D, (mc.level.random.nextDouble() - 0.5D) * 0.06D);
                    }
                    mc.level.playLocalSound(hit.x, hit.y, hit.z,
                            SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.34F, 1.05F + prepProgress * 0.25F, false);
                } else {
                    mc.level.playLocalSound(hit.x, hit.y, hit.z,
                            SoundEvents.WOOL_STEP, SoundSource.PLAYERS, 0.32F, 1.15F, false);
                }
            }
        }

        if (prepProgress >= 1.0F) {
            PacketDistributor.sendToServer(new SableRagdollSkinZonePayload(
                    activeSession.sessionId,
                    lockedPartSubLevelId,
                    lockedPrepZone.index,
                    skinPrecision,
                    true
            ));
            activeSession.prepMask &= ~(1 << lockedPrepZone.index);
            strokePixels = 0.0F;
            prepProgress = 0.0F;
            lastSkinSprayMilestone = 0;
            lastFasciaSnapIndex = -1;
            skinPrecision = 1.0F;
            actionCooldownTicks = hideWork ? 12 : 5;
            recoilPitchVel -= 0.45F;
            requireUseKeyRelease = true;
            unlockCamera();
        }
    }

    private static void handleKnifeCutDelta(Minecraft mc, double dx, double dy) {
        if (!lockedIsExtraLimb) {
            if (lockedPartSpec == null || (lockedPartSpec.isBody && hasRemainingOuterParts(activeSession))) {
                lockedJointActive = false;
                unlockCamera();
                return;
            }
        }

        double rawMag = Math.hypot(dx, dy);
        if (rawMag < 0.8D) {
            return;
        }
        double gx = Math.cos(sliceGuideAngleRad);
        double gy = Math.sin(sliceGuideAngleRad);
        double alignDot = (dx * gx + dy * gy) / rawMag;
        lockedJointActive = true;

        // Mirror player's exact live screen motion directly into the 3D knife
        float normDx = Mth.clamp((float) (dx / 12.0D), -1.0F, 1.0F);
        float normDy = Mth.clamp((float) (dy / 12.0D), -1.0F, 1.0F);
        sliceMotionScreenX = Mth.lerp(0.45F, sliceMotionScreenX, normDx);
        sliceMotionScreenY = Mth.lerp(0.45F, sliceMotionScreenY, normDy);

        ItemStack stack = mc.player.getMainHandItem();
        float strokeMult = ButcheryWeapons.getStrokeMultiplier(stack);
        float requiredPx = Math.max(52.0F,
                activeSession.species.cutStrokePx * strokeMult * Mth.clamp((float) Math.sqrt(activeSession.species.massScale), 0.78F, 1.45F));

        // Multi-phase tissue resistance: Skin -> Muscle -> Heavy Bone -> Final Snap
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

        // Directional minigame alignment reward: following the corpse's on-screen slice arrow cuts deeply & cleanly
        float alignMult;
        if (alignDot > 0.35D) {
            float clean = Mth.clamp((float) ((alignDot - 0.35D) / 0.65D), 0.0F, 1.0F);
            alignMult = Mth.lerp(clean, 0.95F, 1.55F);
            sliceAlignment = Mth.lerp(0.40F, sliceAlignment, 0.60F + 0.40F * clean);
            slicePressure = Math.min(1.0F, slicePressure + 0.24F);
        } else {
            alignMult = 0.16F;
            sliceAlignment = Mth.lerp(0.25F, sliceAlignment, 0.0F);
            slicePressure = Math.max(0.10F, slicePressure - 0.12F);
        }

        double cappedMag = Math.min(rawMag, 18.0D) + Math.max(0.0D, rawMag - 18.0D) * 0.22D;
        double gain = cappedMag * resistance * alignMult;
        if (gain <= 0.05D) {
            return;
        }
        strokePixels = Mth.clamp(strokePixels + (float) gain, 0.0F, requiredPx);
        cutProgress = Mth.clamp(strokePixels / requiredPx, 0.0F, 1.0F);
        sawOffset = Mth.clamp(Mth.sin(strokePixels * 0.14F) * 0.055F + (float) (dx * 0.0018D), -0.075F, 0.075F);

        if (alignDot > 0.35D) {
            slicePassProgress += (float) (gain / Math.max(24.0F, requiredPx * 0.34F));
            if (slicePassProgress >= 1.0F) {
                slicePassProgress = 0.0F;
                slicePassFlip = !slicePassFlip;
                recoilRollVel += (slicePassFlip ? 0.55F : -0.55F);
                updateSliceGuideAngle(mc);
            }
        }

        Vec3 hit = targetWorldHit != null ? targetWorldHit : mc.player.getEyePosition().add(mc.player.getLookAngle());
        int audioStep = (int) (strokePixels / 14.0F);
        if (audioStep > lastCutAudioStep) {
            lastCutAudioStep = audioStep;
            ClientButcheryGestureController.playSpeciesStrokeSound(mc, activeSession.species, hit, cutProgress);
            if (activeSession.species.tissueType.hasBloodPool && (audioStep & 1) == 0) {
                ClientButcheryGestureController.playBloodSquirtSoundAtPos(mc, hit, cutProgress);
            }
        }

        int boneStep = Math.min(3, (int) (cutProgress * 4.0F));
        if (boneStep > lastCutBoneMilestone) {
            lastCutBoneMilestone = boneStep;
            if (mc.level != null && boneStep >= 3) {
                mc.level.playLocalSound(hit.x, hit.y, hit.z,
                        SoundEvents.BONE_BLOCK_STEP, SoundSource.PLAYERS,
                        0.55F, Mth.clamp(1.15F / activeSession.species.massScale, 0.65F, 1.25F), false);
            }
        }

        int bloodMilestone = (int) (strokePixels / 7.5F);
        if (bloodMilestone > lastCutBloodMilestone) {
            lastCutBloodMilestone = bloodMilestone;
            if (mc.level != null && activeSession.species.tissueType.hasBloodPool) {
                BloodParticleOptions drop = BloodParticleOptions.forTissue(activeSession.species.tissueType, 0.72F + cutProgress * 0.25F, true);
                BloodParticleOptions mist = BloodParticleOptions.mistForTissue(activeSession.species.tissueType, 0.65F);
                int count = cutProgress > 0.65F ? 5 : 3;
                for (int i = 0; i < count; i++) {
                    mc.level.addParticle(drop,
                            hit.x + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            hit.y + 0.04D,
                            hit.z + (mc.level.random.nextDouble() - 0.5D) * 0.12D,
                            (mc.level.random.nextDouble() - 0.5D) * 0.11D,
                            0.07D + mc.level.random.nextDouble() * 0.09D,
                            (mc.level.random.nextDouble() - 0.5D) * 0.11D);
                }
                mc.level.addParticle(mist, hit.x, hit.y + 0.06D, hit.z, 0.0D, 0.02D, 0.0D);
            }
            PacketDistributor.sendToServer(new SableRagdollCutBloodPayload(
                    activeSession.sessionId,
                    lockedPartSubLevelId,
                    cutProgress
            ));
        }

        if (cutProgress >= 1.0F) {
            int severOrdinal = lockedPartSpec != null ? lockedPartSpec.index : -1;
            PacketDistributor.sendToServer(new SableRagdollSeverPartPayload(
                    activeSession.sessionId,
                    lockedPartSubLevelId,
                    severOrdinal,
                    true
            ));
            if (lockedPartSpec != null) {
                activeSession.partsMask &= ~(1 << lockedPartSpec.index);
            }
            if (lockedPartEntry != null && !lockedPartEntry.isTorso()) {
                activeSession.partsBySubLevel.put(lockedPartSubLevelId,
                        new PartEntry(lockedPartEntry.partSubLevelId(), lockedPartEntry.partName(),
                                lockedPartEntry.partOrdinal(), true, false));
            }
            lockedJointActive = false;
            upwardEscapePx = 0.0F;
            strokePixels = 0.0F;
            cutProgress = 0.0F;
            lastCutBloodMilestone = 0;
            lastCutAudioStep = 0;
            lastCutBoneMilestone = 0;
            actionCooldownTicks = 7;
            recoilPitchVel += 1.35F;
            recoilRollVel += (mc.player.getRandom().nextBoolean() ? 1.0F : -1.0F) * 0.95F;
            requireUseKeyRelease = true;
            unlockCamera();
        }
    }

    public static boolean shouldInterceptUseClick(Minecraft mc) {
        if (isCameraLocked(mc)) {
            return true;
        }
        if (mc.player != null && mc.player.getMainHandItem().is(Items.LEAD)) {
            return false;
        }
        return hoveredSession != null && !hoveredIsSeveredPiece;
    }

    public static boolean hasHudState() {
        return cameraLocked || hoveredSession != null;
    }

    @Nullable
    public static String getHudLabel() {
        return activeHudLabel;
    }

    public static int getHudRgb() {
        return activeHudRgb;
    }

    public static float getHudProgress(float partialTick) {
        if (!cameraLocked) {
            return 0.0F;
        }
        if (lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) {
            return Mth.lerp(partialTick, prevPrepProgress, prepProgress);
        }
        if (lockMode == LockMode.KNIFE_CUT) {
            return Mth.lerp(partialTick, prevCutProgress, cutProgress);
        }
        return 0.0F;
    }

    public static boolean isHudLocked() {
        return cameraLocked;
    }

    public static boolean isHudSkinMode() {
        return cameraLocked && lockMode == LockMode.KNIFE_SKIN;
    }

    public static float getHudSkinPrecision() {
        return skinPrecision;
    }

    public static boolean isHudPartTarget() {
        return lockMode == LockMode.KNIFE_CUT || (hoveredSession != null && (hoveredPartSpec != null || hoveredIsExtraLimb));
    }

    public static float getHudCursorNdcX(float partialTick) {
        return Mth.lerp(partialTick, prevCursorNdcX, cursorNdcX);
    }

    public static float getHudCursorNdcY(float partialTick) {
        return Mth.lerp(partialTick, prevCursorNdcY, cursorNdcY);
    }

    public static float getInterpolatedRecoilPitch(float partialTick) {
        return Mth.lerp(partialTick, prevRecoilPitch, recoilPitch);
    }

    public static float getInterpolatedRecoilRoll(float partialTick) {
        return Mth.lerp(partialTick, prevRecoilRoll, recoilRoll);
    }

    public static boolean hasKnifePose(Minecraft mc) {
        return (cameraLocked || reachBlend > 0.01F)
                && (lockMode == LockMode.KNIFE_CUT || lockMode == LockMode.KNIFE_SKIN
                        || lockMode == LockMode.PREP_HAND_SHEARS || lockMode == LockMode.EMPTY_TURN)
                && targetWorldHit != null;
    }

    @Nullable
    public static Vec3 getKnifeTargetWorldPos() {
        return targetWorldHit;
    }

    public static float getKnifeReachBlend(float partialTick) {
        return Mth.lerp(partialTick, prevReachBlend, reachBlend);
    }

    public static float getKnifeSawOffset(float partialTick) {
        return Mth.lerp(partialTick, prevSawOffset, sawOffset);
    }

    public static float getKnifePitchOffsetDeg() {
        return 0.0F;
    }

    public static float getKnifeRollDeg() {
        return 0.0F;
    }

    public static boolean isKnifeSkinMode() {
        return lockMode == LockMode.KNIFE_SKIN;
    }

    public static float getKnifeActionProgress(float partialTick) {
        if (lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS) {
            return Mth.lerp(partialTick, prevPrepProgress, prepProgress);
        }
        if (lockMode == LockMode.KNIFE_CUT) {
            return lockedJointActive ? Mth.lerp(partialTick, prevCutProgress, cutProgress) : 0.0F;
        }
        return 0.0F;
    }

    public static float getKnifeSawSweep() {
        return Mth.clamp(sawOffset / 0.068F, -1.0F, 1.0F);
    }

    @Nullable
    public static Vec3 getKnifeSeamDir() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        return computeHorizontalBasis(mc.player).right();
    }

    public static boolean shouldRenderCustomHand(Minecraft mc, ItemStack mainStack) {
        if (!hasKnifePose(mc)) {
            return false;
        }
        return ButcheryWeapons.isVanillaOrModdedSharpWeapon(mainStack)
                || mainStack.getItem() instanceof ShearsItem
                || mainStack.isEmpty();
    }

    public static void renderCustomHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProgress,
            ItemStack mainStack
    ) {
        if (targetWorldHit == null) {
            return;
        }
        if (lockMode == LockMode.EMPTY_TURN && mainStack.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 center = getCinematicCenterWorldPos(mc);
            if (center == null) {
                center = targetWorldHit;
            }
            ClientButcheryGestureController.renderMainTurnHandAtWorldTarget(
                    poseStack, bufferSource, packedLight, partialTick,
                    center, getCinematicScale(), getKnifeReachBlend(partialTick),
                    turnDragProgress, lastTurnPushRight, lastTurnPushFwd
            );
            return;
        }
        if (lockMode == LockMode.PREP_HAND_SHEARS && mainStack.isEmpty()) {
            ClientButcheryGestureController.renderBareHandPrepAtWorldTarget(
                    poseStack, bufferSource, packedLight, partialTick,
                    targetWorldHit, getKnifeReachBlend(partialTick),
                    Mth.lerp(partialTick, prevPrepProgress, prepProgress)
            );
            return;
        }
        boolean isButcherKnife = mainStack.getItem() instanceof com.realisticbutchery.item.ButcherKnifeItem;
        ClientButcheryGestureController.renderCustomWeaponAtWorldTarget(
                poseStack,
                bufferSource,
                packedLight,
                partialTick,
                equipProgress,
                mainStack,
                targetWorldHit,
                getKnifeReachBlend(partialTick),
                getKnifeSawOffset(partialTick),
                getKnifePitchOffsetDeg(),
                getKnifeRollDeg(),
                !isButcherKnife && !mainStack.isEmpty(),
                isKnifeSkinMode(),
                getKnifeActionProgress(partialTick),
                getKnifeSawSweep(),
                getKnifeSeamDir(),
                sliceMotionScreenX,
                sliceMotionScreenY,
                slicePressure
        );
    }

    public static boolean hasSliceMinigame() {
        return cameraLocked && lockMode == LockMode.KNIFE_CUT && activeSession != null
                && (lockedIsExtraLimb || (lockedPartSpec != null && (!lockedPartSpec.isBody || !hasRemainingOuterParts(activeSession))));
    }

    public static float getSliceGuideAngleRad() {
        return sliceGuideAngleRad;
    }

    public static float getSlicePassProgress() {
        return slicePassProgress;
    }

    public static float getSliceAlignment() {
        return sliceAlignment;
    }

    public static float getSliceMotionScreenX() {
        return sliceMotionScreenX;
    }

    public static float getSliceMotionScreenY() {
        return sliceMotionScreenY;
    }

    public static float getSlicePressure() {
        return slicePressure;
    }

    public static void reset() {
        unlockCamera();
        clearHover();
        requireUseKeyRelease = false;
        BY_SESSION.clear();
        BY_PART_SUBLEVEL.clear();
        BY_SOURCE_UUID.clear();
        BY_SOURCE_ID.clear();
        PENDING_ZERO_GAP_UNTIL.clear();
        RENDERED_SOURCE_UUIDS.clear();
        reachBlend = 0.0F;
        prevReachBlend = 0.0F;
        recoilPitch = 0.0F;
        prevRecoilPitch = 0.0F;
        recoilPitchVel = 0.0F;
        recoilRoll = 0.0F;
        prevRecoilRoll = 0.0F;
        recoilRollVel = 0.0F;
    }

    private static void unlockCamera() {
        cameraLocked = false;
        lockMode = LockMode.NONE;
        activeSession = null;
        lockedPartSubLevelId = null;
        lockedPartEntry = null;
        lockedPartSpec = null;
        lockedIsExtraLimb = false;
        lockedPrepZone = null;
        lockedJointActive = false;
        upwardEscapePx = 0.0F;
        lastFasciaSnapIndex = -1;
        localCursorTorsoHit = null;
        strokePixels = 0.0F;
        cutProgress = 0.0F;
        prepProgress = 0.0F;
        turnDragProgress = 0.0F;
    }

    private static void clearHover() {
        hoveredSession = null;
        hoveredPartSubLevelId = null;
        hoveredPartEntry = null;
        hoveredPartSpec = null;
        hoveredIsExtraLimb = false;
        hoveredPrepZone = null;
        hoveredIsSeveredPiece = false;
        activeHudLabel = null;
    }

    private static String formatExtraLimbLabel(@Nullable String rawPartName) {
        if (rawPartName == null || rawPartName.isEmpty()) {
            return Component.translatable("part.realisticbutchery.arms").getString();
        }
        String lower = rawPartName.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("arm")) {
            return Component.translatable("part.realisticbutchery.arms").getString();
        }
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1).replace('_', ' ');
    }

    @Nullable
    private static Vec3 projectHitWorldPos(Minecraft mc, BlockHitResult bhr, MobRagdollPartBlockEntity part) {
        try {
            Vec3 projected = Sable.HELPER.projectOutOfSubLevel(mc.level, bhr.getLocation());
            if (Double.isFinite(projected.x) && Double.isFinite(projected.y) && Double.isFinite(projected.z)) {
                return projected;
            }
        } catch (Throwable ignored) {
        }
        ClientSubLevel sub = Sable.HELPER.getContainingClient(part);
        if (sub != null) {
            try {
                return sub.logicalPose().transformPosition(Vec3.atCenterOf(part.getBlockPos()));
            } catch (Throwable ignored) {
            }
        }
        return Vec3.atCenterOf(bhr.getBlockPos());
    }

    @Nullable
    private static UUID resolvePartSubLevelId(MobRagdollPartBlockEntity part, @Nullable ClientSableSession session) {
        UUID limb = part.ragdollIdentity().limb();
        if (limb != null && (session == null || session.partsBySubLevel.containsKey(limb))) {
            return limb;
        }
        ClientSubLevel sub = Sable.HELPER.getContainingClient(part);
        return sub != null ? sub.getUniqueId() : limb;
    }

    @Nullable
    private static PrepZoneSpec findFirstRemainingPrepZone(ClientSableSession session) {
        for (PrepZoneSpec z : session.species.prepZones()) {
            if ((session.prepMask & (1 << z.index)) != 0) {
                return z;
            }
        }
        return null;
    }

    @Nullable
    private static PartSpec resolveTargetedPartSpec(ClientSableSession session, @Nullable PartEntry entry) {
        return resolveTargetedPartSpec(session, entry, null);
    }

    @Nullable
    private static PartSpec resolveTargetedPartSpec(
            ClientSableSession session,
            @Nullable PartEntry entry,
            @Nullable Vec3 localTorsoOffset
    ) {
        if (entry != null && !entry.isTorso()) {
            if (entry.partOrdinal() < 0) {
                return null;
            }
            PartSpec ps = session.species.getPart(entry.partOrdinal());
            return (ps != null && (session.partsMask & (1 << ps.index)) != 0) ? ps : null;
        }
        // If aiming at a specific region of the torso, prefer left ribs / right ribs / loin_back
        if (entry != null && entry.isTorso() && localTorsoOffset != null) {
            String preferred = null;
            if (localTorsoOffset.x < -0.05D) {
                preferred = "ribs_left";
            } else if (localTorsoOffset.x > 0.05D) {
                preferred = "ribs_right";
            } else if (localTorsoOffset.y > 0.05D) {
                preferred = "loin_back";
            }
            if (preferred != null) {
                for (PartSpec p : session.species.parts()) {
                    if ((session.partsMask & (1 << p.index)) != 0 && p.boneName.equals(preferred)) {
                        return p;
                    }
                }
            }
        }
        PartSpec bodyFallback = null;
        for (PartSpec p : session.species.parts()) {
            if ((session.partsMask & (1 << p.index)) == 0) {
                continue;
            }
            if ("body".equals(p.boneName)) {
                bodyFallback = p;
                continue;
            }
            boolean torsoPart = isTorsoOnlyPart(p);
            if (entry != null && entry.isTorso() && !torsoPart) {
                continue;
            }
            return p;
        }
        if (bodyFallback != null && !hasRemainingOuterParts(session)) {
            return bodyFallback;
        }
        return null;
    }

    private static boolean isTorsoOnlyPart(PartSpec p) {
        String bn = p.boneName;
        return "body".equals(bn)
                || bn.startsWith("ribs_")
                || bn.startsWith("breast_")
                || "loin_back".equals(bn)
                || bn.startsWith("gunpowder_")
                || "core".equals(bn);
    }

    private static boolean hasRemainingOuterParts(ClientSableSession session) {
        for (PartSpec p : session.species.parts()) {
            if ((session.partsMask & (1 << p.index)) != 0 && !isTorsoOnlyPart(p)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRemainingNonBodyTorsoParts(ClientSableSession session) {
        for (PartSpec p : session.species.parts()) {
            if ((session.partsMask & (1 << p.index)) != 0 && isTorsoOnlyPart(p) && !"body".equals(p.boneName)) {
                return true;
            }
        }
        return false;
    }

    static boolean isTorsoOpened(ClientSableSession session) {
        if (session.prepMask != 0) {
            return false;
        }
        for (PartSpec p : session.species.parts()) {
            if (isTorsoOnlyPart(p) && !"body".equals(p.boneName) && (session.partsMask & (1 << p.index)) == 0) {
                return true;
            }
        }
        return false;
    }

    // --- Cinematic Camera, Off-Hand, and Anatomy Renderer Getters ---

    public static boolean isCinematicActive(Minecraft mc) {
        return isCameraLocked(mc) && activeSession != null;
    }

    @Nullable
    public static CarcassSpecies getCinematicSpecies() {
        return activeSession != null ? activeSession.species : null;
    }

    public static float getCinematicScale() {
        if (activeSession == null) {
            return 1.0F;
        }
        return activeSession.species.visualScale * (activeSession.isBaby ? 0.55F : 1.0F);
    }

    @Nullable
    public static Vec3 getCinematicCenterWorldPos(Minecraft mc) {
        if (activeSession == null || mc.level == null) {
            return targetWorldHit;
        }
        if (activeSession.torsoSubLevelId != null) {
            SubLevelContainer container = SubLevelContainer.getContainer(mc.level);
            if (container != null) {
                SubLevel sub = container.getSubLevel(activeSession.torsoSubLevelId);
                if (sub != null && !sub.isRemoved()) {
                    try {
                        return sub.logicalPose().transformPosition(Vec3.atCenterOf(sub.getPlot().getCenterBlock()));
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        return targetWorldHit;
    }

    @Nullable
    public static Vec3 getCinematicFocusWorldPos(Minecraft mc) {
        return targetWorldHit;
    }

    public static float getCinematicActionProgress(float partialTick) {
        if (!cameraLocked) {
            return 0.0F;
        }
        return switch (lockMode) {
            case KNIFE_CUT -> lockedJointActive ? Mth.lerp(partialTick, prevCutProgress, cutProgress) : 0.0F;
            case KNIFE_SKIN, PREP_HAND_SHEARS -> Mth.lerp(partialTick, prevPrepProgress, prepProgress);
            case EMPTY_TURN -> turnDragProgress;
            default -> 0.0F;
        };
    }

    public static boolean isCinematicKnifeMode() {
        return cameraLocked && lockMode == LockMode.KNIFE_CUT;
    }

    public static boolean isCinematicSkinMode() {
        return cameraLocked && lockMode == LockMode.KNIFE_SKIN;
    }

    public static boolean isCinematicTurnActive() {
        return cameraLocked && lockMode == LockMode.EMPTY_TURN;
    }

    public static float getCinematicSawOffset() {
        return sawOffset;
    }

    public static float getCinematicTurnPushRight() {
        return lastTurnPushRight;
    }

    public static float getCinematicTurnPushFwd() {
        return lastTurnPushFwd;
    }

    public static void renderCinematicOffHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (!isCinematicActive(mc) || mc.player == null || targetWorldHit == null) {
            return;
        }
        float rawBlend = Mth.clamp(Mth.lerp(partialTick, prevReachBlend, reachBlend), 0.0F, 1.0F);
        float blend = rawBlend * rawBlend * (3.0F - 2.0F * rawBlend);
        float offSide = (mc.player.getMainArm().getOpposite() == net.minecraft.world.entity.HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        float action = getCinematicActionProgress(partialTick);
        HorizBasis basis = computeHorizontalBasis(mc.player);

        Vec3 gripTarget;
        float twistDeg;
        float wristPitchDeg;
        boolean wideClamp = false;

        if (lockMode == LockMode.EMPTY_TURN) {
            Vec3 bodyWorldCenter = getCinematicCenterWorldPos(mc);
            if (bodyWorldCenter == null) {
                bodyWorldCenter = targetWorldHit;
            }
            float scale = getCinematicScale();
            float heave = Mth.clamp(turnDragProgress, 0.0F, 1.0F);
            float pushFrac = heave * 0.42F;
            float arcLift = heave * 0.72F;
            if (Math.abs(lastTurnPushRight) >= Math.abs(lastTurnPushFwd)) {
                float pushOffset = (-0.28F + 0.56F * pushFrac) * lastTurnPushRight * scale;
                gripTarget = bodyWorldCenter
                        .add(0.0D, (0.06D + 0.13D * arcLift) * scale, 0.0D)
                        .add(basis.right().scale(pushOffset))
                        .add(basis.forward().scale(-0.14D * scale));
                twistDeg = offSide * (28.0F - 44.0F * pushFrac * lastTurnPushRight) * blend;
                wristPitchDeg = (-12.0F + 20.0F * arcLift) * blend;
            } else {
                float pushFwdOffset = (-0.26F + 0.52F * pushFrac) * lastTurnPushFwd * scale;
                gripTarget = bodyWorldCenter
                        .add(0.0D, (0.08D + 0.14D * arcLift) * scale, 0.0D)
                        .add(basis.right().scale(offSide * 0.20F * scale))
                        .add(basis.forward().scale(pushFwdOffset));
                twistDeg = offSide * 22.0F * blend;
                wristPitchDeg = (-16.0F + 24.0F * arcLift * lastTurnPushFwd) * blend;
            }
            wideClamp = true;
        } else if (lockMode == LockMode.KNIFE_SKIN || (lockMode == LockMode.PREP_HAND_SHEARS && mc.player.getMainHandItem().isEmpty())) {
            gripTarget = targetWorldHit
                    .add(0.0D, 0.04D + 0.10D * action, 0.0D)
                    .add(basis.right().scale(offSide * (0.06D + 0.08D * action)));
            twistDeg = offSide * (32.0F + 28.0F * action);
            wristPitchDeg = -10.0F - 16.0F * action;
            wideClamp = true;
        } else if (lockMode == LockMode.KNIFE_CUT) {
            Vec3 center = getCinematicCenterWorldPos(mc);
            if (center == null) {
                center = targetWorldHit;
            }
            gripTarget = center.add(basis.right().scale(offSide * 0.22D)).add(0.0D, -0.015D * action, 0.0D);
            twistDeg = offSide * 18.0F;
            wristPitchDeg = -14.0F - 8.0F * action;
        } else {
            gripTarget = targetWorldHit.add(basis.right().scale(offSide * 0.18D));
            twistDeg = offSide * 22.0F;
            wristPitchDeg = -12.0F;
        }

        ClientButcheryGestureController.renderStabilizingOffHandAtWorldTarget(
                poseStack, bufferSource, packedLight, partialTick,
                gripTarget, blend, twistDeg, wristPitchDeg, wideClamp
        );
    }

    static void recordLiveTorsoBonePose(UUID sessionId, String boneName, Matrix4f boneToBlockOrigin) {
        ClientSableSession session = BY_SESSION.get(sessionId);
        if (session == null || boneToBlockOrigin == null || Math.abs(boneToBlockOrigin.determinant()) < 1.0E-8F) {
            return;
        }
        session.liveTorsoBonePoses.put(boneName, new Matrix4f(boneToBlockOrigin));
    }

    static float getPrepStretchForBone(UUID sessionId, String boneName, float partialTick) {
        if (!cameraLocked || activeSession == null || !activeSession.sessionId.equals(sessionId)) {
            return 0.0F;
        }
        if ((lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS)
                && lockedPrepZone != null && boneName.equals(lockedPrepZone.boneName)) {
            return Mth.lerp(partialTick, prevPrepProgress, prepProgress);
        }
        return 0.0F;
    }

    static float getCutProgressForBone(UUID sessionId, String boneName, float partialTick) {
        if (!cameraLocked || activeSession == null || !activeSession.sessionId.equals(sessionId)) {
            return 0.0F;
        }
        if (lockMode == LockMode.KNIFE_CUT && lockedJointActive
                && lockedPartSpec != null && boneName.equals(lockedPartSpec.boneName)) {
            return Mth.lerp(partialTick, prevCutProgress, cutProgress);
        }
        return 0.0F;
    }

    @Nullable
    static PartHighlightInfo getRenderHighlightInfo(MobRagdollPartBlockEntity blockEntity, float partialTick) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session == null) {
            return null;
        }
        UUID subId = resolvePartSubLevelId(blockEntity, session);
        if (subId == null) {
            return null;
        }
        PartEntry entry = session.partsBySubLevel.get(subId);
        if (entry != null && entry.severed()) {
            return null;
        }
        boolean isLockedTarget = cameraLocked && activeSession == session && subId.equals(lockedPartSubLevelId);
        boolean isHoverTarget = !cameraLocked && hoveredSession == session && subId.equals(hoveredPartSubLevelId) && !hoveredIsSeveredPiece;
        if (!isLockedTarget && !isHoverTarget) {
            return null;
        }
        if (session.prepMask != 0) {
            PrepZoneSpec zone = isLockedTarget ? lockedPrepZone : hoveredPrepZone;
            float p = isLockedTarget ? Mth.lerp(partialTick, prevPrepProgress, prepProgress) : 0.0F;
            return new PartHighlightInfo(true, false, p, zone != null ? zone.boneName : null);
        }
        boolean isExtra = isLockedTarget ? lockedIsExtraLimb : hoveredIsExtraLimb;
        if (isExtra) {
            float p = (isLockedTarget && lockedJointActive) ? Mth.lerp(partialTick, prevCutProgress, cutProgress) : 0.0F;
            return new PartHighlightInfo(false, true, p, entry != null ? entry.partName() : "arms");
        }
        PartSpec spec = isLockedTarget ? lockedPartSpec : hoveredPartSpec;
        if (spec == null) {
            return null;
        }
        if (spec.isBody && hasRemainingOuterParts(session)) {
            return null;
        }
        float p = (isLockedTarget && lockedJointActive) ? Mth.lerp(partialTick, prevCutProgress, cutProgress) : 0.0F;
        return new PartHighlightInfo(false, true, p, spec.boneName);
    }

    @Nullable
    static TorsoAnatomyInfo getTorsoAnatomyInfo(MobRagdollPartBlockEntity blockEntity, float partialTick) {
        ClientSableSession session = findSessionForBlockEntity(blockEntity);
        if (session == null) {
            return null;
        }
        UUID subId = resolvePartSubLevelId(blockEntity, session);
        if (subId == null || !subId.equals(session.torsoSubLevelId)) {
            return null;
        }
        boolean skinningNow = cameraLocked && activeSession == session
                && (lockMode == LockMode.KNIFE_SKIN || lockMode == LockMode.PREP_HAND_SHEARS)
                && session.species.prepType == CarcassSpecies.PrepType.HIDE;
        float skinProg = skinningNow ? Mth.lerp(partialTick, prevPrepProgress, prepProgress) : 0.0F;
        boolean cuttingNow = cameraLocked && activeSession == session
                && lockMode == LockMode.KNIFE_CUT && lockedJointActive;
        float cutProg = cuttingNow ? Mth.lerp(partialTick, prevCutProgress, cutProgress) : 0.0F;
        boolean isLockedSession = cameraLocked && activeSession == session;
        String targetPrepBone = null;
        String targetCutBone = null;
        if (session.prepMask != 0) {
            PrepZoneSpec z = (isLockedSession) ? lockedPrepZone : (hoveredSession == session ? hoveredPrepZone : null);
            if (z != null && (session.prepMask & z.bit) != 0) {
                targetPrepBone = z.boneName;
            }
        } else {
            PartSpec ps = isLockedSession ? lockedPartSpec : (hoveredSession == session ? hoveredPartSpec : null);
            if (ps != null && isTorsoOnlyPart(ps) && (session.partsMask & ps.bit) != 0 && (!ps.isBody || !hasRemainingOuterParts(session))) {
                targetCutBone = ps.boneName;
            }
        }

        return new TorsoAnatomyInfo(
                session.sessionId,
                session.species,
                session.partsMask,
                session.prepMask,
                session.prepMask == 0,
                isTorsoOpened(session),
                hasRemainingOuterParts(session),
                skinningNow,
                skinProg,
                cuttingNow,
                cutProg,
                isLockedSession,
                session.isBaby,
                session.onFire,
                session.woolColor,
                session.villagerProfession,
                targetPrepBone,
                targetCutBone,
                session.organState,
                subId
        );
    }

    record PartHighlightInfo(boolean isPrep, boolean isCut, float progress, @Nullable String targetedBoneName) {
    }

    record TorsoAnatomyInfo(
            UUID sessionId,
            CarcassSpecies species,
            int partsMask,
            int prepMask,
            boolean prepared,
            boolean opened,
            boolean hasRemainingOuterParts,
            boolean isSkinningNow,
            float skinProgress,
            boolean isCuttingNow,
            float cutProgress,
            boolean isCameraLocked,
            boolean isBaby,
            boolean onFire,
            DyeColor woolColor,
            @Nullable ResourceLocation villagerProfession,
            @Nullable String targetedPrepBoneName,
            @Nullable String targetedCutBoneName,
            @Nullable OrganPhysicsSimulation.OrganState organState,
            UUID torsoSubLevelId
    ) {
    }

    private record HorizBasis(Vec3 forward, Vec3 right) {
    }

    private static HorizBasis computeHorizontalBasis(LocalPlayer player) {
        Vec3 look = player.getLookAngle();
        double lx = look.x;
        double lz = look.z;
        double len = Math.hypot(lx, lz);
        if (len < 1.0E-4D) {
            float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
            lx = -Math.sin(yawRad);
            lz = Math.cos(yawRad);
        } else {
            lx /= len;
            lz /= len;
        }
        Vec3 fwd = new Vec3(lx, 0.0D, lz);
        Vec3 right = new Vec3(-lz, 0.0D, lx);
        return new HorizBasis(fwd, right);
    }
}
