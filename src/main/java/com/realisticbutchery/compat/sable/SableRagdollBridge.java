package com.realisticbutchery.compat.sable;

import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.DeathRestPose;
import com.realisticbutchery.butchery.MobCarcassCatalog;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import com.realisticbutchery.network.SableRagdollCutBloodPayload;
import com.realisticbutchery.network.SableRagdollPushPayload;
import com.realisticbutchery.network.SableRagdollSeverPartPayload;
import com.realisticbutchery.network.SableRagdollSkinZonePayload;
import com.realisticbutchery.network.SableRagdollSyncPayload;
import com.realisticbutchery.network.SableRagdollSyncPayload.PartEntry;
import com.realisticbutchery.particle.BloodParticleOptions;
import com.realisticbutchery.registry.ModEntities;
import dev.leo.sableplayerragdoll.api.RagdollAPI;
import dev.leo.sableplayerragdoll.api.RagdollWailingOptions;
import dev.leo.sableplayerragdoll.mob.MobRagdollAssembly;
import dev.leo.sableplayerragdoll.mob.MobRagdollAssemblyData;
import dev.leo.sableplayerragdoll.mob.MobRagdollWhitelist;
import dev.leo.sableplayerragdoll.mob.api.MobRagdollLaunchOptions;
import dev.leo.sableplayerragdoll.mob.api.MobRagdollSession;
import dev.leo.sableplayerragdoll.mob.block.MobPartRole;
import dev.leo.sableplayerragdoll.mob.block.MobRagdollPartBlock;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full in-place Sable Ragdoll butchery server bridge:
 * launches physically-weighted Sable death reactions, keeps animals in Sable ragdolls for
 * skinning & arterial cutting, dismembers real tumbling 3D ragdoll limbs/heads via
 * {@link RagdollAPI#dismemberMob}, and drops items when right-clicked or finished.
 */
final class SableRagdollBridge {
    private static final int RAGDOLL_DURATION_TICKS = 120;
    private static final int CORPSE_DURATION_TICKS = 6000;
    private static final int WAIL_DURATION_TICKS = 28;
    private static final int ASSEMBLY_TIMEOUT_TICKS = 24;
    private static final int STUMP_BLEED_TICKS = 70;
    private static final int SEVERED_PIECE_EXPIRE_TICKS = 600;
    private static final double PLAYER_SYNC_RANGE_SQ = 96.0D * 96.0D;
    private static final double INTERACT_REACH_SQ = 7.2D * 7.2D;

    private static final DustParticleOptions LEATHER_DUST =
            new DustParticleOptions(new Vector3f(0.27F, 0.21F, 0.15F), 0.90F);
    private static final DustParticleOptions FAT_SHAVING =
            new DustParticleOptions(new Vector3f(0.95F, 0.88F, 0.72F), 0.55F);

    private static final Map<ResourceKey<Level>, Map<UUID, SableCarcassSession>> SESSIONS_BY_LEVEL =
            new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<UUID, SeveredPieceRecord>> SEVERED_PIECES_BY_LEVEL =
            new ConcurrentHashMap<>();

    private SableRagdollBridge() {
    }

    private static final class PartBinding {
        final UUID partSubLevelId;
        final String partName;
        final int partOrdinal;
        final boolean isTorso;
        boolean severed;
        @Nullable Vector3d spawnPosePos;
        @Nullable Quaterniond spawnPoseOri;

        PartBinding(UUID partSubLevelId, String partName, int partOrdinal, boolean isTorso) {
            this.partSubLevelId = partSubLevelId;
            this.partName = partName;
            this.partOrdinal = partOrdinal;
            this.isTorso = isTorso;
        }
    }

    private static final class SableCarcassSession {
        final UUID sessionId;
        final UUID sourceEntityUuid;
        final int sourceEntityId;
        final CarcassSpecies species;
        final ResourceLocation variantTexture;
        @Nullable final String variantGeo;
        final int tintColor;
        final float extraScale;
        final boolean isBaby;
        final boolean onFire;
        final DyeColor woolColor;
        final boolean sheared;
        @Nullable final ResourceLocation villagerType;
        @Nullable final ResourceLocation villagerProfession;
        final int villagerLevel;
        final int lootingLevel;
        final int fallSide;
        final float initialBlood;
        final long createdGameTime;
        final Vec3 deferredLinearVelocity;
        final Vec3 deferredAngularVelocity;

        int prepMask;
        int partsMask;
        long assembledGameTime = -1L;
        boolean impulseApplied = false;
        @Nullable UUID torsoSubLevelId;
        Vec3 lastTorsoPos;
        float initialYaw;
        int stumpBleedTicks = 0;
        long lastBloodTick = -100L;

        final Map<UUID, PartBinding> partsBySubLevel = new ConcurrentHashMap<>();
        final List<PartBinding> orderedParts = new ArrayList<>();

        SableCarcassSession(
                UUID sessionId,
                UUID sourceEntityUuid,
                int sourceEntityId,
                CarcassSpecies species,
                ResourceLocation variantTexture,
                @Nullable String variantGeo,
                int tintColor,
                float extraScale,
                boolean isBaby,
                boolean onFire,
                DyeColor woolColor,
                boolean sheared,
                @Nullable ResourceLocation villagerType,
                @Nullable ResourceLocation villagerProfession,
                int villagerLevel,
                int lootingLevel,
                int fallSide,
                float initialBlood,
                Vec3 initialPos,
                float initialYaw,
                long createdGameTime,
                Vec3 deferredLinearVelocity,
                Vec3 deferredAngularVelocity
        ) {
            this.sessionId = sessionId;
            this.sourceEntityUuid = sourceEntityUuid;
            this.sourceEntityId = sourceEntityId;
            this.species = species;
            this.variantTexture = variantTexture;
            this.variantGeo = variantGeo;
            this.tintColor = tintColor;
            this.extraScale = extraScale;
            this.isBaby = isBaby;
            this.onFire = onFire;
            this.woolColor = woolColor;
            this.sheared = sheared;
            this.villagerType = villagerType;
            this.villagerProfession = villagerProfession;
            this.villagerLevel = villagerLevel;
            this.lootingLevel = lootingLevel;
            this.fallSide = fallSide;
            this.initialBlood = initialBlood;
            this.lastTorsoPos = initialPos;
            this.initialYaw = initialYaw;
            this.createdGameTime = createdGameTime;
            this.deferredLinearVelocity = deferredLinearVelocity;
            this.deferredAngularVelocity = deferredAngularVelocity;
            this.prepMask = sheared ? 0 : species.allPrepMask();
            this.partsMask = species.allPartsMask();
        }
    }

    private static final class SeveredPieceRecord {
        final UUID primarySubLevelId;
        @Nullable UUID detachedSubLevelId;
        final List<ItemStack> drops;
        final CarcassSpecies species;
        final long createdGameTime;
        Vec3 lastPos;
        long lastBloodTick = -100L;

        SeveredPieceRecord(
                UUID primarySubLevelId,
                @Nullable UUID detachedSubLevelId,
                List<ItemStack> drops,
                CarcassSpecies species,
                Vec3 lastPos,
                long createdGameTime
        ) {
            this.primarySubLevelId = primarySubLevelId;
            this.detachedSubLevelId = detachedSubLevelId;
            this.drops = drops;
            this.species = species;
            this.lastPos = lastPos;
            this.createdGameTime = createdGameTime;
        }
    }

    static boolean tryStartDeathRagdoll(
            ServerLevel level,
            LivingEntity entity,
            DamageSource damageSource,
            CarcassSpecies species,
            ResourceLocation variantTexture,
            @Nullable String variantGeo,
            int tintColor,
            float extraScale,
            boolean isBaby,
            boolean onFire,
            DyeColor woolColor,
            boolean sheared,
            @Nullable ResourceLocation villagerType,
            @Nullable ResourceLocation villagerProfession,
            int villagerLevel,
            int lootingLevel,
            float initialBlood,
            int fallSide,
            float impactSpeed
    ) {
        if (entity.isRemoved() || RagdollAPI.isMobRagdolled(entity)) {
            return false;
        }
        if (!MobRagdollWhitelist.isAllowed(level, entity.getType())) {
            return false;
        }
        if (!hasNearbyPlayer(level, entity)) {
            return false;
        }

        Vec3 away = computeImpulseDirection(level, entity, damageSource);
        double mass = Math.max(0.25D, species.massScale * (isBaby ? 0.58D : 1.0D));
        double massFactor = Mth.clamp(1.0D / Math.pow(mass, 0.35D), 0.45D, 1.35D);
        boolean intenseKill = impactSpeed > 0.55F || damageSource.is(DamageTypeTags.IS_EXPLOSION);

        // Grounded weighted collapse instead of catapulting heavy animals across the chunk
        double horizSpeed = Mth.clamp((1.15D + impactSpeed * 0.65D + (intenseKill ? 0.55D : 0.0D)) * massFactor, 0.85D, 2.35D);
        double upSpeed = Mth.clamp((0.20D + (intenseKill ? 0.22D : 0.08D)) * massFactor, 0.14D, 0.45D);

        float bodyYaw = entity instanceof Mob mob ? mob.yBodyRot : entity.getYRot();
        double yawRad = Math.toRadians(bodyYaw);
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        // Side-tipping roll torque around forward spine axis so quadrupeds flop onto their side
        double rollDir = fallSide >= 0 ? 1.0D : -1.0D;
        double tipStrength = DeathRestPose.usesHumanoidOrientation(species.rigType) ? 1.4D : 2.35D;

        Vec3 linearVelocity = entity.getDeltaMovement().scale(0.35D).add(away.x * horizSpeed, upSpeed, away.z * horizSpeed);
        Vec3 angularVelocity = new Vec3(
                fwdX * tipStrength * rollDir + (level.random.nextDouble() - 0.5D) * 0.7D,
                (level.random.nextDouble() - 0.5D) * 1.4D,
                fwdZ * tipStrength * rollDir + (level.random.nextDouble() - 0.5D) * 0.7D
        );

        MobRagdollLaunchOptions.Builder optBuilder = MobRagdollLaunchOptions.builder()
                .durationTicks(RAGDOLL_DURATION_TICKS)
                .corpseDurationTicks(CORPSE_DURATION_TICKS)
                .fallApartOnDeath(false);
        if (species.tissueType.hasBloodPool) {
            optBuilder.wailing(RagdollWailingOptions.builder()
                    .stiffness(34.0D)
                    .durationTicks(WAIL_DURATION_TICKS)
                    .intervalTicks(6)
                    .startDelayTicks(2)
                    .build());
        }

        // Freeze dying entity immediately so sword knockback doesn't drift it during the 1-2 tick model extraction roundtrip
        Vec3 frozenPos = entity.position();
        float frozenYaw = entity instanceof Mob mob ? mob.yBodyRot : entity.getYRot();
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hasImpulse = false;
        entity.setYRot(frozenYaw);
        entity.yRotO = frozenYaw;
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.yBodyRot = frozenYaw;
            mob.yBodyRotO = frozenYaw;
        }

        // Launch with ZERO initial velocity so the ragdoll aligns pixel-for-pixel at death pose while syncing for 2 ticks,
        // then apply deferredLinearVelocity / deferredAngularVelocity cleanly in tickLevel.
        MobRagdollSession ragdollSession = RagdollAPI.launchMob(level, entity, Vec3.ZERO, Vec3.ZERO, optBuilder.build());
        if (ragdollSession == null) {
            return false;
        }
        UUID sessionId = MobRagdollAssembly.sessionId(entity);
        if (sessionId == null) {
            RagdollAPI.releaseMob(entity);
            return false;
        }

        SableCarcassSession session = new SableCarcassSession(
                sessionId,
                entity.getUUID(),
                entity.getId(),
                species,
                variantTexture,
                variantGeo,
                tintColor,
                extraScale,
                isBaby,
                onFire,
                woolColor,
                sheared,
                villagerType,
                villagerProfession,
                villagerLevel,
                lootingLevel,
                fallSide,
                initialBlood,
                frozenPos,
                bodyYaw,
                level.getGameTime(),
                linearVelocity,
                angularVelocity
        );
        SESSIONS_BY_LEVEL
                .computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>())
                .put(sessionId, session);

        // Immediately sync source entity ID + VillagerData to nearby clients for zero-gap rendering
        broadcastSync(level, session, false);
        return true;
    }

    static void handleSkinZone(ServerPlayer player, SableRagdollSkinZonePayload payload) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Map<UUID, SableCarcassSession> map = SESSIONS_BY_LEVEL.get(level.dimension());
        if (map == null) {
            return;
        }
        SableCarcassSession session = map.get(payload.sessionId());
        if (session == null || session.assembledGameTime < 0L) {
            return;
        }
        ServerSubLevel torso = resolveSubLevel(level, session.torsoSubLevelId);
        Vec3 center = torso != null ? getSubLevelWorldCenter(torso) : session.lastTorsoPos;
        if (player.getEyePosition().distanceToSqr(center) > INTERACT_REACH_SQ) {
            return;
        }

        PrepZoneSpec zone = session.species.getPrepZone(payload.zoneOrdinal());
        if (zone == null) {
            return;
        }
        int bit = 1 << zone.index;
        if ((session.prepMask & bit) == 0) {
            return;
        }

        InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack held = player.getItemInHand(hand);
        CarcassSpecies.PrepType pt = session.species.prepType;
        boolean validShears = (pt == CarcassSpecies.PrepType.WOOL
                || pt == CarcassSpecies.PrepType.MUSHROOMS
                || pt == CarcassSpecies.PrepType.PUMPKIN)
                && held.getItem() instanceof ShearsItem;
        boolean validBlade = (pt == CarcassSpecies.PrepType.HIDE || pt == CarcassSpecies.PrepType.SHELL)
                && ButcheryWeapons.isSharpWeapon(held);
        if (!held.isEmpty() && !validShears && !validBlade) {
            return;
        }

        session.prepMask &= ~bit;
        int remaining = Integer.bitCount(session.prepMask);
        float precision = Float.isFinite(payload.precisionScore())
                ? Mth.clamp(payload.precisionScore(), 0.0F, 1.0F)
                : 0.75F;

        Vec3 hitPos = center;
        ServerSubLevel clickedSub = resolveSubLevel(level, payload.partSubLevelId());
        if (clickedSub != null) {
            hitPos = getSubLevelWorldCenter(clickedSub);
        }

        MobCarcassCatalog.onSpeciesPrepZoneRemoved(
                session.species,
                level,
                hitPos,
                session.variantTexture.toString(),
                session.woolColor,
                zone,
                remaining,
                precision
        );

        if ((validShears || validBlade) && !player.getAbilities().instabuild) {
            held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }

        if (pt == CarcassSpecies.PrepType.HIDE && session.species.tissueType.hasBloodPool) {
            level.sendParticles(LEATHER_DUST, hitPos.x, hitPos.y + 0.08D, hitPos.z, 7, 0.14D, 0.05D, 0.14D, 0.03D);
            level.sendParticles(FAT_SHAVING, hitPos.x, hitPos.y + 0.06D, hitPos.z, 4, 0.12D, 0.04D, 0.12D, 0.02D);
            spawnSpray(level, session.species, hitPos, 5, 0.35F);
        }
        player.swing(hand, true);
        broadcastSync(level, session, false);
    }

    static void handleCutBlood(ServerPlayer player, SableRagdollCutBloodPayload payload) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Map<UUID, SableCarcassSession> map = SESSIONS_BY_LEVEL.get(level.dimension());
        if (map == null) {
            return;
        }
        SableCarcassSession session = map.get(payload.sessionId());
        if (session == null || !session.species.tissueType.hasBloodPool) {
            return;
        }
        if (!ButcheryWeapons.isSharpWeapon(player.getMainHandItem())) {
            return;
        }
        ServerSubLevel target = resolveSubLevel(level, payload.partSubLevelId());
        Vec3 pos = target != null ? getSubLevelWorldCenter(target) : session.lastTorsoPos;
        if (player.getEyePosition().distanceToSqr(pos) > INTERACT_REACH_SQ) {
            return;
        }

        float p = Mth.clamp(payload.cutProgress(), 0.0F, 1.0F);
        BloodParticleOptions droplet = BloodParticleOptions.forTissue(session.species.tissueType, 0.70F + p * 0.25F, true);
        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(session.species.tissueType, 0.65F);
        int count = p > 0.65F ? 6 : 4;
        for (int i = 0; i < count; i++) {
            level.sendParticles(
                    droplet,
                    pos.x + (level.random.nextDouble() - 0.5D) * 0.14D,
                    pos.y + 0.05D,
                    pos.z + (level.random.nextDouble() - 0.5D) * 0.14D,
                    0,
                    (level.random.nextDouble() - 0.5D) * 0.12D,
                    0.06D + level.random.nextDouble() * 0.10D,
                    (level.random.nextDouble() - 0.5D) * 0.12D,
                    1.0D
            );
        }
        level.sendParticles(mist, pos.x, pos.y + 0.06D, pos.z, 1, 0.06D, 0.04D, 0.06D, 0.02D);

        // Apply subtle tactile downward/lateral blade pressure impulse so the ragdoll twitches & compresses under the knife
        if (target != null) {
            RigidBodyHandle handle = RigidBodyHandle.of(target);
            if (handle.isValid()) {
                double jx = (level.random.nextDouble() - 0.5D) * 0.22D;
                double jz = (level.random.nextDouble() - 0.5D) * 0.22D;
                handle.addLinearAndAngularVelocity(
                        new Vector3d(jx, -0.10D, jz),
                        new Vector3d(jz * 1.4D, (level.random.nextDouble() - 0.5D) * 0.35D, -jx * 1.4D)
                );
            }
        }
    }

    static void handleSeverPart(ServerPlayer player, SableRagdollSeverPartPayload payload) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Map<UUID, SableCarcassSession> map = SESSIONS_BY_LEVEL.get(level.dimension());
        if (map == null) {
            return;
        }
        SableCarcassSession session = map.get(payload.sessionId());
        if (session == null || session.assembledGameTime < 0L) {
            return;
        }

        InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack stack = player.getItemInHand(hand);
        if (!ButcheryWeapons.isSharpWeapon(stack)) {
            return;
        }

        ServerSubLevel torsoSub = resolveSubLevel(level, session.torsoSubLevelId);
        Vec3 torsoPos = torsoSub != null ? getSubLevelWorldCenter(torsoSub) : session.lastTorsoPos;
        if (player.getEyePosition().distanceToSqr(torsoPos) > INTERACT_REACH_SQ) {
            return;
        }

        if (session.prepMask != 0) {
            player.displayClientMessage(Component.translatable(session.species.getPrepRequiredLangKey()), true);
            return;
        }

        PartBinding binding = session.partsBySubLevel.get(payload.partSubLevelId());
        if (binding == null) {
            return;
        }

        if (!binding.isTorso) {
            if (binding.severed) {
                return;
            }
            ServerSubLevel limbSub = resolveSubLevel(level, binding.partSubLevelId);
            Vec3 limbPos = limbSub != null ? getSubLevelWorldCenter(limbSub) : torsoPos;
            Vec3 outward = limbPos.subtract(torsoPos);
            if (outward.horizontalDistanceSqr() < 1.0E-4D) {
                outward = new Vec3(level.random.nextDouble() - 0.5D, 0.0D, level.random.nextDouble() - 0.5D);
            }
            outward = outward.normalize();

            // Physically dismember the 3D limb/head so it rolls and tumbles as a real ragdoll piece!
            UUID detachedId = null;
            try {
                detachedId = RagdollAPI.dismemberMob(level, binding.partSubLevelId);
            } catch (Throwable ignored) {
            }

            UUID launchedId = detachedId != null ? detachedId : binding.partSubLevelId;
            ServerSubLevel detachedSub = resolveSubLevel(level, launchedId);
            if (detachedSub != null) {
                RigidBodyHandle handle = RigidBodyHandle.of(detachedSub);
                if (handle.isValid()) {
                    handle.addLinearAndAngularVelocity(
                            new Vector3d(outward.x * 1.15D, 1.15D, outward.z * 1.15D),
                            new Vector3d(
                                    (level.random.nextDouble() - 0.5D) * 6.5D,
                                    (level.random.nextDouble() - 0.5D) * 5.0D,
                                    (level.random.nextDouble() - 0.5D) * 6.5D
                            )
                    );
                }
            }
            if (torsoSub != null) {
                RigidBodyHandle torsoHandle = RigidBodyHandle.of(torsoSub);
                if (torsoHandle.isValid()) {
                    torsoHandle.addLinearAndAngularVelocity(
                            new Vector3d(-outward.x * 0.35D, 0.25D, -outward.z * 0.35D),
                            new Vector3d(0.0D, (level.random.nextDouble() - 0.5D) * 1.2D, 0.0D)
                    );
                }
            }

            binding.severed = true;
            PartSpec partSpec = binding.partOrdinal >= 0
                    ? resolvePartSpecForSever(session, payload.partOrdinal(), binding.partOrdinal, false)
                    : null;
            if (partSpec != null) {
                session.partsMask &= ~(1 << partSpec.index);
            }

            session.stumpBleedTicks = STUMP_BLEED_TICKS;
            emitHeavySeverFX(level, session.species, limbPos, outward);

            List<ItemStack> drops = partSpec != null
                    ? MobCarcassCatalog.resolvePartDrops(
                            session.species, level, partSpec, session.onFire, session.isBaby, session.woolColor, session.lootingLevel)
                    : MobCarcassCatalog.resolveExtraLimbDrops(session.species, session.onFire, session.isBaby);
            if (!drops.isEmpty() && detachedSub != null) {
                registerSeveredPiece(level, binding.partSubLevelId, detachedId, drops, session.species, limbPos);
            } else {
                for (ItemStack drop : drops) {
                    MobCarcassCatalog.dropStack(level, limbPos, drop);
                }
            }

            damageBladeAndSwing(player, hand, stack);
            broadcastSync(level, session, false);
            return;
        }

        // Torso harvest (ribs, breast, loin, inner core, or final torso split)
        // Non-body torso parts (ribs, loin, breast, etc.) can be cut in ANY order;
        // only the final carcass-destroying "body" split waits until all other parts are severed.
        PartSpec torsoPart = resolvePartSpecForSever(session, payload.partOrdinal(), -1, true);
        if (torsoPart == null) {
            if (!hasRemainingOuterParts(session.species, session.partsMask)) {
                finishAndRemoveSession(level, session);
            }
            return;
        }
        if ("body".equals(torsoPart.boneName)
                && (hasRemainingNonBodyTorsoParts(session.species, session.partsMask)
                || hasRemainingOuterParts(session.species, session.partsMask))) {
            return;
        }

        session.partsMask &= ~(1 << torsoPart.index);
        session.stumpBleedTicks = STUMP_BLEED_TICKS;
        emitHeavySeverFX(level, session.species, torsoPos, new Vec3(0.0D, 1.0D, 0.0D));

        List<ItemStack> drops = MobCarcassCatalog.resolvePartDrops(
                session.species, level, torsoPart, session.onFire, session.isBaby, session.woolColor, session.lootingLevel);
        for (ItemStack drop : drops) {
            MobCarcassCatalog.dropStack(level, torsoPos, drop);
        }

        damageBladeAndSwing(player, hand, stack);

        // If all parts have been butchered, remove the empty carcass cleanly
        if (session.partsMask == 0 || allOuterAndTorsoDone(session)) {
            finishAndRemoveSession(level, session);
        } else {
            broadcastSync(level, session, false);
        }
    }

    static void handlePush(ServerPlayer player, SableRagdollPushPayload payload) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!player.getMainHandItem().isEmpty()) {
            return;
        }
        Map<UUID, SableCarcassSession> map = SESSIONS_BY_LEVEL.get(level.dimension());
        if (map == null) {
            return;
        }
        SableCarcassSession session = map.get(payload.sessionId());
        if (session == null || session.torsoSubLevelId == null) {
            return;
        }
        ServerSubLevel torso = resolveSubLevel(level, session.torsoSubLevelId);
        if (torso == null) {
            return;
        }
        Vec3 torsoPos = getSubLevelWorldCenter(torso);
        if (player.getEyePosition().distanceToSqr(torsoPos) > INTERACT_REACH_SQ) {
            return;
        }
        RigidBodyHandle handle = RigidBodyHandle.of(torso);
        if (!handle.isValid()) {
            return;
        }
        double px = Mth.clamp(payload.pushX(), -2.0F, 2.0F);
        double py = Mth.clamp(payload.pushY(), -0.5F, 1.5F);
        double pz = Mth.clamp(payload.pushZ(), -2.0F, 2.0F);
        double massFactor = Mth.clamp(1.0D / Math.sqrt(Math.max(0.40D, session.species.massScale)), 0.55D, 1.35D);
        Vector3d flipLin = new Vector3d(px * 0.55D * massFactor, Math.max(0.55D, py * 0.85D) * massFactor, pz * 0.55D * massFactor);
        Vector3d flipAng = new Vector3d(pz * 5.6D * massFactor, 0.0D, -px * 5.6D * massFactor);
        handle.addLinearAndAngularVelocity(flipLin, flipAng);
        // Also nudge attached limbs in sync so the whole body rolls smoothly over onto its other side
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        for (PartBinding b : session.orderedParts) {
            if (b.isTorso || b.severed) {
                continue;
            }
            ServerSubLevel limbSub = resolveSubLevel(container, b.partSubLevelId);
            if (limbSub != null) {
                RigidBodyHandle lh = RigidBodyHandle.of(limbSub);
                if (lh.isValid()) {
                    lh.addLinearAndAngularVelocity(
                            new Vector3d(flipLin).mul(0.55D),
                            new Vector3d(flipAng).mul(0.55D)
                    );
                }
            }
        }
        float pitch = Mth.clamp(0.90F / session.species.massScale, 0.60F, 1.40F);
        level.playSound(null, torsoPos.x, torsoPos.y, torsoPos.z,
                session.species == CarcassSpecies.COW ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.WOOL_STEP,
                SoundSource.PLAYERS, 0.42F, pitch);
    }

    static void tickLevel(ServerLevel level) {
        long now = level.getGameTime();
        SubLevelContainer container = SubLevelContainer.getContainer(level);

        Map<UUID, SableCarcassSession> sessionMap = SESSIONS_BY_LEVEL.get(level.dimension());
        if (sessionMap != null && !sessionMap.isEmpty()) {
            for (SableCarcassSession session : List.copyOf(sessionMap.values())) {
                if (!sessionMap.containsKey(session.sessionId)) {
                    continue;
                }
                if (session.assembledGameTime < 0L) {
                    Map<UUID, MobRagdollAssemblyData.Entry> loaded = MobRagdollAssemblyData.loaded(level);
                    MobRagdollAssemblyData.Entry entry = loaded.get(session.sessionId);
                    if (entry != null && !entry.partIds().isEmpty()) {
                        bindAssembledParts(level, session, entry, now);
                        broadcastSync(level, session, false);
                    } else if (now - session.createdGameTime >= ASSEMBLY_TIMEOUT_TICKS) {
                        sessionMap.remove(session.sessionId);
                        spawnFallbackCarcass(level, session);
                        broadcastSync(level, session, true);
                    }
                    continue;
                }

                ServerSubLevel torso = resolveSubLevel(container, session.torsoSubLevelId);
                if (torso == null) {
                    sessionMap.remove(session.sessionId);
                    broadcastSync(level, session, true);
                    continue;
                }
                session.lastTorsoPos = getSubLevelWorldCenter(torso);

                long elapsed = now - session.assembledGameTime;
                if (!session.impulseApplied) {
                    if (elapsed < 2L) {
                        holdPartsAtSpawnPose(container, session);
                    } else {
                        applyDeferredDeathImpulse(container, session);
                        session.impulseApplied = true;
                    }
                }
                boolean wailingBleed = session.species.tissueType.hasBloodPool && elapsed <= WAIL_DURATION_TICKS + 4;
                if (session.stumpBleedTicks > 0) {
                    session.stumpBleedTicks--;
                }
                if ((wailingBleed || session.stumpBleedTicks > 0) && (now - session.lastBloodTick) >= 5L) {
                    session.lastBloodTick = now;
                    spawnSpray(level, session.species, session.lastTorsoPos, wailingBleed ? 3 : 4, 0.40F);
                }
            }
        }

        Map<UUID, SeveredPieceRecord> piecesMap = SEVERED_PIECES_BY_LEVEL.get(level.dimension());
        if (piecesMap != null && !piecesMap.isEmpty()) {
            Set<SeveredPieceRecord> seen = new HashSet<>();
            for (SeveredPieceRecord rec : List.copyOf(piecesMap.values())) {
                if (!seen.add(rec)) {
                    continue;
                }
                UUID checkId = rec.detachedSubLevelId != null ? rec.detachedSubLevelId : rec.primarySubLevelId;
                ServerSubLevel sub = resolveSubLevel(container, checkId);
                if (sub == null) {
                    sub = resolveSubLevel(container, rec.primarySubLevelId);
                }
                if (sub == null || (now - rec.createdGameTime) >= SEVERED_PIECE_EXPIRE_TICKS) {
                    dropSeveredPieceItems(level, piecesMap, rec);
                    if (sub != null) {
                        try {
                            RagdollAPI.removeMobRagdoll(level, sub.getUniqueId(), false);
                        } catch (Throwable ignored) {
                        }
                    }
                    continue;
                }
                rec.lastPos = getSubLevelWorldCenter(sub);
                if (rec.species.tissueType.hasBloodPool && (now - rec.lastBloodTick) >= 6L) {
                    RigidBodyHandle h = RigidBodyHandle.of(sub);
                    if (h.isValid() && h.getLinearVelocity(new Vector3d()).length() > 0.75D) {
                        rec.lastBloodTick = now;
                        spawnSpray(level, rec.species, rec.lastPos, 2, 0.25F);
                    }
                }
            }
        }
    }

    static boolean onRightClickBlock(ServerLevel level, BlockPos pos, Player player) {
        if (!(level.getBlockState(pos).getBlock() instanceof MobRagdollPartBlock)
                || !(level.getBlockEntity(pos) instanceof MobRagdollPartBlockEntity part)) {
            return false;
        }
        Map<UUID, SeveredPieceRecord> piecesMap = SEVERED_PIECES_BY_LEVEL.get(level.dimension());
        if (piecesMap == null || piecesMap.isEmpty()) {
            return false;
        }
        UUID limbId = part.ragdollIdentity().limb();
        SeveredPieceRecord rec = limbId != null ? piecesMap.get(limbId) : null;
        if (rec == null && Sable.HELPER.getContaining(level, pos) instanceof ServerSubLevel sl) {
            rec = piecesMap.get(sl.getUniqueId());
        }
        if (rec == null) {
            return false;
        }

        removeSeveredPieceEntries(piecesMap, rec);
        for (ItemStack drop : rec.drops) {
            if (!drop.isEmpty()) {
                if (!player.addItem(drop)) {
                    MobCarcassCatalog.dropStack(level, player.position(), drop);
                }
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65F, 0.95F + level.random.nextFloat() * 0.20F);

        UUID removeId = rec.detachedSubLevelId != null ? rec.detachedSubLevelId : rec.primarySubLevelId;
        try {
            RagdollAPI.removeMobRagdoll(level, removeId, false);
        } catch (Throwable ignored) {
        }
        return true;
    }

    static void clearLevel(ServerLevel level) {
        SESSIONS_BY_LEVEL.remove(level.dimension());
        SEVERED_PIECES_BY_LEVEL.remove(level.dimension());
    }

    static void clearAll() {
        SESSIONS_BY_LEVEL.clear();
        SEVERED_PIECES_BY_LEVEL.clear();
    }

    private static void bindAssembledParts(
            ServerLevel level,
            SableCarcassSession session,
            MobRagdollAssemblyData.Entry entry,
            long now
    ) {
        session.assembledGameTime = now;
        session.orderedParts.clear();
        session.partsBySubLevel.clear();

        String chosenTorsoName = null;
        for (Map.Entry<String, MobRagdollAssemblyData.PartInfo> e : entry.partInfos().entrySet()) {
            if (e.getValue().role() == MobPartRole.TORSO && entry.partIds().containsKey(e.getKey())) {
                chosenTorsoName = e.getKey();
                break;
            }
        }
        if (chosenTorsoName == null && entry.partIds().containsKey("body")) {
            chosenTorsoName = "body";
        }
        if (chosenTorsoName == null) {
            chosenTorsoName = entry.partIds().keySet().iterator().next();
        }
        session.torsoSubLevelId = entry.partIds().get(chosenTorsoName);

        Set<Integer> usedOrdinals = new HashSet<>();
        Map<String, Integer> assignedOrdinals = new java.util.HashMap<>();

        // Pass 1: Strict bone-name & role+side matching so extra limbs (e.g. Villager arms) never steal head/leg slots
        for (Map.Entry<String, UUID> e : entry.partIds().entrySet()) {
            String partName = e.getKey();
            boolean isTorso = partName.equals(chosenTorsoName)
                    || (entry.partInfos().get(partName) != null && entry.partInfos().get(partName).role() == MobPartRole.TORSO);
            if (isTorso) {
                continue;
            }
            MobPartRole role = entry.partInfos().get(partName) != null
                    ? entry.partInfos().get(partName).role()
                    : MobPartRole.OTHER;
            int ordinal = mapPartToSpecOrdinalStrict(session.species, partName, role, usedOrdinals);
            if (ordinal >= 0) {
                usedOrdinals.add(ordinal);
                assignedOrdinals.put(partName, ordinal);
            }
        }

        // Pass 2: Fallback ONLY for OTHER-role parts when an unused compatible outer PartSpec still exists
        for (Map.Entry<String, UUID> e : entry.partIds().entrySet()) {
            String partName = e.getKey();
            UUID subId = e.getValue();
            boolean isTorso = partName.equals(chosenTorsoName)
                    || (entry.partInfos().get(partName) != null && entry.partInfos().get(partName).role() == MobPartRole.TORSO);
            MobPartRole role = entry.partInfos().get(partName) != null
                    ? entry.partInfos().get(partName).role()
                    : MobPartRole.OTHER;
            int ordinal = -1;
            if (!isTorso) {
                Integer pre = assignedOrdinals.get(partName);
                if (pre != null) {
                    ordinal = pre;
                } else if (role == MobPartRole.OTHER && !partName.toLowerCase(Locale.ROOT).contains("arm")) {
                    for (PartSpec p : session.species.parts()) {
                        if (!isTorsoOnlyPart(p) && !usedOrdinals.contains(p.index)) {
                            ordinal = p.index;
                            usedOrdinals.add(ordinal);
                            break;
                        }
                    }
                }
            }
            PartBinding binding = new PartBinding(subId, partName, ordinal, isTorso);
            ServerSubLevel pSub = resolveSubLevel(level, subId);
            if (pSub != null) {
                binding.spawnPosePos = new Vector3d(pSub.logicalPose().position());
                binding.spawnPoseOri = new Quaterniond(pSub.logicalPose().orientation());
            }
            session.orderedParts.add(binding);
            session.partsBySubLevel.put(subId, binding);
        }
        holdPartsAtSpawnPose(SubLevelContainer.getContainer(level), session);
    }

    private static void holdPartsAtSpawnPose(@Nullable SubLevelContainer container, SableCarcassSession session) {
        if (container == null) {
            return;
        }
        for (PartBinding b : session.orderedParts) {
            ServerSubLevel sub = resolveSubLevel(container, b.partSubLevelId);
            if (sub == null) {
                continue;
            }
            RigidBodyHandle handle = RigidBodyHandle.of(sub);
            if (!handle.isValid()) {
                continue;
            }
            if (b.spawnPosePos != null && b.spawnPoseOri != null) {
                handle.teleport(b.spawnPosePos, b.spawnPoseOri);
            }
            Vector3d curLin = handle.getLinearVelocity(new Vector3d());
            Vector3d curAng = handle.getAngularVelocity(new Vector3d());
            handle.addLinearAndAngularVelocity(curLin.negate(), curAng.negate());
        }
    }

    private static void applyDeferredDeathImpulse(@Nullable SubLevelContainer container, SableCarcassSession session) {
        if (container == null) {
            return;
        }
        Vector3d lin = new Vector3d(
                session.deferredLinearVelocity.x,
                session.deferredLinearVelocity.y,
                session.deferredLinearVelocity.z
        );
        Vector3d ang = new Vector3d(
                session.deferredAngularVelocity.x,
                session.deferredAngularVelocity.y,
                session.deferredAngularVelocity.z
        );
        for (PartBinding b : session.orderedParts) {
            ServerSubLevel sub = resolveSubLevel(container, b.partSubLevelId);
            if (sub == null) {
                continue;
            }
            RigidBodyHandle handle = RigidBodyHandle.of(sub);
            if (handle.isValid()) {
                handle.addLinearAndAngularVelocity(lin, ang);
            }
        }
    }

    private static int mapPartToSpecOrdinalStrict(
            CarcassSpecies species,
            String rawName,
            MobPartRole role,
            Set<Integer> usedOrdinals
    ) {
        String name = rawName.toLowerCase(Locale.ROOT);
        boolean isLeft = name.contains("left") || name.endsWith("_l");
        boolean isRight = name.contains("right") || name.endsWith("_r");
        boolean isFront = name.contains("front");
        boolean isBack = name.contains("hind") || name.contains("back") || name.contains("rear");

        // 1. Direct bone-name match
        for (PartSpec p : species.parts()) {
            if (!isTorsoOnlyPart(p) && p.boneName.equalsIgnoreCase(rawName) && !usedOrdinals.contains(p.index)) {
                return p.index;
            }
        }

        // 2. Strict role + side matching (never steal head/leg for an unmapped arm like Villager crossed arms)
        for (PartSpec p : species.parts()) {
            if (isTorsoOnlyPart(p) || usedOrdinals.contains(p.index)) {
                continue;
            }
            String bn = p.boneName;
            switch (role) {
                case HEAD -> {
                    if (bn.startsWith("head")) {
                        if ((!isLeft && !isRight) || (isLeft && bn.contains("left")) || (isRight && bn.contains("right"))) {
                            return p.index;
                        }
                    }
                }
                case ARM -> {
                    if (bn.startsWith("arm_") || bn.startsWith("leg_front_") || bn.startsWith("rods_") || bn.startsWith("tentacles_")) {
                        if ((isLeft && bn.contains("left")) || (isRight && bn.contains("right")) || (!isLeft && !isRight)) {
                            return p.index;
                        }
                    }
                }
                case LEG -> {
                    boolean frontLegMatch = isFront && bn.startsWith("leg_front_");
                    boolean backLegMatch = isBack && bn.startsWith("leg_back_");
                    boolean genericLegMatch = !isFront && !isBack && bn.startsWith("leg");
                    if (frontLegMatch || backLegMatch || genericLegMatch) {
                        if ((isLeft && bn.contains("left")) || (isRight && bn.contains("right")) || (!isLeft && !isRight)) {
                            return p.index;
                        }
                    }
                }
                case WING -> {
                    if (bn.startsWith("wing_") || bn.startsWith("fin_")) {
                        if ((isLeft && bn.contains("left")) || (isRight && bn.contains("right")) || (!isLeft && !isRight)) {
                            return p.index;
                        }
                    }
                }
                case TAIL -> {
                    if ("tail".equals(bn) || "abdomen".equals(bn)) {
                        return p.index;
                    }
                }
                default -> {
                }
            }
        }
        return -1;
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

    @Nullable
    private static PartSpec resolvePartSpecForSever(
            SableCarcassSession session,
            int requestedOrdinal,
            int bindingOrdinal,
            boolean torsoMode
    ) {
        if (!torsoMode) {
            if (bindingOrdinal >= 0) {
                PartSpec b = session.species.getPart(bindingOrdinal);
                if (b != null && !isTorsoOnlyPart(b) && (session.partsMask & (1 << b.index)) != 0) {
                    return b;
                }
            }
            if (requestedOrdinal >= 0) {
                PartSpec req = session.species.getPart(requestedOrdinal);
                if (req != null && !isTorsoOnlyPart(req) && (session.partsMask & (1 << req.index)) != 0) {
                    return req;
                }
            }
            return null;
        }
        if (requestedOrdinal >= 0) {
            PartSpec req = session.species.getPart(requestedOrdinal);
            if (req != null && isTorsoOnlyPart(req) && (session.partsMask & (1 << req.index)) != 0) {
                return req;
            }
        }
        return findNextRemainingPart(session.species, session.partsMask, true);
    }

    @Nullable
    private static PartSpec findNextRemainingPart(CarcassSpecies species, int mask, boolean torsoFirst) {
        PartSpec bodyPart = null;
        for (PartSpec p : species.parts()) {
            if ((mask & (1 << p.index)) == 0) {
                continue;
            }
            boolean isTorso = isTorsoOnlyPart(p);
            if (torsoFirst && !isTorso) {
                continue;
            }
            if ("body".equals(p.boneName)) {
                bodyPart = p;
                continue;
            }
            return p;
        }
        return bodyPart;
    }

    private static boolean hasRemainingOuterParts(CarcassSpecies species, int mask) {
        for (PartSpec p : species.parts()) {
            if ((mask & (1 << p.index)) != 0 && !isTorsoOnlyPart(p)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRemainingNonBodyTorsoParts(CarcassSpecies species, int mask) {
        for (PartSpec p : species.parts()) {
            if ((mask & (1 << p.index)) != 0 && isTorsoOnlyPart(p) && !"body".equals(p.boneName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean allOuterAndTorsoDone(SableCarcassSession session) {
        return findNextRemainingPart(session.species, session.partsMask, false) == null;
    }

    private static void finishAndRemoveSession(ServerLevel level, SableCarcassSession session) {
        Map<UUID, SableCarcassSession> map = SESSIONS_BY_LEVEL.get(level.dimension());
        if (map != null) {
            map.remove(session.sessionId);
        }
        UUID removeId = session.torsoSubLevelId != null
                ? session.torsoSubLevelId
                : (!session.orderedParts.isEmpty() ? session.orderedParts.get(0).partSubLevelId : session.sessionId);
        try {
            RagdollAPI.removeMobRagdoll(level, removeId, false);
        } catch (Throwable ignored) {
        }
        broadcastSync(level, session, true);
    }

    private static void registerSeveredPiece(
            ServerLevel level,
            UUID primarySubLevelId,
            @Nullable UUID detachedSubLevelId,
            List<ItemStack> drops,
            CarcassSpecies species,
            Vec3 pos
    ) {
        SeveredPieceRecord rec = new SeveredPieceRecord(
                primarySubLevelId, detachedSubLevelId, drops, species, pos, level.getGameTime());
        Map<UUID, SeveredPieceRecord> map = SEVERED_PIECES_BY_LEVEL
                .computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        map.put(primarySubLevelId, rec);
        if (detachedSubLevelId != null) {
            map.put(detachedSubLevelId, rec);
        }
    }

    private static void dropSeveredPieceItems(
            ServerLevel level,
            Map<UUID, SeveredPieceRecord> piecesMap,
            SeveredPieceRecord rec
    ) {
        removeSeveredPieceEntries(piecesMap, rec);
        for (ItemStack drop : rec.drops) {
            MobCarcassCatalog.dropStack(level, rec.lastPos, drop);
        }
    }

    private static void removeSeveredPieceEntries(Map<UUID, SeveredPieceRecord> map, SeveredPieceRecord rec) {
        map.remove(rec.primarySubLevelId, rec);
        if (rec.detachedSubLevelId != null) {
            map.remove(rec.detachedSubLevelId, rec);
        }
    }

    private static void broadcastSync(ServerLevel level, SableCarcassSession session, boolean removed) {
        List<PartEntry> entries = new ArrayList<>(session.orderedParts.size());
        for (PartBinding b : session.orderedParts) {
            entries.add(new PartEntry(b.partSubLevelId, b.partName, b.partOrdinal, b.severed, b.isTorso));
        }
        SableRagdollSyncPayload payload = new SableRagdollSyncPayload(
                session.sessionId,
                session.sourceEntityUuid,
                session.sourceEntityId,
                session.species.id,
                session.isBaby,
                session.onFire,
                session.woolColor.getId(),
                session.villagerType != null ? session.villagerType.toString() : "",
                session.villagerProfession != null ? session.villagerProfession.toString() : "",
                session.villagerLevel,
                session.prepMask,
                session.partsMask,
                removed,
                entries
        );
        Vec3 pos = session.lastTorsoPos;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= PLAYER_SYNC_RANGE_SQ) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private static void emitHeavySeverFX(ServerLevel level, CarcassSpecies species, Vec3 pos, Vec3 outward) {
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.72F, 0.85F + level.random.nextFloat() * 0.20F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 0.75F, 0.80F + level.random.nextFloat() * 0.25F);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.68F, 0.75F);

        if (!species.tissueType.hasBloodPool) {
            return;
        }
        int baseCount = Math.round(28 * species.massScale);
        BloodParticleOptions fountain = BloodParticleOptions.forTissue(species.tissueType, 1.05F, true);
        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 0.90F);
        for (int i = 0; i < Math.min(48, baseCount); i++) {
            double spd = 0.14D + level.random.nextDouble() * 0.18D;
            level.sendParticles(
                    fountain,
                    pos.x + (level.random.nextDouble() - 0.5D) * 0.18D,
                    pos.y + 0.08D,
                    pos.z + (level.random.nextDouble() - 0.5D) * 0.18D,
                    0,
                    outward.x * spd + (level.random.nextDouble() - 0.5D) * 0.12D,
                    0.12D + level.random.nextDouble() * 0.16D,
                    outward.z * spd + (level.random.nextDouble() - 0.5D) * 0.12D,
                    1.0D
            );
        }
        level.sendParticles(mist, pos.x, pos.y + 0.10D, pos.z, 6, 0.14D, 0.08D, 0.14D, 0.04D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHER_WART_BLOCK.defaultBlockState()),
                pos.x, pos.y + 0.08D, pos.z, 8, 0.14D, 0.08D, 0.14D, 0.09D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()),
                pos.x, pos.y + 0.08D, pos.z, 4, 0.10D, 0.06D, 0.10D, 0.08D);
    }

    private static void spawnSpray(ServerLevel level, CarcassSpecies species, Vec3 pos, int count, float sizeMult) {
        if (!species.tissueType.hasBloodPool) {
            return;
        }
        BloodParticleOptions droplet = BloodParticleOptions.forTissue(species.tissueType, 0.65F * sizeMult + 0.30F, false);
        for (int i = 0; i < count; i++) {
            level.sendParticles(
                    droplet,
                    pos.x + (level.random.nextDouble() - 0.5D) * 0.24D,
                    pos.y + 0.06D,
                    pos.z + (level.random.nextDouble() - 0.5D) * 0.24D,
                    0,
                    (level.random.nextDouble() - 0.5D) * 0.09D,
                    0.05D + level.random.nextDouble() * 0.07D,
                    (level.random.nextDouble() - 0.5D) * 0.09D,
                    1.0D
            );
        }
    }

    private static void damageBladeAndSwing(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        player.swing(hand, true);
        if (!player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
    }

    @Nullable
    private static ServerSubLevel resolveSubLevel(ServerLevel level, @Nullable UUID id) {
        if (id == null) {
            return null;
        }
        return resolveSubLevel(SubLevelContainer.getContainer(level), id);
    }

    @Nullable
    private static ServerSubLevel resolveSubLevel(@Nullable SubLevelContainer container, @Nullable UUID id) {
        if (container == null || id == null) {
            return null;
        }
        if (container.getSubLevel(id) instanceof ServerSubLevel sl && !sl.isRemoved()) {
            return sl;
        }
        return null;
    }

    private static Vec3 getSubLevelWorldCenter(ServerSubLevel subLevel) {
        try {
            return subLevel.logicalPose().transformPosition(Vec3.atCenterOf(subLevel.getPlot().getCenterBlock()));
        } catch (Throwable ignored) {
            var pos = subLevel.logicalPose().position();
            return new Vec3(pos.x(), pos.y(), pos.z());
        }
    }

    private static void spawnFallbackCarcass(ServerLevel level, SableCarcassSession session) {
        CarcassSpecies species = session.species;
        AbstractCarcassEntity carcass;
        if (species == CarcassSpecies.CHICKEN) {
            carcass = ModEntities.CHICKEN_CARCASS.get().create(level);
        } else if (species == CarcassSpecies.PIG) {
            carcass = ModEntities.PIG_CARCASS.get().create(level);
        } else if (species == CarcassSpecies.COW) {
            carcass = ModEntities.COW_CARCASS.get().create(level);
        } else if (species == CarcassSpecies.SHEEP) {
            carcass = ModEntities.SHEEP_CARCASS.get().create(level);
            if (carcass != null) {
                carcass.setWoolColor(session.woolColor);
                if (session.sheared) {
                    carcass.setPreparedState(true);
                }
            }
        } else {
            UniversalCarcassEntity uni = ModEntities.UNIVERSAL_CARCASS.get().create(level);
            if (uni != null) {
                uni.initSpecies(species, session.variantTexture, session.variantGeo,
                        session.extraScale, session.tintColor, session.lootingLevel);
                if (session.villagerType != null && session.villagerProfession != null) {
                    uni.setVillagerProfile(session.villagerType, session.villagerProfession, session.villagerLevel);
                }
            }
            carcass = uni;
        }
        if (carcass == null) {
            return;
        }
        double groundY = findGroundFloorY(level, session.lastTorsoPos.x, session.lastTorsoPos.y, session.lastTorsoPos.z);
        int seed = level.random.nextInt();
        carcass.setBabyCarcass(session.isBaby);
        carcass.setSinged(session.onFire);
        carcass.moveTo(session.lastTorsoPos.x, groundY, session.lastTorsoPos.z, session.initialYaw, 0.0F);
        carcass.initSettledFromRagdoll(seed == 0 ? 1 : seed, session.fallSide, DeathRestPose.P00_SIDE_CLASSIC.index, session.initialBlood);
        level.addFreshEntity(carcass);
    }

    private static double findGroundFloorY(ServerLevel level, double x, double y, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.floor(y + 0.35D);
        int minY = Math.max(level.getMinBuildHeight(), startY - 3);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (int by = startY; by >= minY; by--) {
            mpos.set(bx, by, bz);
            BlockState state = level.getBlockState(mpos);
            VoxelShape shape = state.getCollisionShape(level, mpos);
            if (!shape.isEmpty()) {
                double topY = by + shape.max(Direction.Axis.Y);
                if (topY <= y + 0.65D) {
                    return topY;
                }
            }
        }
        return y;
    }

    private static boolean hasNearbyPlayer(ServerLevel level, LivingEntity entity) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) <= PLAYER_SYNC_RANGE_SQ) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 computeImpulseDirection(ServerLevel level, LivingEntity entity, DamageSource source) {
        double dx = 0.0D;
        double dz = 0.0D;
        Entity attacker = source.getEntity();
        if (attacker != null) {
            dx = entity.getX() - attacker.getX();
            dz = entity.getZ() - attacker.getZ();
        }
        if (Math.hypot(dx, dz) < 1.0E-4D) {
            Vec3 motion = entity.getDeltaMovement();
            dx = motion.x;
            dz = motion.z;
        }
        if (Math.hypot(dx, dz) < 1.0E-4D) {
            double ang = level.random.nextDouble() * Math.PI * 2.0D;
            dx = Math.cos(ang);
            dz = Math.sin(ang);
        }
        double len = Math.hypot(dx, dz);
        return new Vec3(dx / len, 0.0D, dz / len);
    }
}
