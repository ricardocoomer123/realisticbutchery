package com.realisticbutchery.entity;

import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassDeathAnimation;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.DeathChoreography;
import com.realisticbutchery.butchery.DeathRestPose;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.item.ButcherKnifeItem;
import com.realisticbutchery.network.KnifeChopPayload;
import com.realisticbutchery.network.TurnCarcassPayload;
import com.realisticbutchery.particle.BloodParticleOptions;
import com.realisticbutchery.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Shared physical ground-carcass base entity for RealisticButchery (Chicken, Pig, Cow, Sheep).
 * Handles gravity, water buoyancy, procedural death parameters, atomic spawn sync, Lead rope dragging,
 * blood pool accumulation, preparation stages, free-order limb severing, and NBT persistence.
 */
public abstract class AbstractCarcassEntity extends Entity implements GeoEntity, IEntityWithComplexSpawn {
    public static final String POSE_CONTROLLER = "pose_controller";
    public static final String REACTION_CONTROLLER = "reaction_controller";
    public static final int TURN_DURATION_TICKS = 18;
    public static final float BABY_SCALE = 0.55F;
    public static final int HIT_ZONE_FLANK = 0;
    public static final int HIT_ZONE_HEAD = 1;
    public static final int HIT_ZONE_FRONT = 2;
    public static final int HIT_ZONE_REAR = 3;

    private static final RawAnimation[] DEATH_ANIMS_L = buildDeathAnims(true);
    private static final RawAnimation[] DEATH_ANIMS_R = buildDeathAnims(false);
    private static final RawAnimation[] REST_ANIMS_L = buildRestAnims(true);
    private static final RawAnimation[] REST_ANIMS_R = buildRestAnims(false);
    private static final RawAnimation ANIM_DRAG_L =
            RawAnimation.begin().thenLoop("anim.drag_l");
    private static final RawAnimation ANIM_DRAG_R =
            RawAnimation.begin().thenLoop("anim.drag_r");
    private static final RawAnimation ANIM_SLICE_PRESSURE =
            RawAnimation.begin().thenLoop("anim.slice_pressure");
    private static final RawAnimation ANIM_PLUCK_HOLD =
            RawAnimation.begin().thenLoop("anim.pluck_hold");
    private static final RawAnimation ANIM_SEVER_RECOIL =
            RawAnimation.begin().thenPlay("anim.sever_recoil");
    private static final RawAnimation ANIM_PLUCK_TUG =
            RawAnimation.begin().thenPlay("anim.pluck_tug");

    private static RawAnimation[] buildDeathAnims(boolean leftFall) {
        DeathChoreography[] all = DeathChoreography.values();
        RawAnimation[] arr = new RawAnimation[all.length];
        for (int i = 0; i < all.length; i++) {
            String restAnim = DeathRestPose.byIndex(all[i].restPoseIndex).getRestAnimationName(leftFall);
            arr[i] = RawAnimation.begin()
                    .thenPlay(all[i].getAnimationName(leftFall))
                    .thenLoop(restAnim);
        }
        return arr;
    }

    private static RawAnimation getDeathAnimation(int style, boolean leftFall) {
        int idx = Math.floorMod(style, DeathChoreography.COUNT);
        return leftFall ? DEATH_ANIMS_L[idx] : DEATH_ANIMS_R[idx];
    }

    private static RawAnimation[] buildRestAnims(boolean leftFall) {
        DeathRestPose[] all = DeathRestPose.values();
        RawAnimation[] arr = new RawAnimation[all.length];
        for (int i = 0; i < all.length; i++) {
            arr[i] = RawAnimation.begin().thenLoop(all[i].getRestAnimationName(leftFall));
        }
        return arr;
    }

    private static RawAnimation getRestAnimation(int restPoseIdx, boolean leftFall) {
        int idx = Math.floorMod(restPoseIdx, DeathRestPose.COUNT);
        return leftFall ? REST_ANIMS_L[idx] : REST_ANIMS_R[idx];
    }

    private static final EntityDataAccessor<Integer> DATA_PARTS_MASK =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PREP_MASK =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SETTLED =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BABY =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SINGED =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_WOOL_COLOR =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DEATH_SEED =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FALL_SIDE =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_IMPACT_SPEED =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DEATH_STYLE =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_REST_POSE =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BLOOD_LEVEL =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LEASH_HOLDER_ID =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HIT_DIR_X =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIT_DIR_Z =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_NUDGE_SEQ =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_NUDGE_IMPULSE_X =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_NUDGE_IMPULSE_Z =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_HIT_ZONE =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLIPPED =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_TURN_YAW_DEG =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_STUMP_BLEED_PART =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STUMP_BLEED_TICKS =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BLEEDING_STUMPS_MASK =
            SynchedEntityData.defineId(AbstractCarcassEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions CRIMSON_DROPLET =
            new DustParticleOptions(new Vector3f(0.78F, 0.04F, 0.04F), 1.05F);
    private static final DustParticleOptions LEATHER_DUST =
            new DustParticleOptions(new Vector3f(0.27F, 0.21F, 0.15F), 0.90F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float dragBlend;
    private float prevDragBlend;
    private int lastObservedNudgeSeq;
    private int nudgeTicks = 99;
    private int prevNudgeTicks = 99;
    private long lastPrepServerTick = -100L;
    private boolean clientSlicingPressure;
    private boolean clientPrepTugActive;
    private float clientTurnDragProgress;
    private float prevClientTurnDragProgress;
    private float clientTurnDragAxisX = 0.0F;
    private float clientTurnDragAxisZ = 1.0F;
    private int deathTicks;
    private int prevDeathTicks;
    private boolean impactThudPlayed;
    private boolean headSlapPlayed;
    private boolean spawnedSettled;
    private int turnAnimTicks;
    private int prevTurnAnimTicks;
    private float turnAxisX = 0.0F;
    private float turnAxisZ = 1.0F;
    private boolean turnStartFlipped;
    private float turnStartYawDeg;
    private float turnStartAngleRad;
    private boolean turnPredicted;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYRot;
    private final int[] stumpBleedTimers = new int[16];
    private int postSeverGushTicks = 0;
    private int postSeverGushPart = -1;

    protected AbstractCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.blocksBuilding = true;
        this.noPhysics = false;
        this.entityData.set(DATA_PARTS_MASK, getSpecies().allPartsMask());
        this.entityData.set(DATA_PREP_MASK, getSpecies().allPrepMask());
        if (!level.isClientSide) {
            int seed = this.random.nextInt();
            if (seed == 0) {
                seed = 1;
            }
            int side = (seed & 1) == 0 ? 1 : -1;
            this.entityData.set(DATA_DEATH_SEED, seed);
            this.entityData.set(DATA_FALL_SIDE, side);
            this.entityData.set(DATA_DEATH_STYLE, Math.floorMod(seed >>> 3, DeathChoreography.COUNT));
            this.entityData.set(DATA_HIT_DIR_X, (float) side);
            this.entityData.set(DATA_HIT_DIR_Z, ((seed >>> 8) & 1) == 0 ? 0.25F : -0.25F);
            this.entityData.set(DATA_HIT_ZONE, HIT_ZONE_FLANK);
        }
    }

    protected final void resetMasksForSpecies(CarcassSpecies species) {
        this.entityData.set(DATA_PARTS_MASK, species.allPartsMask());
        this.entityData.set(DATA_PREP_MASK, species.allPrepMask());
    }

    public abstract CarcassSpecies getSpecies();

    protected abstract ItemStack createPickupStack();

    protected abstract void ejectSeveredItems(ServerLevel serverLevel, PartSpec part);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PARTS_MASK, 0x1FF);
        builder.define(DATA_PREP_MASK, CarcassSpecies.ALL_PREP_MASK);
        builder.define(DATA_SETTLED, false);
        builder.define(DATA_BABY, false);
        builder.define(DATA_SINGED, false);
        builder.define(DATA_WOOL_COLOR, DyeColor.WHITE.getId());
        builder.define(DATA_DEATH_SEED, 0);
        builder.define(DATA_FALL_SIDE, 1);
        builder.define(DATA_IMPACT_SPEED, 0.25F);
        builder.define(DATA_DEATH_STYLE, 0);
        builder.define(DATA_REST_POSE, 0);
        builder.define(DATA_BLOOD_LEVEL, 0.0F);
        builder.define(DATA_LEASH_HOLDER_ID, -1);
        builder.define(DATA_HIT_DIR_X, 1.0F);
        builder.define(DATA_HIT_DIR_Z, 0.0F);
        builder.define(DATA_NUDGE_SEQ, 0);
        builder.define(DATA_NUDGE_IMPULSE_X, 0.0F);
        builder.define(DATA_NUDGE_IMPULSE_Z, 0.0F);
        builder.define(DATA_HIT_ZONE, HIT_ZONE_FLANK);
        builder.define(DATA_FLIPPED, false);
        builder.define(DATA_TURN_YAW_DEG, 0.0F);
        builder.define(DATA_STUMP_BLEED_PART, -1);
        builder.define(DATA_STUMP_BLEED_TICKS, 0);
        builder.define(DATA_BLEEDING_STUMPS_MASK, 0);
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(getDeathSeed());
        buffer.writeByte(getFallSide() >= 0 ? 1 : -1);
        buffer.writeFloat(getImpactSpeed());
        buffer.writeByte(getDeathStyle());
        buffer.writeByte(getRestPoseIndex());
        buffer.writeFloat(getHitDirX());
        buffer.writeFloat(getHitDirZ());
        buffer.writeByte(getHitZone());
        buffer.writeBoolean(isFlippedOver());
        buffer.writeFloat(getTurnYawDeg());
        buffer.writeByte(getWoolColor().getId());
        buffer.writeBoolean(isBabyCarcass());
        buffer.writeBoolean(isSinged());
        buffer.writeInt(getPrepMask());
        buffer.writeInt(getPartsMask());

        DeathChoreography choreo = DeathChoreography.byIndex(getDeathStyle());
        int settleTicks = choreo.settleTick;
        boolean settled = isSettled();
        int syncedDeathTicks = settled ? settleTicks + 4 : this.deathTicks;
        buffer.writeBoolean(settled);
        buffer.writeVarInt(syncedDeathTicks);
        Vec3 delta = this.getDeltaMovement();
        buffer.writeDouble(delta.x);
        buffer.writeDouble(delta.y);
        buffer.writeDouble(delta.z);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        this.entityData.set(DATA_DEATH_SEED, buffer.readInt());
        this.entityData.set(DATA_FALL_SIDE, buffer.readByte() >= 0 ? 1 : -1);
        this.entityData.set(DATA_IMPACT_SPEED, Mth.clamp(buffer.readFloat(), 0.0F, 1.5F));
        this.entityData.set(DATA_DEATH_STYLE, Mth.clamp(buffer.readByte(), 0, DeathChoreography.COUNT - 1));
        this.entityData.set(DATA_REST_POSE, Mth.clamp(buffer.readByte(), 0, DeathRestPose.COUNT - 1));
        this.entityData.set(DATA_HIT_DIR_X, Mth.clamp(buffer.readFloat(), -1.0F, 1.0F));
        this.entityData.set(DATA_HIT_DIR_Z, Mth.clamp(buffer.readFloat(), -1.0F, 1.0F));
        this.entityData.set(DATA_HIT_ZONE, Mth.clamp(buffer.readByte(), HIT_ZONE_FLANK, HIT_ZONE_REAR));
        this.entityData.set(DATA_FLIPPED, buffer.readBoolean());
        this.entityData.set(DATA_TURN_YAW_DEG, Mth.wrapDegrees(buffer.readFloat()));
        this.entityData.set(DATA_WOOL_COLOR, DyeColor.byId(buffer.readByte()).getId());
        this.entityData.set(DATA_BABY, buffer.readBoolean());
        this.entityData.set(DATA_SINGED, buffer.readBoolean());
        this.entityData.set(DATA_PREP_MASK, buffer.readInt());
        this.entityData.set(DATA_PARTS_MASK, buffer.readInt());
        this.refreshDimensions();

        DeathChoreography choreo = DeathChoreography.byIndex(getDeathStyle());
        int settleTicks = choreo.settleTick;
        int impactTick = choreo.impactTick;
        int headSlapTick = choreo.headSlapTick;

        boolean settled = buffer.readBoolean();
        int syncedDeathTicks = Mth.clamp(buffer.readVarInt(), 0, 64);
        double vx = buffer.readDouble();
        double vy = buffer.readDouble();
        double vz = buffer.readDouble();
        this.entityData.set(DATA_SETTLED, settled);
        this.spawnedSettled = settled;
        this.deathTicks = settled ? settleTicks + 4 : syncedDeathTicks;
        this.prevDeathTicks = this.deathTicks;
        if (this.deathTicks >= impactTick) {
            this.impactThudPlayed = true;
        }
        if (this.deathTicks >= headSlapTick) {
            this.headSlapPlayed = true;
        }
        this.lastObservedNudgeSeq = getNudgeSeq();
        this.setDeltaMovement(vx, vy, vz);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BABY.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(getBabyScale());
    }

    public boolean isBabyCarcass() {
        return this.entityData.get(DATA_BABY);
    }

    public void setBabyCarcass(boolean baby) {
        this.entityData.set(DATA_BABY, baby);
        this.refreshDimensions();
    }

    public float getBabyScale() {
        return isBabyCarcass() ? BABY_SCALE : 1.0F;
    }

    public float getVisualTotalScale() {
        return getSpecies().visualScale * getBabyScale();
    }

    public float getEffectiveMassScale() {
        return getSpecies().massScale * (isBabyCarcass() ? 0.58F : 1.0F);
    }

    public float getClientTurnDragProgress(float partialTick) {
        return Mth.lerp(partialTick, this.prevClientTurnDragProgress, this.clientTurnDragProgress);
    }

    public float getClientTurnDragAxisX() {
        return this.clientTurnDragAxisX;
    }

    public float getClientTurnDragAxisZ() {
        return this.clientTurnDragAxisZ;
    }

    public void setClientTurnDrag(float progress, float dragSign) {
        setClientTurnDrag(progress, 0.0F, dragSign >= 0.0F ? 1.0F : -1.0F);
    }

    public void setClientTurnDrag(float progress, float axisLocalX, float axisLocalZ) {
        this.clientTurnDragProgress = Mth.clamp(progress, 0.0F, 1.0F);
        float len = (float) Math.hypot(axisLocalX, axisLocalZ);
        if (len > 1.0E-4F) {
            this.clientTurnDragAxisX = axisLocalX / len;
            this.clientTurnDragAxisZ = axisLocalZ / len;
        }
    }

    public boolean isFlippedOver() {
        return this.entityData.get(DATA_FLIPPED);
    }

    public void setFlippedOver(boolean flipped) {
        this.entityData.set(DATA_FLIPPED, flipped);
    }

    public float getTurnYawDeg() {
        return this.entityData.get(DATA_TURN_YAW_DEG);
    }

    public void setTurnYawDeg(float turnYawDeg) {
        this.entityData.set(DATA_TURN_YAW_DEG, Float.isFinite(turnYawDeg) ? Mth.wrapDegrees(turnYawDeg) : 0.0F);
    }

    public boolean isTurningOver() {
        return this.turnAnimTicks > 0;
    }

    public int getTurnAnimTicks() {
        return this.turnAnimTicks;
    }

    public float getTurnAxisX() {
        return this.turnAxisX;
    }

    public float getTurnAxisZ() {
        return this.turnAxisZ;
    }

    public void startPredictedClientTurn(float axisLocalX, float axisLocalZ, float currentHeaveDeg) {
        float len = (float) Math.hypot(axisLocalX, axisLocalZ);
        float ax = len > 1.0E-4F ? (axisLocalX / len) : 0.0F;
        float az = len > 1.0E-4F ? (axisLocalZ / len) : 1.0F;
        this.turnAxisX = ax;
        this.turnAxisZ = az;
        this.turnStartFlipped = isFlippedOver();
        this.turnStartYawDeg = getTurnYawDeg();
        this.turnStartAngleRad = currentHeaveDeg * Mth.DEG_TO_RAD;
        this.turnAnimTicks = TURN_DURATION_TICKS;
        this.prevTurnAnimTicks = TURN_DURATION_TICKS;
        this.turnPredicted = true;
        this.clientTurnDragProgress = 0.0F;
        this.prevClientTurnDragProgress = 0.0F;
        this.spawnedSettled = true;
    }

    public void startClientTurnAnimation(
            float axisLocalX,
            float axisLocalZ,
            boolean fromFlipped,
            float fromTurnYawDeg,
            boolean toFlipped,
            float toTurnYawDeg
    ) {
        float len = (float) Math.hypot(axisLocalX, axisLocalZ);
        float ax = len > 1.0E-4F ? (axisLocalX / len) : 0.0F;
        float az = len > 1.0E-4F ? (axisLocalZ / len) : 1.0F;
        if (this.turnPredicted && this.turnAnimTicks > 0 && (this.turnAxisX * ax + this.turnAxisZ * az) > 0.75F) {
            // Merge seamlessly with client prediction without resetting or snapping the roll arc
            this.turnPredicted = false;
            return;
        }
        this.turnPredicted = false;
        this.turnAxisX = ax;
        this.turnAxisZ = az;
        this.turnStartFlipped = fromFlipped;
        this.turnStartYawDeg = fromTurnYawDeg;
        this.turnStartAngleRad = 0.0F;
        this.turnAnimTicks = TURN_DURATION_TICKS;
        this.prevTurnAnimTicks = TURN_DURATION_TICKS;
        this.spawnedSettled = true;
    }

    public float getTurnNormalizedProgress(float partialTick) {
        if (this.turnAnimTicks <= 0 && this.prevTurnAnimTicks <= 0) {
            return 0.0F;
        }
        float interpTicks = Mth.lerp(partialTick, (float) this.prevTurnAnimTicks, (float) this.turnAnimTicks);
        return Mth.clamp(1.0F - interpTicks / (float) TURN_DURATION_TICKS, 0.0F, 1.0F);
    }

    private float evalTurnCurve(float u) {
        if (u < 0.42F) {
            float p = u / 0.42F;
            float eased = 1.0F - (1.0F - p) * (1.0F - p);
            return 0.50F * eased;
        } else if (u < 0.78F) {
            float p = (u - 0.42F) / 0.36F;
            return 0.50F + 0.50F * (p * p);
        } else {
            float p = (u - 0.78F) / 0.22F;
            float bounce = Mth.sin(p * Mth.PI) * (1.0F - p) * 0.032F;
            return 1.0F - bounce;
        }
    }

    /**
     * Evaluates the continuous entity-space turn quaternion across idle drag heave,
     * gravity-assisted 180-degree horizontal rollover, and settled state with zero Euler singularities.
     */
    public Quaternionf getLiveTurnQuaternion(float partialTick) {
        if (this.turnAnimTicks > 0 || this.prevTurnAnimTicks > 0) {
            float u = getTurnNormalizedProgress(partialTick);
            float curve = evalTurnCurve(u);
            float angleRad = Mth.lerp(curve, this.turnStartAngleRad, Mth.PI);
            Quaternionf qStart = CarcassDeathAnimation.buildTurnQuaternion(this.turnStartFlipped, this.turnStartYawDeg);
            return CarcassDeathAnimation.applyHorizontalTurn(qStart, this.turnAxisX, this.turnAxisZ, angleRad);
        }
        Quaternionf qBaseTurn = CarcassDeathAnimation.buildTurnQuaternion(isFlippedOver(), getTurnYawDeg());
        float drag = getClientTurnDragProgress(partialTick);
        if (drag > 0.001F) {
            float smoothDrag = drag * drag * (3.0F - 2.0F * drag);
            return CarcassDeathAnimation.applyHorizontalTurn(
                    qBaseTurn,
                    this.clientTurnDragAxisX,
                    this.clientTurnDragAxisZ,
                    smoothDrag * 42.0F * Mth.DEG_TO_RAD
            );
        }
        return qBaseTurn;
    }

    public float getLiveTurnSinLift(float partialTick) {
        if (this.turnAnimTicks > 0 || this.prevTurnAnimTicks > 0) {
            float u = getTurnNormalizedProgress(partialTick);
            float angleRad = Mth.lerp(evalTurnCurve(u), this.turnStartAngleRad, Mth.PI);
            return Math.abs(Mth.sin(angleRad));
        }
        return 0.0F;
    }

    public boolean isVisuallyFlipped(float partialTick) {
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(getLiveTurnQuaternion(partialTick));
        return up.y() < 0.0F;
    }

    public boolean turnOver(ServerPlayer player) {
        return turnOver(player, 0.0F, 1.0F);
    }

    public boolean turnOver(ServerPlayer player, int turnDir) {
        return turnOver(player, 0.0F, turnDir >= 0 ? 1.0F : -1.0F);
    }

    public boolean turnOver(ServerPlayer player, float axisLocalX, float axisLocalZ) {
        if (this.isRemoved() || !isReadyForButchery() || this.turnAnimTicks > 0) {
            return false;
        }
        float axIn = Float.isFinite(axisLocalX) ? axisLocalX : 0.0F;
        float azIn = Float.isFinite(axisLocalZ) ? axisLocalZ : 1.0F;
        float len = (float) Math.hypot(axIn, azIn);
        float ax = len > 1.0E-4F ? (axIn / len) : 0.0F;
        float az = len > 1.0E-4F ? (azIn / len) : 1.0F;

        boolean oldFlipped = isFlippedOver();
        float oldYaw = getTurnYawDeg();
        Quaternionf qStart = CarcassDeathAnimation.buildTurnQuaternion(oldFlipped, oldYaw);
        Quaternionf qEnd = CarcassDeathAnimation.applyHorizontalTurn(qStart, ax, az, Mth.PI);
        boolean newFlipped = !oldFlipped;
        float newYaw = CarcassDeathAnimation.extractTurnYawDeg(qEnd, newFlipped);

        this.entityData.set(DATA_FLIPPED, newFlipped);
        this.entityData.set(DATA_TURN_YAW_DEG, newYaw);
        this.turnAxisX = ax;
        this.turnAxisZ = az;
        this.turnStartFlipped = oldFlipped;
        this.turnStartYawDeg = oldYaw;
        this.turnStartAngleRad = 0.0F;
        this.turnAnimTicks = TURN_DURATION_TICKS;
        this.prevTurnAnimTicks = TURN_DURATION_TICKS;
        this.spawnedSettled = true;

        float pitchMult = isBabyCarcass() ? 1.38F : 1.0F;
        float volMult = isBabyCarcass() ? 0.75F : 1.0F;
        SoundEvent grabSound = (getSpecies() == CarcassSpecies.COW)
                ? SoundEvents.ARMOR_EQUIP_LEATHER.value()
                : SoundEvents.WOOL_STEP;
        this.level().playSound(null, getX(), getY(), getZ(), grabSound, SoundSource.PLAYERS,
                0.52F * volMult, Mth.clamp((0.92F / getSpecies().massScale) * pitchMult, 0.58F, 1.48F));

        if (player != null) {
            player.swing(InteractionHand.MAIN_HAND, true);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                    player,
                    new TurnCarcassPayload(player.getId(), this.getId(), ax, az, oldFlipped, oldYaw, newFlipped, newYaw)
            );
        }
        return true;
    }

    public float getDragBlend(float partialTick) {
        return Mth.lerp(partialTick, this.prevDragBlend, this.dragBlend);
    }

    public float getNudgeAge(float partialTick) {
        if (this.prevNudgeTicks >= 10 && this.nudgeTicks >= 10) {
            return -1.0F;
        }
        return Mth.lerp(partialTick, (float) this.prevNudgeTicks, (float) this.nudgeTicks);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, POSE_CONTROLLER, 2, state -> {
            if (this.turnAnimTicks > 0) {
                this.spawnedSettled = true;
            }
            if (getDragBlend(1.0F) > 0.05F && isReadyForButchery()) {
                this.spawnedSettled = true;
                return state.setAndContinue(getFallSide() >= 0 ? ANIM_DRAG_L : ANIM_DRAG_R);
            }
            if (this.spawnedSettled || isReadyForButchery()) {
                return state.setAndContinue(getRestAnimation(getRestPoseIndex(), getFallSide() >= 0));
            }
            return state.setAndContinue(getDeathAnimation(getDeathStyle(), getFallSide() >= 0));
        }));

        controllers.add(new AnimationController<>(this, REACTION_CONTROLLER, 2, state -> {
            if (isClientSlicingPressure()) {
                return state.setAndContinue(ANIM_SLICE_PRESSURE);
            }
            if (isClientPrepTugActive()) {
                return state.setAndContinue(ANIM_PLUCK_HOLD);
            }
            return PlayState.STOP;
        })
                .triggerableAnim("sever_recoil", ANIM_SEVER_RECOIL)
                .triggerableAnim("pluck_tug", ANIM_PLUCK_TUG));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpSteps = Math.max(steps, 2);
    }

    public int getDeathTicks() {
        return this.deathTicks;
    }

    public float getDeathAge(float partialTick) {
        int settleTicks = DeathChoreography.byIndex(getDeathStyle()).settleTick;
        if (isSettled() && this.deathTicks >= settleTicks) {
            return (float) settleTicks;
        }
        return Mth.clamp(Mth.lerp(partialTick, (float) this.prevDeathTicks, (float) this.deathTicks), 0.0F, (float) settleTicks);
    }

    public boolean isReadyForButchery() {
        return isSettled() || this.deathTicks >= DeathChoreography.byIndex(getDeathStyle()).settleTick;
    }

    @Override
    public void tick() {
        super.tick();
        CarcassSpecies species = getSpecies();
        DeathChoreography choreo = DeathChoreography.byIndex(getDeathStyle());
        int settleTicks = choreo.settleTick;
        int impactTick = choreo.impactTick;
        int headSlapTick = choreo.headSlapTick;
        float babyPitch = isBabyCarcass() ? 1.38F : 1.0F;
        float babyVol = isBabyCarcass() ? 0.72F : 1.0F;
        this.prevClientTurnDragProgress = this.clientTurnDragProgress;
        this.prevTurnAnimTicks = this.turnAnimTicks;

        if (this.turnAnimTicks > 0) {
            this.turnAnimTicks--;
            if (this.turnAnimTicks == 0) {
                this.turnPredicted = false;
            }
            if (this.turnAnimTicks == 4) {
                if (!this.level().isClientSide) {
                    SoundEvent turnThud = species.tissueType.thudSound;
                    float vol = Mth.clamp(0.30F * species.massScale * babyVol, 0.18F, 0.55F);
                    float pitch = Mth.clamp((0.92F / species.massScale) * babyPitch, 0.58F, 1.48F);
                    this.level().playSound(null, getX(), getY(), getZ(), turnThud, SoundSource.NEUTRAL, vol, pitch);
                } else {
                    BlockPos belowTurn = BlockPos.containing(getX(), getY() - 0.08D, getZ());
                    BlockState belowTurnState = this.level().getBlockState(belowTurn);
                    if (!belowTurnState.isAir()) {
                        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, belowTurnState);
                        double r = 0.22D * species.massScale * getVisualTotalScale();
                        for (int i = 0; i < 4; i++) {
                            double ang = (Math.PI * 2.0D * i) / 4.0D + this.random.nextDouble() * 0.5D;
                            this.level().addParticle(dust,
                                    getX() + Math.cos(ang) * r,
                                    getY() + 0.04D,
                                    getZ() + Math.sin(ang) * r,
                                    Math.cos(ang) * 0.035D, 0.035D, Math.sin(ang) * 0.035D);
                        }
                    }
                }
            }
        }

        this.prevDeathTicks = this.deathTicks;
        if (isSettled() && this.deathTicks < settleTicks + 4) {
            this.deathTicks = settleTicks + 4;
            this.prevDeathTicks = this.deathTicks;
        } else if (this.deathTicks < 64) {
            this.deathTicks++;
        }

        int holderId = getLeashHolderId();
        if (!this.level().isClientSide) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            Vec3 motion = this.getDeltaMovement();
            double vx = motion.x;
            double vy = motion.y;
            double vz = motion.z;

            // Lead rope dragging physics
            if (holderId != -1) {
                Entity holder = this.level().getEntity(holderId);
                if (!(holder instanceof Player p) || !p.isAlive() || p.level() != this.level()
                        || this.distanceToSqr(p) > 110.25D) {
                    detachLead(true);
                } else {
                    double dx = p.getX() - getX();
                    double dz = p.getZ() - getZ();
                    double dist = Math.hypot(dx, dz);
                    if (dist > 1.75D) {
                        double pull = Math.min(0.24D, (dist - 1.75D) * (0.075D / Math.sqrt(species.massScale)));
                        vx += (dx / dist) * pull;
                        vz += (dz / dist) * pull;
                        float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                        this.setYRot(Mth.rotLerp(0.14F, this.getYRot(), targetYaw));
                        if (this.horizontalCollision && this.onGround()) {
                            vy = Math.max(vy, 0.28D);
                        }
                    }
                }
            }

            if (this.isInWater()) {
                double floatTarget = 0.12D + (species.topSurfaceHeight * getVisualTotalScale() * 0.25D);
                double fluidHeight = this.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value());
                if (fluidHeight > floatTarget) {
                    vy += 0.032D / Math.max(0.85D, species.massScale * 0.72D);
                } else {
                    vy += 0.005D;
                }
                vy += Mth.sin((this.tickCount + this.getId()) * 0.16F) * (0.0022D / species.massScale);
                vx *= 0.84D;
                vy = Mth.clamp(vy * 0.80D, -0.15D, 0.11D);
                vz *= 0.84D;
            } else if (!this.isNoGravity()) {
                vy = Math.max(vy - 0.08D, -0.78D);
            }

            this.setDeltaMovement(vx, vy, vz);
            this.move(MoverType.SELF, this.getDeltaMovement());

            Vec3 afterMove = this.getDeltaMovement();
            double drag = this.onGround() ? 0.62D : 0.94D;
            double nx = Math.abs(afterMove.x * drag) < 0.0025D ? 0.0D : afterMove.x * drag;
            double ny = this.onGround() && afterMove.y < 0.0D ? 0.0D : afterMove.y * 0.98D;
            double nz = Math.abs(afterMove.z * drag) < 0.0025D ? 0.0D : afterMove.z * drag;
            this.setDeltaMovement(nx, ny, nz);

            // Prevent carcass-to-carcass interpenetration while respecting fences/walls
            resolveCarcassCollisions();

            // Choreographed scuff cues
            if (choreo.isScuffTick(this.deathTicks) && this.onGround()) {
                BlockPos belowPos = BlockPos.containing(getX(), getY() - 0.08D, getZ());
                BlockState belowState = this.level().getBlockState(belowPos);
                SoundEvent groundStep = !belowState.isAir()
                        ? belowState.getSoundType(this.level(), belowPos, this).getStepSound()
                        : SoundEvents.GRASS_STEP;
                this.level().playSound(null, getX(), getY(), getZ(), groundStep, SoundSource.NEUTRAL,
                        0.30F * babyVol, (0.85F + this.random.nextFloat() * 0.20F) * babyPitch);
                this.level().playSound(null, getX(), getY(), getZ(), species.stepSound, SoundSource.NEUTRAL,
                        0.24F * babyVol, Mth.clamp((1.05F / (float) Math.sqrt(species.massScale) + this.random.nextFloat() * 0.14F) * babyPitch, 0.65F, 1.55F));
                }

                // Heavy body impact thud & soft head-settle thud matched to tissue acoustics
                SoundEvent bodyThud = species.tissueType.thudSound;
                if (!this.impactThudPlayed && this.deathTicks >= impactTick && this.onGround()) {
                    this.impactThudPlayed = true;
                    float vol = Mth.clamp(0.45F * species.massScale * babyVol, 0.24F, 0.92F);
                    float pitch = Mth.clamp((0.86F / species.massScale) * babyPitch, 0.50F, 1.45F);
                    this.level().playSound(null, getX(), getY(), getZ(), bodyThud, SoundSource.NEUTRAL, vol, pitch);
                }
                if (!this.headSlapPlayed && this.deathTicks >= headSlapTick && this.onGround()) {
                    this.headSlapPlayed = true;
                    float vol = Mth.clamp(0.24F * species.massScale * babyVol, 0.14F, 0.48F);
                    float pitch = Mth.clamp((1.04F / species.massScale) * babyPitch, 0.68F, 1.50F);
                    this.level().playSound(null, getX(), getY(), getZ(), bodyThud, SoundSource.NEUTRAL, vol, pitch);
                }

                double horizSpeed = Math.hypot(nx, nz);
                if (holderId != -1 && horizSpeed > 0.04D && this.onGround() && (this.tickCount % 8 == 0)) {
                    BlockPos belowPos = BlockPos.containing(getX(), getY() - 0.05D, getZ());
                    BlockState belowState = this.level().getBlockState(belowPos);
                    if (!belowState.isAir()) {
                        this.level().playSound(null, getX(), getY(), getZ(),
                                belowState.getSoundType(this.level(), belowPos, this).getStepSound(),
                                SoundSource.NEUTRAL, 0.30F, 0.78F / (float) Math.sqrt(species.massScale));
                    }
                }

            if (!isSettled() && this.deathTicks >= settleTicks && this.onGround()) {
                this.entityData.set(DATA_SETTLED, true);
            }
            int bleedTicks = this.entityData.get(DATA_STUMP_BLEED_TICKS);
            if (bleedTicks > 0) {
                bleedTicks--;
                this.entityData.set(DATA_STUMP_BLEED_TICKS, bleedTicks);
                if (bleedTicks == 0) {
                    this.entityData.set(DATA_STUMP_BLEED_PART, -1);
                }
            }
            int activeMask = this.entityData.get(DATA_BLEEDING_STUMPS_MASK);
            if (activeMask != 0) {
                int nextMask = activeMask;
                for (int idx = 0; idx < this.stumpBleedTimers.length; idx++) {
                    if (this.stumpBleedTimers[idx] > 0) {
                        this.stumpBleedTimers[idx]--;
                        if (this.stumpBleedTimers[idx] <= 0) {
                            nextMask &= ~(1 << idx);
                        }
                    } else if ((nextMask & (1 << idx)) != 0) {
                        nextMask &= ~(1 << idx);
                    }
                }
                if (nextMask != activeMask) {
                    this.entityData.set(DATA_BLEEDING_STUMPS_MASK, nextMask);
                }
            }
            if (this.postSeverGushTicks > 0) {
                this.postSeverGushTicks--;
                if ((this.postSeverGushTicks == 8 || this.postSeverGushTicks == 5 || this.postSeverGushTicks == 1)
                        && this.postSeverGushPart >= 0) {
                    PartSpec gushPart = species.getPart(this.postSeverGushPart);
                    if (gushPart != null && species.tissueType.hasBloodPool) {
                        float strength = this.postSeverGushTicks == 8 ? 1.15F
                                : (this.postSeverGushTicks == 5 ? 0.90F : 0.68F);
                        spawnFollowUpArterialGush(serverLevel, gushPart, strength);
                    }
                }
                if (this.postSeverGushTicks <= 0) {
                    this.postSeverGushPart = -1;
                }
            }
        } else {
            if (this.lerpSteps > 0) {
                double lx = this.getX() + (this.lerpX - this.getX()) / (double) this.lerpSteps;
                double ly = this.getY() + (this.lerpY - this.getY()) / (double) this.lerpSteps;
                double lz = this.getZ() + (this.lerpZ - this.getZ()) / (double) this.lerpSteps;
                float lYaw = this.getYRot() + Mth.wrapDegrees(this.lerpYRot - this.getYRot()) / (float) this.lerpSteps;
                this.setYRot(lYaw);
                this.setPos(lx, ly, lz);
                this.lerpSteps--;
            }

            if (holderId != -1 && this.level().getEntity(holderId) instanceof Player p && p.isAlive()) {
                double dx = p.getX() - getX();
                double dz = p.getZ() - getZ();
                double dist = Math.hypot(dx, dz);
                if (dist > 1.75D) {
                    float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    this.setYRot(Mth.rotLerp(0.14F, this.getYRot(), targetYaw));
                }
            }

            this.prevDragBlend = this.dragBlend;
            double dragHorizSpeed = Math.hypot(getX() - this.xo, getZ() - this.zo);
            float targetDrag = (holderId != -1 && dragHorizSpeed > 0.015D && isReadyForButchery()) ? 1.0F : 0.0F;
            this.dragBlend = Mth.lerp(0.22F, this.dragBlend, targetDrag);

            this.prevNudgeTicks = this.nudgeTicks;
            int seq = getNudgeSeq();
            if (seq != this.lastObservedNudgeSeq) {
                this.lastObservedNudgeSeq = seq;
                this.nudgeTicks = 0;
                this.prevNudgeTicks = 0;
            } else if (this.nudgeTicks < 12) {
                this.nudgeTicks++;
            }

            BlockPos belowPos = BlockPos.containing(getX(), getY() - 0.08D, getZ());
            BlockState belowState = this.level().getBlockState(belowPos);

            if (this.deathTicks == 1 && species.tissueType.hasBloodPool) {
                float hx = getHitDirX();
                float hz = getHitDirZ();
                BloodParticleOptions hitDrop = BloodParticleOptions.forTissue(species.tissueType, 0.95F, true);
                BloodParticleOptions hitMist = BloodParticleOptions.mistForTissue(species.tissueType, 0.85F);
                double hitY = getY() + Math.max(0.25D, species.restPivotYPx / 16.0D * getVisualTotalScale());
                for (int i = 0; i < 9; i++) {
                    double spd = 0.08D + this.random.nextDouble() * 0.12D;
                    this.level().addParticle(hitDrop,
                            getX() + (this.random.nextDouble() - 0.5D) * 0.14D,
                            hitY + (this.random.nextDouble() - 0.5D) * 0.12D,
                            getZ() + (this.random.nextDouble() - 0.5D) * 0.14D,
                            hx * spd + (this.random.nextDouble() - 0.5D) * 0.06D,
                            0.04D + this.random.nextDouble() * 0.08D,
                            hz * spd + (this.random.nextDouble() - 0.5D) * 0.06D);
                }
                for (int i = 0; i < 3; i++) {
                    this.level().addParticle(hitMist,
                            getX(), hitY, getZ(),
                            hx * 0.04D + (this.random.nextDouble() - 0.5D) * 0.03D,
                            0.02D + this.random.nextDouble() * 0.03D,
                            hz * 0.04D + (this.random.nextDouble() - 0.5D) * 0.03D);
                }
            }

            // Choreographed scuff particles
            if (choreo.isScuffTick(this.deathTicks) && !belowState.isAir()) {
                BlockParticleOption scuff = new BlockParticleOption(ParticleTypes.BLOCK, belowState);
                double moveVx = getX() - this.xo;
                double moveVz = getZ() - this.zo;
                double footRadius = 0.20D * species.massScale * getVisualTotalScale();
                for (int i = 0; i < 3; i++) {
                    this.level().addParticle(scuff,
                            getX() + (this.random.nextDouble() - 0.5D) * footRadius,
                            getY() + 0.03D,
                            getZ() + (this.random.nextDouble() - 0.5D) * footRadius,
                            -moveVx * 0.35D + (this.random.nextDouble() - 0.5D) * 0.03D,
                            0.045D + this.random.nextDouble() * 0.025D,
                            -moveVz * 0.35D + (this.random.nextDouble() - 0.5D) * 0.03D);
                }
            }

            // Body impact dust ring + secondary bounce ring
            if (((!this.impactThudPlayed && this.deathTicks >= impactTick) || this.deathTicks == choreo.bounceTick)
                    && !belowState.isAir()) {
                boolean isMainImpact = !this.impactThudPlayed && this.deathTicks >= impactTick;
                if (isMainImpact) {
                    this.impactThudPlayed = true;
                }
                BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, belowState);
                int ringCount = isMainImpact ? Mth.clamp(Math.round(7 * species.massScale), 6, 10) : 4;
                double ringR = 0.24D * species.massScale * getVisualTotalScale();
                double speed = isMainImpact ? 0.055D : 0.032D;
                for (int i = 0; i < ringCount; i++) {
                    double ang = (Math.PI * 2.0D * i) / ringCount + this.random.nextDouble() * 0.35D;
                    double rx = Math.cos(ang);
                    double rz = Math.sin(ang);
                    this.level().addParticle(dust,
                            getX() + rx * ringR,
                            getY() + 0.04D,
                            getZ() + rz * ringR,
                            rx * speed, 0.038D, rz * speed);
                }
            }

            double horizSpeed = Math.hypot(getX() - this.xo, getZ() - this.zo);
            if (holderId != -1 && horizSpeed > 0.04D && this.onGround() && (this.tickCount % 3 == 0)) {
                if (!belowState.isAir()) {
                    BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, belowState);
                    this.level().addParticle(dust,
                            getX() + (this.random.nextDouble() - 0.5D) * 0.35D * species.massScale,
                            getY() + 0.04D,
                            getZ() + (this.random.nextDouble() - 0.5D) * 0.35D * species.massScale,
                            -(getX() - this.xo) * 0.25D, 0.03D, -(getZ() - this.zo) * 0.25D);
                }
                if (species.tissueType.hasBloodPool && getBloodLevel() > 0.12F && this.random.nextInt(3) == 0) {
                    BloodParticleOptions droplet = BloodParticleOptions.forTissue(species.tissueType, 0.90F, false);
                    this.level().addParticle(droplet,
                            getX() + (this.random.nextDouble() - 0.5D) * 0.25D,
                            getY() + 0.03D,
                            getZ() + (this.random.nextDouble() - 0.5D) * 0.25D,
                            0.0D, 0.02D, 0.0D);
                }
            }

            // Simultaneous rhythmic post-sever arterial spurting from ALL freshly cut stumps (~5s)
            int bleedingStumpsMask = this.entityData.get(DATA_BLEEDING_STUMPS_MASK);
            if (bleedingStumpsMask == 0) {
                int singleIdx = this.entityData.get(DATA_STUMP_BLEED_PART);
                if (singleIdx >= 0 && singleIdx < 16 && this.entityData.get(DATA_STUMP_BLEED_TICKS) > 0) {
                    bleedingStumpsMask = (1 << singleIdx);
                }
            }
            int globalStumpTicks = this.entityData.get(DATA_STUMP_BLEED_TICKS);
            if (bleedingStumpsMask != 0 && species.tissueType.hasBloodPool && (this.tickCount % 3 == 0)) {
                float fade = globalStumpTicks > 0 ? Mth.clamp(globalStumpTicks / 100.0F, 0.25F, 1.0F) : 0.48F;
                float systolic = (float) Math.pow(Math.max(0.0F, Mth.sin(this.tickCount * 0.52F)), 1.6D);
                float pulse = 0.42F + 0.58F * systolic;
                Vec3 firstAudioStump = null;
                for (int idx = 0; idx < 16; idx++) {
                    if ((bleedingStumpsMask & (1 << idx)) == 0) {
                        continue;
                    }
                    PartSpec stumpPart = species.getPart(idx);
                    if (stumpPart == null) {
                        continue;
                    }
                    Vec3 stumpOrigin = stumpPart.getWorldCenter(this);
                    if (firstAudioStump == null) {
                        firstAudioStump = stumpOrigin;
                    }
                    Vec3 ejectDir = computeOutwardStumpDir(stumpPart);
                    BloodParticleOptions jet = BloodParticleOptions.forTissue(species.tissueType, 0.82F + 0.28F * fade, true);
                    int drops = Math.max(2, Math.round((2 + 3 * pulse) * fade * Mth.clamp(species.massScale, 0.55F, 1.30F)));
                    for (int i = 0; i < drops; i++) {
                        double spd = (0.12D + 0.16D * pulse * fade) * (0.75D + this.random.nextDouble() * 0.50D);
                        this.level().addParticle(jet,
                                stumpOrigin.x + (this.random.nextDouble() - 0.5D) * 0.07D,
                                stumpOrigin.y + 0.06D,
                                stumpOrigin.z + (this.random.nextDouble() - 0.5D) * 0.07D,
                                ejectDir.x * spd + (this.random.nextDouble() - 0.5D) * 0.045D,
                                Math.max(0.14D, ejectDir.y * spd + 0.12D * fade),
                                ejectDir.z * spd + (this.random.nextDouble() - 0.5D) * 0.045D);
                    }
                    if ((this.tickCount % 6 == 0) && fade > 0.28F) {
                        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 0.68F * fade);
                        this.level().addParticle(mist, stumpOrigin.x, stumpOrigin.y + 0.07D, stumpOrigin.z,
                                ejectDir.x * 0.06D, 0.06D, ejectDir.z * 0.06D);
                    }
                }
                if (firstAudioStump != null && this.tickCount % 12 == 0 && fade > 0.32F) {
                    this.level().playLocalSound(
                            firstAudioStump.x, firstAudioStump.y + 0.05D, firstAudioStump.z,
                            SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL,
                            0.22F * fade, 1.46F + this.random.nextFloat() * 0.18F, false);
                    this.level().playLocalSound(
                            firstAudioStump.x, firstAudioStump.y + 0.05D, firstAudioStump.z,
                            SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.NEUTRAL,
                            0.26F * fade, 0.92F + this.random.nextFloat() * 0.18F, false);
                }
            }

            if (isSinged() && this.tickCount < 320 && this.random.nextInt(4) == 0) {
                double spread = 0.28D * species.massScale * getVisualTotalScale();
                double sx = getX() + (this.random.nextDouble() - 0.5D) * spread;
                double sy = getY() + species.topSurfaceHeight * getVisualTotalScale() * 0.55D + this.random.nextDouble() * 0.12D;
                double sz = getZ() + (this.random.nextDouble() - 0.5D) * spread;
                this.level().addParticle(ParticleTypes.SMOKE, sx, sy, sz, 0.0D, 0.025D, 0.0D);
            } else if (!isSinged()
                    && this.tickCount > 28 && this.tickCount < 550
                    && (species.tissueType == TissueType.RED_MEAT || species.tissueType == TissueType.POULTRY)
                    && this.random.nextInt(14) == 0) {
                // Subtle cooling steam wisps on fresh warm-blooded carcasses
                double spread = 0.22D * species.massScale * getVisualTotalScale();
                double sx = getX() + (this.random.nextDouble() - 0.5D) * spread;
                double sy = getY() + species.topSurfaceHeight * getVisualTotalScale() * 0.42D + this.random.nextDouble() * 0.08D;
                double sz = getZ() + (this.random.nextDouble() - 0.5D) * spread;
                this.level().addParticle(ParticleTypes.WHITE_SMOKE, sx, sy, sz, 0.0D, 0.012D, 0.0D);
            }
        }
    }

    /**
     * Smooth 2-circle horizontal capsule separation solver preventing nearby carcasses
     * from clipping into each other, while strictly respecting walls/fences via {@code move()}.
     */
    private void resolveCarcassCollisions() {
        CarcassSpecies selfSpec = getSpecies();
        double selfScale = getVisualTotalScale();
        double selfRad = selfSpec.separationRadius * selfScale;
        double selfHalfLen = selfSpec.capsuleHalfLength * selfScale;
        double searchRadius = Math.max(2.2D, (selfRad + selfHalfLen) * 2.5D + 1.2D);

        var neighbors = this.level().getEntitiesOfClass(
                AbstractCarcassEntity.class,
                this.getBoundingBox().inflate(searchRadius, 0.8D, searchRadius),
                other -> other != this && !other.isRemoved()
        );
        if (neighbors.isEmpty()) {
            return;
        }

        double selfYawRad = Math.toRadians(this.getYRot());
        double selfFwdX = -Math.sin(selfYawRad);
        double selfFwdZ = Math.cos(selfYawRad);
        double ax1 = this.getX() - selfFwdX * selfHalfLen;
        double az1 = this.getZ() - selfFwdZ * selfHalfLen;
        double ax2 = this.getX() + selfFwdX * selfHalfLen;
        double az2 = this.getZ() + selfFwdZ * selfHalfLen;

        double selfMass = Math.max(0.25D, getEffectiveMassScale());
        boolean selfSettled = isSettled();
        double totalPushX = 0.0D;
        double totalPushZ = 0.0D;
        double cornerStackLiftY = 0.0D;

        for (AbstractCarcassEntity other : neighbors) {
            double yOverlapLimit = Math.max(this.getBbHeight(), other.getBbHeight()) * 0.90D + 0.12D;
            if (Math.abs(this.getY() - other.getY()) > yOverlapLimit) {
                continue;
            }

            CarcassSpecies otherSpec = other.getSpecies();
            double otherScale = other.getVisualTotalScale();
            double otherRad = otherSpec.separationRadius * otherScale;
            double otherHalfLen = otherSpec.capsuleHalfLength * otherScale;
            double minSep = selfRad + otherRad;

            double otherYawRad = Math.toRadians(other.getYRot());
            double oFwdX = -Math.sin(otherYawRad);
            double oFwdZ = Math.cos(otherYawRad);
            double bx1 = other.getX() - oFwdX * otherHalfLen;
            double bz1 = other.getZ() - oFwdZ * otherHalfLen;
            double bx2 = other.getX() + oFwdX * otherHalfLen;
            double bz2 = other.getZ() + oFwdZ * otherHalfLen;

            double[] sep = closestSegmentDeltaXZ(ax1, az1, ax2, az2, bx1, bz1, bx2, bz2);
            double dx = sep[0];
            double dz = sep[1];
            double distSq = dx * dx + dz * dz;
            if (distSq >= minSep * minSep) {
                continue;
            }

            double dist = Math.sqrt(distSq);
            double pen = minSep - dist;
            if (selfSettled && other.isSettled() && pen < 0.015D) {
                continue;
            }

            double nx;
            double nz;
            if (dist < 1.0E-4D) {
                int lo = Math.min(this.getId(), other.getId());
                int hi = Math.max(this.getId(), other.getId());
                double ang = ((lo * 73 + hi * 37) & 255) * (Math.PI * 2.0D / 256.0D);
                double sign = (this.getId() < other.getId()) ? -1.0D : 1.0D;
                nx = Math.cos(ang) * sign;
                nz = Math.sin(ang) * sign;
            } else {
                nx = dx / dist;
                nz = dz / dist;
            }

            double otherMass = Math.max(0.25D, other.getEffectiveMassScale());
            double massShare = otherMass / (selfMass + otherMass);
            double stepMag = Math.min(selfSettled ? 0.12D : 0.18D, pen * (selfSettled ? 0.34D : 0.45D) * massShare);
            totalPushX += nx * stepMag;
            totalPushZ += nz * stepMag;

            // Corner fallback: if boxed in by walls and overlap stays large, let the newer/higher ID rest slightly higher
            if (this.horizontalCollision && pen > 0.14D && this.getId() > other.getId()) {
                double targetTop = other.getY() + otherSpec.topSurfaceHeight * otherScale * 0.72D;
                if (this.getY() < targetTop - 0.04D) {
                    cornerStackLiftY = Math.max(cornerStackLiftY, Math.min(0.10D, targetTop - this.getY()));
                }
            }
        }

        double pushLen = Math.hypot(totalPushX, totalPushZ);
        if (pushLen > 1.0E-4D) {
            double maxStep = selfSettled ? 0.14D : 0.20D;
            if (pushLen > maxStep) {
                double s = maxStep / pushLen;
                totalPushX *= s;
                totalPushZ *= s;
            }
            this.move(MoverType.SELF, new Vec3(totalPushX, 0.0D, totalPushZ));
            if (!selfSettled) {
                Vec3 v = this.getDeltaMovement();
                this.setDeltaMovement(v.x + totalPushX * 0.25D, v.y, v.z + totalPushZ * 0.25D);
            }
        }
        if (cornerStackLiftY > 0.005D && this.horizontalCollision) {
            this.move(MoverType.SELF, new Vec3(0.0D, cornerStackLiftY, 0.0D));
        }
    }

    /**
     * Exact closest-point difference vector {@code (pointOnA - pointOnB)} between two 2D XZ segments.
     */
    private static double[] closestSegmentDeltaXZ(
            double ax1, double az1, double ax2, double az2,
            double bx1, double bz1, double bx2, double bz2
    ) {
        double ux = ax2 - ax1;
        double uz = az2 - az1;
        double vx = bx2 - bx1;
        double vz = bz2 - bz1;
        double wx = ax1 - bx1;
        double wz = az1 - bz1;

        double a = ux * ux + uz * uz;
        double b = ux * vx + uz * vz;
        double c = vx * vx + vz * vz;
        double d = ux * wx + uz * wz;
        double e = vx * wx + vz * wz;
        double denom = a * c - b * b;

        double sc;
        double sN;
        double sD = denom;
        double tc;
        double tN;
        double tD = denom;

        if (denom < 1.0E-7D) {
            sN = 0.0D;
            sD = 1.0D;
            tN = e;
            tD = c;
        } else {
            sN = b * e - c * d;
            tN = a * e - b * d;
            if (sN < 0.0D) {
                sN = 0.0D;
                tN = e;
                tD = c;
            } else if (sN > sD) {
                sN = sD;
                tN = e + b;
                tD = c;
            }
        }

        if (tN < 0.0D) {
            tN = 0.0D;
            if (-d < 0.0D) {
                sN = 0.0D;
            } else if (-d > a) {
                sN = sD;
            } else {
                sN = -d;
                sD = a;
            }
        } else if (tN > tD) {
            tN = tD;
            if ((-d + b) < 0.0D) {
                sN = 0.0D;
            } else if ((-d + b) > a) {
                sN = sD;
            } else {
                sN = -d + b;
                sD = a;
            }
        }

        sc = Math.abs(sN) < 1.0E-7D ? 0.0D : (sN / sD);
        tc = Math.abs(tN) < 1.0E-7D ? 0.0D : (tN / tD);
        double dx = wx + sc * ux - tc * vx;
        double dz = wz + sc * uz - tc * vz;
        return new double[]{dx, dz};
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public float getPickRadius() {
        return 0.1F;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRemoved() || !isReadyForButchery()) {
            return false;
        }
        if (!this.level().isClientSide && amount > 0.0F) {
            CarcassSpecies species = getSpecies();
            double pushX = 0.0D;
            double pushZ = 0.0D;
            Entity attacker = source.getEntity();
            if (attacker != null) {
                pushX = this.getX() - attacker.getX();
                pushZ = this.getZ() - attacker.getZ();
            } else {
                double ang = this.random.nextDouble() * Math.PI * 2.0D;
                pushX = Math.cos(ang);
                pushZ = Math.sin(ang);
            }
            double len = Math.hypot(pushX, pushZ);
            if (len < 1.0E-4D) {
                pushX = 1.0D;
                pushZ = 0.0D;
                len = 1.0D;
            }
            double nx = pushX / len;
            double nz = pushZ / len;
            double invMassSqrt = 1.0D / Math.sqrt(getEffectiveMassScale());
            this.setDeltaMovement(this.getDeltaMovement().add(
                    nx * 0.18D * invMassSqrt,
                    0.09D * invMassSqrt,
                    nz * 0.18D * invMassSqrt
            ));

            // Transform push vector into carcass-local (lx, lz) matching PartSpec.localVectorToWorld
            double yawRad = Math.toRadians(this.getYRot());
            double cos = Math.cos(yawRad);
            double sin = Math.sin(yawRad);
            float localX = (float) (-nx * cos - nz * sin);
            float localZ = (float) (nx * sin - nz * cos);
            this.entityData.set(DATA_NUDGE_IMPULSE_X, Mth.clamp(localX, -1.5F, 1.5F));
            this.entityData.set(DATA_NUDGE_IMPULSE_Z, Mth.clamp(localZ, -1.5F, 1.5F));
            this.entityData.set(DATA_NUDGE_SEQ, getNudgeSeq() + 1);
            this.triggerAnim(REACTION_CONTROLLER, "sever_recoil");
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_SAND_FALL, SoundSource.NEUTRAL,
                    0.55F * (isBabyCarcass() ? 0.75F : 1.0F),
                    Mth.clamp((1.0F / species.massScale) * (isBabyCarcass() ? 1.38F : 1.0F), 0.55F, 1.48F));
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isReadyForButchery()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        CarcassSpecies species = getSpecies();

        // Lead rope attachment / detachment
        if (stack.is(Items.LEAD)) {
            if (!this.level().isClientSide) {
                int currentHolder = getLeashHolderId();
                if (currentHolder == -1) {
                    setLeashHolder(player);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.level().playSound(null, getX(), getY(), getZ(),
                            SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 0.75F, 1.0F);
                    player.displayClientMessage(Component.translatable("message.realisticbutchery.lead_attached"), true);
                } else if (currentHolder == player.getId()) {
                    detachLead(false);
                    if (!player.getAbilities().instabuild) {
                        ItemStack lead = new ItemStack(Items.LEAD);
                        if (!player.addItem(lead)) {
                            player.drop(lead, false);
                        }
                    }
                    this.level().playSound(null, getX(), getY(), getZ(),
                            SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 0.75F, 1.0F);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (getLeashHolderId() == player.getId() && (player.isShiftKeyDown() || stack.isEmpty())) {
            if (!this.level().isClientSide) {
                detachLead(false);
                if (!player.getAbilities().instabuild) {
                    ItemStack lead = new ItemStack(Items.LEAD);
                    if (!player.addItem(lead)) {
                        player.drop(lead, false);
                    }
                }
                this.level().playSound(null, getX(), getY(), getZ(),
                        SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 0.75F, 1.0F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (ButcheryWeapons.isSharpWeapon(stack)) {
            return InteractionResult.CONSUME;
        }

        if (stack.getItem() instanceof ShearsItem && !isPrepared()
                && (species.prepType == CarcassSpecies.PrepType.WOOL
                || species.prepType == CarcassSpecies.PrepType.MUSHROOMS
                || species.prepType == CarcassSpecies.PrepType.PUMPKIN)) {
            return InteractionResult.CONSUME;
        }

        // Mouse-drag turning uses client camera-lock on CONSUME
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && (isPrepared() || player.isShiftKeyDown())) {
            return InteractionResult.CONSUME;
        }

        if (stack.isEmpty()) {
            if (!isPrepared()) {
                return InteractionResult.CONSUME;
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return InteractionResult.PASS;
    }

    public boolean removePrepZone(ServerPlayer player, InteractionHand hand, ItemStack stack, PrepZoneSpec zone) {
        return removePrepZone(player, hand, stack, zone, 0.75F);
    }

    public boolean removePrepZone(
            ServerPlayer player,
            InteractionHand hand,
            ItemStack stack,
            PrepZoneSpec zone,
            float precisionScore
    ) {
        if (!(this.level() instanceof ServerLevel serverLevel) || zone == null || !hasPrepZone(zone)) {
            return false;
        }
        long now = serverLevel.getGameTime();
        if (now - this.lastPrepServerTick < 3L) {
            return false;
        }
        this.lastPrepServerTick = now;

        int nextMask = getPrepMask() & ~zone.bit;
        this.entityData.set(DATA_PREP_MASK, nextMask);

        this.entityData.set(DATA_NUDGE_IMPULSE_X, 0.0F);
        this.entityData.set(DATA_NUDGE_IMPULSE_Z, 0.22F);
        this.entityData.set(DATA_NUDGE_SEQ, getNudgeSeq() + 1);
        this.triggerAnim(REACTION_CONTROLLER, "pluck_tug");

        int remainingCount = Integer.bitCount(nextMask & getSpecies().allPrepMask());
        onPrepZoneRemoved(serverLevel, player, hand, stack, zone, remainingCount, Mth.clamp(precisionScore, 0.0F, 1.0F));
        return true;
    }

    protected void onPrepZoneRemoved(
            ServerLevel serverLevel,
            ServerPlayer player,
            InteractionHand hand,
            ItemStack stack,
            PrepZoneSpec zone,
            int remainingCount
    ) {
        onPrepZoneRemoved(serverLevel, player, hand, stack, zone, remainingCount, 0.75F);
    }

    protected void onPrepZoneRemoved(
            ServerLevel serverLevel,
            ServerPlayer player,
            InteractionHand hand,
            ItemStack stack,
            PrepZoneSpec zone,
            int remainingCount,
            float precisionScore
    ) {
        Vec3 zoneCenter = zone.getWorldCenter(this);
        CarcassSpecies species = getSpecies();

        switch (species.prepType) {
            case FEATHERS -> {
                float woolPitch = 1.00F + serverLevel.random.nextFloat() * 0.20F;
                float pickupPitch = 1.30F + serverLevel.random.nextFloat() * 0.20F;
                serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.80F, woolPitch);
                serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.CHICKEN_HURT, SoundSource.PLAYERS, 0.38F, 1.80F);
                serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.35F, pickupPitch);

                int burstCount = 8 + serverLevel.random.nextInt(5);
                for (int i = 0; i < burstCount; i++) {
                    double px = zoneCenter.x + (serverLevel.random.nextDouble() - 0.5D) * 0.18D;
                    double py = zoneCenter.y + 0.04D + serverLevel.random.nextDouble() * 0.10D;
                    double pz = zoneCenter.z + (serverLevel.random.nextDouble() - 0.5D) * 0.18D;
                    double vx = (serverLevel.random.nextDouble() - 0.5D) * 0.11D;
                    double vy = 0.08D + serverLevel.random.nextDouble() * 0.10D;
                    double vz = (serverLevel.random.nextDouble() - 0.5D) * 0.11D;
                    serverLevel.sendParticles(ModParticles.FLOATING_FEATHER.get(), px, py, pz, 0, vx, vy, vz, 1.0D);
                }

                ItemEntity featherDrop = new ItemEntity(serverLevel, zoneCenter.x, zoneCenter.y + 0.08D, zoneCenter.z,
                        new ItemStack(Items.FEATHER));
                featherDrop.setDeltaMovement(
                        (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        0.20D + serverLevel.random.nextDouble() * 0.06D,
                        (serverLevel.random.nextDouble() - 0.5D) * 0.08D
                );
                featherDrop.setDefaultPickUpDelay();
                serverLevel.addFreshEntity(featherDrop);
            }
            case WOOL -> {
                boolean usingShears = stack.getItem() instanceof ShearsItem;
                Block woolBlock = getWoolBlockForColor(getWoolColor());

                if (usingShears) {
                    serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS,
                            0.95F, 0.95F + serverLevel.random.nextFloat() * 0.15F);
                } else {
                    serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS,
                            0.85F, 0.85F + serverLevel.random.nextFloat() * 0.20F);
                }

                BlockParticleOption woolParticles = new BlockParticleOption(ParticleTypes.BLOCK, woolBlock.defaultBlockState());
                for (int i = 0; i < 10; i++) {
                    serverLevel.sendParticles(
                            woolParticles,
                            zoneCenter.x + (serverLevel.random.nextDouble() - 0.5D) * 0.18D,
                            zoneCenter.y + 0.05D,
                            zoneCenter.z + (serverLevel.random.nextDouble() - 0.5D) * 0.18D,
                            0,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.10D,
                            0.08D + serverLevel.random.nextDouble() * 0.06D,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.10D,
                            1.0D
                    );
                }

                boolean dropWool = usingShears
                        ? (remainingCount == 3 || remainingCount == 1 || remainingCount == 0)
                        : (remainingCount == 2 || remainingCount == 0);
                if (dropWool) {
                    ItemEntity woolDrop = new ItemEntity(serverLevel, zoneCenter.x, zoneCenter.y + 0.10D, zoneCenter.z,
                            new ItemStack(woolBlock.asItem()));
                    woolDrop.setDeltaMovement(
                            (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                            0.22D + serverLevel.random.nextDouble() * 0.06D,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.08D
                    );
                    woolDrop.setDefaultPickUpDelay();
                    serverLevel.addFreshEntity(woolDrop);
                }

                if (usingShears && remainingCount == 0) {
                    EquipmentSlot slot = (hand == InteractionHand.MAIN_HAND) ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                    stack.hurtAndBreak(1, player, slot);
                }
            }
            case HIDE -> {
                addBlood(0.06F);
                boolean sharpBlade = ButcheryWeapons.isSharpWeapon(stack);
                if (sharpBlade) {
                    serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                            0.72F, 1.08F + serverLevel.random.nextFloat() * 0.16F);
                }
                serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS,
                        0.85F, 0.82F + serverLevel.random.nextFloat() * 0.18F);
                serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_STEP, SoundSource.PLAYERS,
                        0.55F, 0.72F + serverLevel.random.nextFloat() * 0.16F);

                for (int i = 0; i < 10; i++) {
                    serverLevel.sendParticles(
                            LEATHER_DUST,
                            zoneCenter.x + (serverLevel.random.nextDouble() - 0.5D) * 0.22D,
                            zoneCenter.y + 0.05D,
                            zoneCenter.z + (serverLevel.random.nextDouble() - 0.5D) * 0.22D,
                            0,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                            0.06D + serverLevel.random.nextDouble() * 0.06D,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                            1.0D
                    );
                }

                if (remainingCount == 2 || remainingCount == 0) {
                    int dropCount = (remainingCount == 0 && precisionScore >= 0.78F) ? 2 : 1;
                    ItemEntity leatherDrop = new ItemEntity(serverLevel, zoneCenter.x, zoneCenter.y + 0.10D, zoneCenter.z,
                            new ItemStack(Items.LEATHER, dropCount));
                    leatherDrop.setDeltaMovement(
                            (serverLevel.random.nextDouble() - 0.5D) * 0.09D,
                            0.24D + serverLevel.random.nextDouble() * 0.06D,
                            (serverLevel.random.nextDouble() - 0.5D) * 0.09D
                    );
                    leatherDrop.setDefaultPickUpDelay();
                    serverLevel.addFreshEntity(leatherDrop);
                }

                if (sharpBlade && remainingCount == 0 && precisionScore >= 0.78F) {
                    serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                            0.18F, 1.55F);
                }

                if (sharpBlade && remainingCount == 0) {
                    EquipmentSlot slot = (hand == InteractionHand.MAIN_HAND) ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                    stack.hurtAndBreak(1, player, slot);
                }
            }
            case NONE -> {
            }
        }
    }

    public boolean isPartUnlocked(PartSpec part) {
        if (part == null || !isPrepared() || !hasPart(part)) {
            return false;
        }
        if (part.isBody) {
            return (getPartsMask() & getSpecies().outerPartsMask()) == 0;
        }
        return true;
    }

    public boolean severPart(
            ServerPlayer player,
            InteractionHand hand,
            ItemStack knifeStack,
            PartSpec part,
            float swipeAngleRad,
            boolean isGestureSwipe
    ) {
        if (!(this.level() instanceof ServerLevel serverLevel) || part == null || !hasPart(part)) {
            return false;
        }
        CarcassSpecies species = getSpecies();
        if (!isPrepared()) {
            player.displayClientMessage(Component.translatable(species.getPrepRequiredLangKey()), true);
            return false;
        }
        if (!isPartUnlocked(part)) {
            return false;
        }

        int updatedMask = getPartsMask() & ~part.bit;
        this.entityData.set(DATA_PARTS_MASK, updatedMask);
        addBlood(0.45F);
        if (species.tissueType.hasBloodPool && !part.isBody) {
            this.entityData.set(DATA_STUMP_BLEED_PART, part.index);
            this.entityData.set(DATA_STUMP_BLEED_TICKS, 100);
            if (part.index >= 0 && part.index < this.stumpBleedTimers.length) {
                this.stumpBleedTimers[part.index] = 100;
                this.entityData.set(DATA_BLEEDING_STUMPS_MASK, this.entityData.get(DATA_BLEEDING_STUMPS_MASK) | (1 << part.index));
            }
            this.postSeverGushTicks = 10;
            this.postSeverGushPart = part.index;
        }

        // Directional physical knockback inversely scaled by carcass mass
        double recoilFactor = 0.055D / species.massScale;
        Vec3 recoil = PartSpec.localVectorToWorld(
                getYRot(),
                -part.ejectLocalX * recoilFactor,
                0.035D / species.massScale,
                -part.ejectLocalZ * recoilFactor
        );
        this.setDeltaMovement(this.getDeltaMovement().add(recoil));
        this.entityData.set(DATA_NUDGE_IMPULSE_X, Mth.clamp(-part.ejectLocalX * 0.75F, -1.2F, 1.2F));
        this.entityData.set(DATA_NUDGE_IMPULSE_Z, Mth.clamp(-part.ejectLocalZ * 0.75F, -1.2F, 1.2F));
        this.entityData.set(DATA_NUDGE_SEQ, getNudgeSeq() + 1);
        this.triggerAnim(REACTION_CONTROLLER, "sever_recoil");

        if (knifeStack.getItem() instanceof ButcherKnifeItem knife) {
            knife.triggerChopAnimation(serverLevel, player, knifeStack);
            ButcherKnifeItem.addBloodiness(knifeStack, 0.35F * Math.min(1.45F, species.massScale));
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player,
                new KnifeChopPayload(
                        player.getId(),
                        this.getId(),
                        hand == InteractionHand.MAIN_HAND,
                        part.index,
                        swipeAngleRad,
                        isGestureSwipe
                )
        );

        spawnCrimsonSpray(serverLevel, player, part, swipeAngleRad);

        float weightPitch = 1.0F / (float) Math.pow(species.massScale, 0.45D);
        float sweepPitch = (1.15F + serverLevel.random.nextFloat() * 0.20F) * weightPitch;
        float slimePitch = (0.75F + serverLevel.random.nextFloat() * 0.20F) * weightPitch;
        float stripPitch = (1.05F + serverLevel.random.nextFloat() * 0.20F) * weightPitch;
        serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.48F, sweepPitch);
        serverLevel.playSound(null, getX(), getY(), getZ(), species.tissueType.cutFleshSound, SoundSource.PLAYERS, 0.58F, slimePitch);
        serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.46F, stripPitch);
        if (ButcheryWeapons.classify(knifeStack) == ButcheryWeapons.WeaponKind.AXE) {
            serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS,
                    0.36F, 0.78F * weightPitch);
        }
        if (species.tissueType.hasBloodPool) {
            Vec3 cutPos = part.getWorldCenter(this);
            serverLevel.playSound(null, cutPos.x, cutPos.y, cutPos.z, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS,
                    0.42F, Mth.clamp((1.28F + serverLevel.random.nextFloat() * 0.18F) * weightPitch, 0.95F, 1.75F));
            serverLevel.playSound(null, cutPos.x, cutPos.y, cutPos.z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS,
                    0.36F, Mth.clamp((1.12F + serverLevel.random.nextFloat() * 0.18F) * weightPitch, 0.85F, 1.60F));
        }

        if (isSinged()) {
            serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.35F);
        }

        ejectSeveredItems(serverLevel, part);

        EquipmentSlot slot = (hand == InteractionHand.MAIN_HAND) ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        knifeStack.hurtAndBreak(1, player, slot);

        if (part.isBody) {
            detachLead(true);
            this.discard();
        }
        return true;
    }

    public Vec3 computeOutwardStumpDir(PartSpec part) {
        Vector3f localOut = new Vector3f(
                part.ejectLocalX,
                Math.max(0.28F, part.ejectLocalY + 0.35F),
                part.ejectLocalZ
        );
        if (localOut.lengthSquared() < 1.0E-5F) {
            localOut.set(0.0F, 1.0F, 0.0F);
        } else {
            localOut.normalize();
        }
        Matrix4f m = CarcassDeathAnimation.buildCarcassToEntityMatrix(this, 1.0F);
        m.transformDirection(localOut);
        if (localOut.lengthSquared() < 1.0E-5F) {
            return new Vec3(0.0D, 1.0D, 0.0D);
        }
        localOut.normalize();
        return new Vec3(localOut.x, localOut.y, localOut.z);
    }

    public void onActiveCuttingTick(ServerPlayer cutter, PartSpec part, float cutProgress) {
        if (!(this.level() instanceof ServerLevel serverLevel) || part == null || !hasPart(part)) {
            return;
        }
        CarcassSpecies species = getSpecies();
        if (!species.tissueType.hasBloodPool) {
            return;
        }
        addBlood(0.035F);

        Vec3 origin = part.getWorldCenter(this).add(0.0D, 0.075D, 0.0D);
        Vec3 outDir = computeOutwardStumpDir(part);
        float p = Mth.clamp(cutProgress, 0.0F, 1.0F);
        BloodParticleOptions droplet = BloodParticleOptions.forTissue(species.tissueType, 0.82F + 0.35F * p, p >= 0.35F);
        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 0.72F + 0.30F * p);

        int droplets = 3 + Math.round(4 * p);
        for (ServerPlayer viewer : serverLevel.players()) {
            if (viewer == cutter || viewer.distanceToSqr(origin) > 1024.0D) {
                continue;
            }
            for (int i = 0; i < droplets; i++) {
                double speed = 0.11D + serverLevel.random.nextDouble() * (0.10D + 0.10D * p);
                double vx = outDir.x * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.09D;
                double vy = Math.max(0.14D, outDir.y * speed + 0.12D + serverLevel.random.nextDouble() * 0.14D);
                double vz = outDir.z * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.09D;
                serverLevel.sendParticles(viewer, droplet, false,
                        origin.x + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                        origin.y,
                        origin.z + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                        0, vx, vy, vz, 1.0D);
            }
            int mistCount = 1;
            for (int i = 0; i < mistCount; i++) {
                serverLevel.sendParticles(viewer, mist, false,
                        origin.x + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        origin.y + 0.02D,
                        origin.z + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        0, outDir.x * 0.05D, 0.05D + serverLevel.random.nextDouble() * 0.04D, outDir.z * 0.05D, 1.0D);
            }
        }
        if ((this.tickCount & 7) == 0) {
            serverLevel.playSound(cutter, origin.x, origin.y, origin.z,
                    SoundEvents.MUD_STEP, SoundSource.PLAYERS, 0.26F, 1.05F + 0.20F * p);
            if (p >= 0.30F) {
                serverLevel.playSound(cutter, origin.x, origin.y, origin.z,
                        SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.24F, 1.45F + 0.20F * p);
            }
        }
    }

    private void spawnFollowUpArterialGush(ServerLevel serverLevel, PartSpec part, float strength) {
        CarcassSpecies species = getSpecies();
        Vec3 worldAnchor = part.getWorldCenter(this).add(0.0D, 0.065D, 0.0D);
        Vec3 stumpDir = computeOutwardStumpDir(part);
        BloodParticleOptions jet = BloodParticleOptions.forTissue(species.tissueType, 0.90F * strength + 0.18F, true);
        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 0.80F * strength);
        int droplets = Math.max(5, Math.round((8 + 6 * strength) * Mth.clamp(species.massScale, 0.50F, 1.35F)));
        for (int i = 0; i < droplets; i++) {
            double speed = (0.16D + serverLevel.random.nextDouble() * 0.14D) * strength;
            serverLevel.sendParticles(
                    jet,
                    worldAnchor.x + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    worldAnchor.y,
                    worldAnchor.z + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    0,
                    stumpDir.x * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    Math.max(0.18D, stumpDir.y * speed + 0.14D),
                    stumpDir.z * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    1.0D
            );
        }
        for (int i = 0; i < 2; i++) {
            serverLevel.sendParticles(
                    mist,
                    worldAnchor.x + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                    worldAnchor.y + 0.02D,
                    worldAnchor.z + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                    0,
                    stumpDir.x * 0.06D, Math.max(0.06D, stumpDir.y * 0.06D), stumpDir.z * 0.06D,
                    1.0D
            );
        }
        serverLevel.playSound(null, worldAnchor.x, worldAnchor.y, worldAnchor.z,
                SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS,
                0.28F * strength, 1.38F + 0.16F * strength);
        serverLevel.playSound(null, worldAnchor.x, worldAnchor.y, worldAnchor.z,
                SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS,
                0.24F * strength, 1.18F + 0.14F * strength);
    }

    private void spawnCrimsonSpray(ServerLevel serverLevel, ServerPlayer player, PartSpec part, float swipeAngleRad) {
        Vec3 worldAnchor = part.getWorldCenter(this).add(0.0D, 0.07D, 0.0D);
        CarcassSpecies species = getSpecies();
        Vec3 stumpDir = computeOutwardStumpDir(part);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-4D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(look).normalize();
        Vec3 swipeDir = right.scale(Math.cos(swipeAngleRad)).add(up.scale(-Math.sin(swipeAngleRad))).normalize();

        float sizeFactor = Mth.clamp(species.massScale * getVisualTotalScale(), 0.48F, 1.45F);
        BloodParticleOptions arterialJet = BloodParticleOptions.forTissue(species.tissueType, 1.20F, true);
        BloodParticleOptions jet = BloodParticleOptions.forTissue(species.tissueType, 1.02F, true);
        BloodParticleOptions mist = BloodParticleOptions.mistForTissue(species.tissueType, 1.00F);

        // Layer 1: High-arcing pressurized arterial fountain along the rotated stump normal
        int arterialCount = Math.max(8, Math.round(18 * sizeFactor));
        for (int i = 0; i < arterialCount; i++) {
            double speed = 0.16D + serverLevel.random.nextDouble() * 0.18D;
            double cone = 0.075D;
            serverLevel.sendParticles(
                    arterialJet,
                    worldAnchor.x + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    worldAnchor.y,
                    worldAnchor.z + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                    0,
                    stumpDir.x * speed + (serverLevel.random.nextDouble() - 0.5D) * cone,
                    Math.max(0.20D, stumpDir.y * speed + 0.18D + serverLevel.random.nextDouble() * 0.14D),
                    stumpDir.z * speed + (serverLevel.random.nextDouble() - 0.5D) * cone,
                    1.0D
            );
        }

        // Layer 2: Wide high-arc blade-swipe splurge fan
        int droplets = Math.max(12, Math.round(28 * sizeFactor));
        for (int i = 0; i < droplets; i++) {
            double t = ((double) i / Math.max(1, droplets - 1)) - 0.35D;
            double spread = 0.10D * species.massScale;
            double px = worldAnchor.x + swipeDir.x * t * 0.34D + (serverLevel.random.nextDouble() - 0.5D) * spread;
            double py = worldAnchor.y + swipeDir.y * t * 0.22D + serverLevel.random.nextDouble() * 0.06D;
            double pz = worldAnchor.z + swipeDir.z * t * 0.34D + (serverLevel.random.nextDouble() - 0.5D) * spread;
            double speed = 0.13D + serverLevel.random.nextDouble() * 0.17D;
            double fanX = (serverLevel.random.nextDouble() - 0.5D) * 0.13D;
            double fanZ = (serverLevel.random.nextDouble() - 0.5D) * 0.13D;
            serverLevel.sendParticles(
                    jet,
                    px, py, pz,
                    0,
                    swipeDir.x * speed + fanX,
                    0.16D + serverLevel.random.nextDouble() * 0.18D,
                    swipeDir.z * speed + fanZ,
                    1.0D
            );
        }

        // Layer 3: Expanding crimson aerosol mist cloud around the stump
        if (species.tissueType.hasBloodPool) {
            int mistBursts = Math.max(4, Math.round(8 * sizeFactor));
            for (int i = 0; i < mistBursts; i++) {
                double speed = 0.07D + serverLevel.random.nextDouble() * 0.10D;
                Vec3 dir = (i & 1) == 0 ? stumpDir : swipeDir;
                serverLevel.sendParticles(
                        mist,
                        worldAnchor.x + (serverLevel.random.nextDouble() - 0.5D) * 0.12D,
                        worldAnchor.y + serverLevel.random.nextDouble() * 0.06D,
                        worldAnchor.z + (serverLevel.random.nextDouble() - 0.5D) * 0.12D,
                        0,
                        dir.x * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                        0.06D + serverLevel.random.nextDouble() * 0.09D,
                        dir.z * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                        1.0D
                );
            }
        }

        // Layer 4: Flesh chunks + bone splinters
        if (species.tissueType != TissueType.SKELETAL_BONE
                && species.tissueType != TissueType.IRON_CONSTRUCT
                && species.tissueType != TissueType.SNOW_CONSTRUCT) {
            Block primaryChunkBlock = switch (species.tissueType) {
                case CREEPER_GUNPOWDER -> Blocks.GRAVEL;
                case SLIME_GEL -> Blocks.SLIME_BLOCK;
                case SCULK_SOUL -> Blocks.SCULK;
                case ENDER_VOID -> Blocks.PURPUR_BLOCK;
                default -> Blocks.REDSTONE_BLOCK;
            };
            Block secondaryChunkBlock = (primaryChunkBlock == Blocks.REDSTONE_BLOCK)
                    ? Blocks.NETHER_WART_BLOCK
                    : primaryChunkBlock;
            BlockParticleOption primaryChunks = new BlockParticleOption(ParticleTypes.BLOCK, primaryChunkBlock.defaultBlockState());
            BlockParticleOption secondaryChunks = new BlockParticleOption(ParticleTypes.BLOCK, secondaryChunkBlock.defaultBlockState());
            int chunks = Math.max(4, Math.round(10 * sizeFactor));
            for (int i = 0; i < chunks; i++) {
                double speed = 0.12D + serverLevel.random.nextDouble() * 0.15D;
                Vec3 dir = (i % 3 == 0) ? stumpDir : swipeDir;
                serverLevel.sendParticles(
                        (i & 1) == 0 ? primaryChunks : secondaryChunks,
                        worldAnchor.x, worldAnchor.y, worldAnchor.z,
                        0,
                        dir.x * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        0.15D + serverLevel.random.nextDouble() * 0.12D,
                        dir.z * speed + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        1.0D
                );
            }
        }

        BlockParticleOption boneChips = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
        int boneChipCount = Math.max(3, Math.round(5 * sizeFactor));
        for (int i = 0; i < boneChipCount; i++) {
            double speed = 0.12D + serverLevel.random.nextDouble() * 0.10D;
            Vec3 dir = (i & 1) == 0 ? stumpDir : swipeDir;
            serverLevel.sendParticles(
                    boneChips,
                    worldAnchor.x, worldAnchor.y + 0.02D, worldAnchor.z,
                    0,
                    (serverLevel.random.nextDouble() - 0.5D) * 0.11D + dir.x * speed * 0.65D,
                    0.15D + serverLevel.random.nextDouble() * 0.10D,
                    (serverLevel.random.nextDouble() - 0.5D) * 0.11D + dir.z * speed * 0.65D,
                    1.0D
            );
        }

        if (isSinged()) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, worldAnchor.x, worldAnchor.y + 0.08D, worldAnchor.z,
                    6, 0.10D, 0.08D, 0.10D, 0.02D);
        }
    }

    protected void launchPiece(ServerLevel serverLevel, Vec3 origin, ItemStack stack, float localVx, float localVy, float localVz) {
        Vec3 worldVel = PartSpec.localVectorToWorld(getYRot(), localVx * 0.14D, localVy, localVz * 0.14D);
        ItemEntity itemEntity = new ItemEntity(serverLevel, origin.x, origin.y + 0.05D, origin.z, stack);
        double vx = worldVel.x + (serverLevel.random.nextDouble() - 0.5D) * 0.03D;
        double vy = worldVel.y;
        double vz = worldVel.z + (serverLevel.random.nextDouble() - 0.5D) * 0.03D;
        itemEntity.setDeltaMovement(vx, vy, vz);
        itemEntity.setDefaultPickUpDelay();
        serverLevel.addFreshEntity(itemEntity);

        CarcassSpecies species = getSpecies();
        if (species.tissueType.hasBloodPool) {
            BloodParticleOptions trail = BloodParticleOptions.forTissue(species.tissueType, 1.00F, true);
            for (int i = 0; i < 5; i++) {
                double frac = 0.55D + serverLevel.random.nextDouble() * 0.65D;
                serverLevel.sendParticles(
                        trail,
                        origin.x + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                        origin.y + 0.07D,
                        origin.z + (serverLevel.random.nextDouble() - 0.5D) * 0.06D,
                        0,
                        vx * frac + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                        vy * frac + 0.08D + serverLevel.random.nextDouble() * 0.08D,
                        vz * frac + (serverLevel.random.nextDouble() - 0.5D) * 0.05D,
                        1.0D
                );
            }
        }
    }

    public void initProceduralDeath(int seed, int fallSide, float impactSpeed, int style, float initialBlood) {
        initProceduralDeath(seed, fallSide, impactSpeed, style, initialBlood, fallSide >= 0 ? 1.0F : -1.0F, 0.0F);
    }

    public void initProceduralDeath(
            int seed,
            int fallSide,
            float impactSpeed,
            int style,
            float initialBlood,
            float hitDirLocalX,
            float hitDirLocalZ
    ) {
        initProceduralDeath(seed, fallSide, impactSpeed, style, initialBlood, hitDirLocalX, hitDirLocalZ, HIT_ZONE_FLANK);
    }

    public void initProceduralDeath(
            int seed,
            int fallSide,
            float impactSpeed,
            int style,
            float initialBlood,
            float hitDirLocalX,
            float hitDirLocalZ,
            int hitZone
    ) {
        int nonZeroSeed = (seed == 0) ? 1 : seed;
        this.entityData.set(DATA_DEATH_SEED, nonZeroSeed);
        this.entityData.set(DATA_FALL_SIDE, fallSide >= 0 ? 1 : -1);
        this.entityData.set(DATA_IMPACT_SPEED, Mth.clamp(impactSpeed, 0.0F, 1.5F));
        int clampedStyle = Mth.clamp(style, 0, DeathChoreography.COUNT - 1);
        this.entityData.set(DATA_DEATH_STYLE, clampedStyle);
        this.entityData.set(DATA_REST_POSE, DeathChoreography.byIndex(clampedStyle).restPoseIndex);
        this.entityData.set(DATA_BLOOD_LEVEL, Mth.clamp(initialBlood, 0.0F, 1.0F));
        this.entityData.set(DATA_HIT_DIR_X, Mth.clamp(hitDirLocalX, -1.0F, 1.0F));
        this.entityData.set(DATA_HIT_DIR_Z, Mth.clamp(hitDirLocalZ, -1.0F, 1.0F));
        this.entityData.set(DATA_HIT_ZONE, Mth.clamp(hitZone, HIT_ZONE_FLANK, HIT_ZONE_REAR));
    }

    /**
     * Initializes this carcass directly into a settled resting pose (used when handing off
     * from a settled Sable physics ragdoll so there is no duplicate falling bounce).
     */
    public void initSettledFromRagdoll(int seed, int fallSide, int restPoseIndex, float initialBlood) {
        int nonZeroSeed = (seed == 0) ? 1 : seed;
        int clampedPose = Mth.clamp(restPoseIndex, 0, DeathRestPose.COUNT - 1);
        int matchedStyle = 0;
        for (DeathChoreography choreo : DeathChoreography.values()) {
            if (choreo.restPoseIndex == clampedPose) {
                matchedStyle = choreo.index;
                break;
            }
        }
        int sTicks = DeathChoreography.byIndex(matchedStyle).settleTick;
        this.entityData.set(DATA_DEATH_SEED, nonZeroSeed);
        this.entityData.set(DATA_FALL_SIDE, fallSide >= 0 ? 1 : -1);
        this.entityData.set(DATA_IMPACT_SPEED, 0.25F);
        this.entityData.set(DATA_DEATH_STYLE, matchedStyle);
        this.entityData.set(DATA_REST_POSE, clampedPose);
        this.entityData.set(DATA_BLOOD_LEVEL, Mth.clamp(initialBlood, 0.0F, 1.0F));
        this.entityData.set(DATA_SETTLED, true);
        this.spawnedSettled = true;
        this.deathTicks = sTicks + 4;
        this.prevDeathTicks = this.deathTicks;
        this.impactThudPlayed = true;
        this.headSlapPlayed = true;
        this.setDeltaMovement(Vec3.ZERO);
    }

    public int getHitZone() {
        return this.entityData.get(DATA_HIT_ZONE);
    }

    public float getHitDirX() {
        return this.entityData.get(DATA_HIT_DIR_X);
    }

    public float getHitDirZ() {
        return this.entityData.get(DATA_HIT_DIR_Z);
    }

    public int getNudgeSeq() {
        return this.entityData.get(DATA_NUDGE_SEQ);
    }

    public float getNudgeImpulseX() {
        return this.entityData.get(DATA_NUDGE_IMPULSE_X);
    }

    public float getNudgeImpulseZ() {
        return this.entityData.get(DATA_NUDGE_IMPULSE_Z);
    }

    public int getDeathSeed() {
        return this.entityData.get(DATA_DEATH_SEED);
    }

    public int getFallSide() {
        int s = this.entityData.get(DATA_FALL_SIDE);
        return s >= 0 ? 1 : -1;
    }

    public float getImpactSpeed() {
        return this.entityData.get(DATA_IMPACT_SPEED);
    }

    public int getDeathStyle() {
        return this.entityData.get(DATA_DEATH_STYLE);
    }

    public int getRestPoseIndex() {
        return Mth.clamp(this.entityData.get(DATA_REST_POSE), 0, DeathRestPose.COUNT - 1);
    }

    public void setRestPoseIndex(int idx) {
        this.entityData.set(DATA_REST_POSE, Mth.clamp(idx, 0, DeathRestPose.COUNT - 1));
    }

    public float getBloodLevel() {
        return this.entityData.get(DATA_BLOOD_LEVEL);
    }

    public void addBlood(float amount) {
        this.entityData.set(DATA_BLOOD_LEVEL, Mth.clamp(getBloodLevel() + amount, 0.0F, 1.45F));
    }

    public int getLeashHolderId() {
        return this.entityData.get(DATA_LEASH_HOLDER_ID);
    }

    public void setLeashHolder(Player player) {
        this.entityData.set(DATA_LEASH_HOLDER_ID, player != null ? player.getId() : -1);
    }

    public void detachLead(boolean dropLead) {
        if (getLeashHolderId() == -1) {
            return;
        }
        this.entityData.set(DATA_LEASH_HOLDER_ID, -1);
        if (dropLead && !this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            ItemEntity leadDrop = new ItemEntity(serverLevel, getX(), getY() + 0.15D, getZ(), new ItemStack(Items.LEAD));
            leadDrop.setDefaultPickUpDelay();
            serverLevel.addFreshEntity(leadDrop);
            serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 0.7F, 1.0F);
        }
    }

    public int getPartsMask() {
        return this.entityData.get(DATA_PARTS_MASK);
    }

    public boolean hasPart(PartSpec part) {
        return (getPartsMask() & part.bit) != 0;
    }

    public int getPrepMask() {
        return this.entityData.get(DATA_PREP_MASK);
    }

    public boolean hasPrepZone(PrepZoneSpec zone) {
        return (getPrepMask() & zone.bit) != 0;
    }

    public boolean isPrepared() {
        CarcassSpecies species = getSpecies();
        if (!species.hasPrepStage()) {
            return true;
        }
        return (getPrepMask() & species.allPrepMask()) == 0;
    }

    public int getPrepStage() {
        CarcassSpecies species = getSpecies();
        if (!species.hasPrepStage()) {
            return 0;
        }
        int total = species.prepZones().size();
        int remaining = Integer.bitCount(getPrepMask() & species.allPrepMask());
        return Mth.clamp(total - remaining, 0, total);
    }

    public void setPreparedState(boolean prepared) {
        this.entityData.set(DATA_PREP_MASK, prepared ? 0 : getSpecies().allPrepMask());
    }

    public boolean isSettled() {
        return this.entityData.get(DATA_SETTLED);
    }

    public boolean isSinged() {
        return this.entityData.get(DATA_SINGED);
    }

    public void setSinged(boolean singed) {
        this.entityData.set(DATA_SINGED, singed);
    }

    public DyeColor getWoolColor() {
        return DyeColor.byId(this.entityData.get(DATA_WOOL_COLOR));
    }

    public void setWoolColor(DyeColor color) {
        this.entityData.set(DATA_WOOL_COLOR, (color != null ? color : DyeColor.WHITE).getId());
    }

    public static Block getWoolBlockForColor(DyeColor color) {
        if (color == null) {
            return Blocks.WHITE_WOOL;
        }
        return switch (color) {
            case WHITE -> Blocks.WHITE_WOOL;
            case ORANGE -> Blocks.ORANGE_WOOL;
            case MAGENTA -> Blocks.MAGENTA_WOOL;
            case LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL;
            case YELLOW -> Blocks.YELLOW_WOOL;
            case LIME -> Blocks.LIME_WOOL;
            case PINK -> Blocks.PINK_WOOL;
            case GRAY -> Blocks.GRAY_WOOL;
            case LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL;
            case CYAN -> Blocks.CYAN_WOOL;
            case PURPLE -> Blocks.PURPLE_WOOL;
            case BLUE -> Blocks.BLUE_WOOL;
            case BROWN -> Blocks.BROWN_WOOL;
            case GREEN -> Blocks.GREEN_WOOL;
            case RED -> Blocks.RED_WOOL;
            case BLACK -> Blocks.BLACK_WOOL;
        };
    }

    public boolean isClientSlicingPressure() {
        return this.clientSlicingPressure;
    }

    public void setClientSlicingPressure(boolean clientSlicingPressure) {
        this.clientSlicingPressure = clientSlicingPressure;
    }

    public boolean isClientPrepTugActive() {
        return this.clientPrepTugActive;
    }

    public void setClientPrepTugActive(boolean clientPrepTugActive) {
        this.clientPrepTugActive = clientPrepTugActive;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("PartsMask")) {
            this.entityData.set(DATA_PARTS_MASK, compound.getInt("PartsMask") & getSpecies().allPartsMask());
        }
        int allPrep = getSpecies().allPrepMask();
        if (compound.contains("PrepMask")) {
            this.entityData.set(DATA_PREP_MASK, compound.getInt("PrepMask") & allPrep);
        } else if (compound.contains("FeatherMask")) {
            this.entityData.set(DATA_PREP_MASK, compound.getInt("FeatherMask") & allPrep);
        } else {
            this.entityData.set(DATA_PREP_MASK, allPrep);
        }
        if (compound.contains("Settled")) {
            boolean settled = compound.getBoolean("Settled");
            this.entityData.set(DATA_SETTLED, settled);
            this.spawnedSettled = settled;
            if (settled) {
                int sTicks = DeathChoreography.byIndex(getDeathStyle()).settleTick;
                this.deathTicks = sTicks + 4;
                this.prevDeathTicks = this.deathTicks;
                this.impactThudPlayed = true;
                this.headSlapPlayed = true;
            }
        }
        if (compound.contains("IsBaby")) {
            this.entityData.set(DATA_BABY, compound.getBoolean("IsBaby"));
            this.refreshDimensions();
        }
        if (compound.contains("Singed")) {
            this.entityData.set(DATA_SINGED, compound.getBoolean("Singed"));
        }
        if (compound.contains("WoolColor")) {
            this.entityData.set(DATA_WOOL_COLOR, DyeColor.byId(compound.getInt("WoolColor")).getId());
        }
        if (compound.contains("DeathSeed")) {
            this.entityData.set(DATA_DEATH_SEED, compound.getInt("DeathSeed"));
        }
        if (compound.contains("FallSide")) {
            this.entityData.set(DATA_FALL_SIDE, compound.getInt("FallSide") >= 0 ? 1 : -1);
        }
        if (compound.contains("ImpactSpeed")) {
            this.entityData.set(DATA_IMPACT_SPEED, Mth.clamp(compound.getFloat("ImpactSpeed"), 0.0F, 1.5F));
        }
        if (compound.contains("DeathStyle")) {
            this.entityData.set(DATA_DEATH_STYLE, Mth.clamp(compound.getInt("DeathStyle"), 0, DeathChoreography.COUNT - 1));
        }
        if (compound.contains("RestPose")) {
            this.entityData.set(DATA_REST_POSE, Mth.clamp(compound.getInt("RestPose"), 0, DeathRestPose.COUNT - 1));
        } else {
            this.entityData.set(DATA_REST_POSE, DeathChoreography.byIndex(getDeathStyle()).restPoseIndex);
        }
        if (compound.contains("BloodLevel")) {
            this.entityData.set(DATA_BLOOD_LEVEL, Mth.clamp(compound.getFloat("BloodLevel"), 0.0F, 1.45F));
        }
        if (compound.contains("HitDirX")) {
            this.entityData.set(DATA_HIT_DIR_X, Mth.clamp(compound.getFloat("HitDirX"), -1.0F, 1.0F));
        }
        if (compound.contains("HitDirZ")) {
            this.entityData.set(DATA_HIT_DIR_Z, Mth.clamp(compound.getFloat("HitDirZ"), -1.0F, 1.0F));
        }
        if (compound.contains("HitZone")) {
            this.entityData.set(DATA_HIT_ZONE, Mth.clamp(compound.getInt("HitZone"), HIT_ZONE_FLANK, HIT_ZONE_REAR));
        }
        if (compound.contains("FlippedOver")) {
            this.entityData.set(DATA_FLIPPED, compound.getBoolean("FlippedOver"));
        }
        if (compound.contains("TurnYawDeg")) {
            this.entityData.set(DATA_TURN_YAW_DEG, Mth.wrapDegrees(compound.getFloat("TurnYawDeg")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("PartsMask", getPartsMask());
        compound.putInt("PrepMask", getPrepMask());
        compound.putBoolean("Settled", true);
        compound.putBoolean("IsBaby", isBabyCarcass());
        compound.putBoolean("Singed", isSinged());
        compound.putInt("WoolColor", getWoolColor().getId());
        compound.putInt("DeathSeed", getDeathSeed());
        compound.putInt("FallSide", getFallSide());
        compound.putFloat("ImpactSpeed", getImpactSpeed());
        compound.putInt("DeathStyle", getDeathStyle());
        compound.putInt("RestPose", getRestPoseIndex());
        compound.putFloat("BloodLevel", getBloodLevel());
        compound.putFloat("HitDirX", getHitDirX());
        compound.putFloat("HitDirZ", getHitDirZ());
        compound.putInt("HitZone", getHitZone());
        compound.putBoolean("FlippedOver", isFlippedOver());
        compound.putFloat("TurnYawDeg", getTurnYawDeg());
    }
}
