package com.realisticbutchery.butchery;

import com.realisticbutchery.RealisticButcheryMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Central species definition for RealisticButchery carcasses (supporting both the 4 core farm animals
 * and all remaining 78 living mobs in Minecraft 1.21.1), carrying model geometry/rig bindings,
 * capsule anti-clipping bounds, tight bone-local OBBs, tissue palettes, and preparation stages.
 */
public final class CarcassSpecies {
    public enum PrepType {
        NONE,
        FEATHERS,
        HIDE,
        WOOL,
        SHELL,
        MUSHROOMS,
        PUMPKIN
    }

    public enum RigType {
        LEGACY_CHICKEN("chicken_carcass"),
        LEGACY_PIG("pig_carcass"),
        LEGACY_COW("cow_carcass"),
        LEGACY_SHEEP("sheep_carcass"),
        QUADRUPED("rig_quadruped"),
        HUMANOID("rig_humanoid"),
        CREEPER("rig_creeper"),
        AVIAN("rig_avian"),
        SPIDER("rig_spider"),
        FISH("rig_fish"),
        SQUID("rig_squid"),
        FLYING("rig_flying"),
        CUBIC("rig_cubic"),
        DRAGON("rig_dragon");

        public final String animationId;

        RigType(String animationId) {
            this.animationId = animationId;
        }
    }

    public static final int ALL_PREP_MASK = 0x1F;

    public static final CarcassSpecies CHICKEN = new CarcassSpecies(
            "chicken", true, RigType.LEGACY_CHICKEN, TissueType.POULTRY,
            "chicken_carcass", "chicken_carcass", -4.5F,
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/chicken_carcass_0.png"),
            1.0F, 0.25F, 0.14F, SoundEvents.CHICKEN_STEP,
            PrepType.FEATHERS,
            88.0F, 8.0F, 0.0F, -4.5F,
            3.0F, 3.0F, 4.0F,
            0.50F, 0.45F, 0.35F, 0.44D, 0.55F, 1.0F,
            11, 21, 150.0F, 110.0F, 110.0F, 0.19F, 1.0F,
            new AABB(-3.2D / 16.0D, 4.8D / 16.0D, -4.2D / 16.0D, 3.2D / 16.0D, 11.2D / 16.0D, 4.2D / 16.0D),
            buildChickenParts(),
            buildChickenPrepZones()
    );

    public static final CarcassSpecies PIG = new CarcassSpecies(
            "pig", true, RigType.LEGACY_PIG, TissueType.RED_MEAT,
            "pig_carcass", "pig_carcass", -4.8F,
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/pig_carcass.png"),
            1.0F, 0.38F, 0.26F, SoundEvents.PIG_STEP,
            PrepType.NONE,
            88.0F, 10.0F, 0.0F, -4.8F,
            5.0F, 4.0F, 8.0F,
            0.90F, 0.65F, 0.62F, 0.66D, 0.88F, 1.30F,
            12, 23, 165.0F, 0.0F, 0.0F, 0.31F, 1.35F,
            null,
            buildPigParts(),
            List.of()
    );

    public static final CarcassSpecies COW = new CarcassSpecies(
            "cow", true, RigType.LEGACY_COW, TissueType.RED_MEAT,
            "cow_carcass", "cow_carcass", -10.8F,
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/cow_carcass_0.png"),
            1.0F, 0.48F, 0.34F, SoundEvents.COW_STEP,
            PrepType.HIDE,
            88.0F, 17.0F, 1.0F, -10.8F,
            6.0F, 5.0F, 9.0F,
            0.90F, 0.80F, 0.82F, 0.80D, 1.15F, 1.65F,
            13, 25, 180.0F, 125.0F, 125.0F, 0.375F, 1.60F,
            new AABB(-6.3D / 16.0D, 11.8D / 16.0D, -8.3D / 16.0D, 6.3D / 16.0D, 22.3D / 16.0D, 10.3D / 16.0D),
            buildCowParts(),
            buildCowPrepZones()
    );

    public static final CarcassSpecies SHEEP = new CarcassSpecies(
            "sheep", true, RigType.LEGACY_SHEEP, TissueType.RED_MEAT,
            "sheep_carcass", "sheep_carcass", -9.6F,
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/sheep_carcass_0.png"),
            1.0F, 0.41F, 0.30F, SoundEvents.SHEEP_STEP,
            PrepType.WOOL,
            88.0F, 15.0F, 0.0F, -9.6F,
            4.4F, 3.4F, 8.0F,
            0.90F, 0.75F, 0.65F, 0.74D, 0.94F, 1.20F,
            12, 23, 165.0F, 110.0F, 55.0F, 0.27F, 1.30F,
            new AABB(-5.9D / 16.0D, 10.2D / 16.0D, -9.8D / 16.0D, 5.9D / 16.0D, 19.8D / 16.0D, 9.8D / 16.0D),
            buildSheepParts(),
            buildSheepPrepZones()
    );

    public final String id;
    public final boolean legacyDedicated;
    public final RigType rigType;
    public final TissueType tissueType;
    public final String geoModelId;
    public final String animationId;
    public final float rigReferenceShiftYPx;
    public final ResourceLocation defaultTexture;
    public final float visualScale;
    public final float separationRadius;
    public final float capsuleHalfLength;
    public final SoundEvent stepSound;

    public final PrepType prepType;
    public final float restRollDeg;
    public final float restPivotYPx;
    public final float rootPivotZPx;
    public final float restShiftYPx;
    public final float torsoHalfWPx;
    public final float torsoHalfHPx;
    public final float torsoHalfDPx;
    public final float entityWidth;
    public final float entityHeight;
    public final float shadowRadius;
    public final double topSurfaceHeight;
    public final float handBoundsXZ;
    public final float massScale;
    public final int collapseImpactTick;
    public final int settleTick;
    public final float cutStrokePx;
    public final float prepStrokePx;
    public final float shearsStrokePx;
    public final float bodyUpperFlankOffsetX;
    public final float cutGuideScale;

    private final AABB prepHullLocalAABB;
    private final List<PartSpec> allParts;
    private final List<PartSpec> outerParts;
    private final List<PrepZoneSpec> prepZones;
    private final int allPartsMask;
    private final int outerPartsMask;

    public CarcassSpecies(
            String id,
            boolean legacyDedicated,
            RigType rigType,
            TissueType tissueType,
            String geoModelId,
            String animationId,
            float rigReferenceShiftYPx,
            ResourceLocation defaultTexture,
            float visualScale,
            float separationRadius,
            float capsuleHalfLength,
            SoundEvent stepSound,
            PrepType prepType,
            float restRollDeg, float restPivotYPx, float rootPivotZPx, float restShiftYPx,
            float torsoHalfWPx, float torsoHalfHPx, float torsoHalfDPx,
            float entityWidth, float entityHeight, float shadowRadius,
            double topSurfaceHeight, float handBoundsXZ, float massScale,
            int collapseImpactTick, int settleTick,
            float cutStrokePx, float prepStrokePx, float shearsStrokePx,
            float bodyUpperFlankOffsetX, float cutGuideScale,
            AABB prepHullLocalAABB,
            List<PartSpec> parts,
            List<PrepZoneSpec> prepZones
    ) {
        this.id = id;
        this.legacyDedicated = legacyDedicated;
        this.rigType = rigType;
        this.tissueType = tissueType;
        this.geoModelId = geoModelId;
        this.animationId = animationId;
        this.rigReferenceShiftYPx = rigReferenceShiftYPx;
        this.defaultTexture = defaultTexture;
        this.visualScale = visualScale;
        this.separationRadius = separationRadius;
        this.capsuleHalfLength = capsuleHalfLength;
        this.stepSound = stepSound;
        this.prepType = prepType;
        this.restRollDeg = restRollDeg;
        this.restPivotYPx = restPivotYPx;
        this.rootPivotZPx = rootPivotZPx;
        this.restShiftYPx = restShiftYPx;
        this.torsoHalfWPx = torsoHalfWPx;
        this.torsoHalfHPx = torsoHalfHPx;
        this.torsoHalfDPx = torsoHalfDPx;
        this.entityWidth = entityWidth;
        this.entityHeight = entityHeight;
        this.shadowRadius = shadowRadius;
        this.topSurfaceHeight = topSurfaceHeight;
        this.handBoundsXZ = handBoundsXZ;
        this.massScale = massScale;
        this.collapseImpactTick = collapseImpactTick;
        this.settleTick = settleTick;
        this.cutStrokePx = cutStrokePx;
        this.prepStrokePx = prepStrokePx;
        this.shearsStrokePx = shearsStrokePx;
        this.bodyUpperFlankOffsetX = bodyUpperFlankOffsetX;
        this.cutGuideScale = cutGuideScale;
        this.allParts = Collections.unmodifiableList(parts);
        int bodyIdx = parts.size() - 1;
        this.outerParts = Collections.unmodifiableList(parts.subList(0, bodyIdx));
        this.prepZones = Collections.unmodifiableList(prepZones);
        this.allPartsMask = (1 << parts.size()) - 1;
        this.outerPartsMask = this.allPartsMask & ~parts.get(bodyIdx).bit;
        this.prepHullLocalAABB = prepHullLocalAABB != null
                ? prepHullLocalAABB
                : parts.get(bodyIdx).getCarcassLocalAABB(0.03F);
    }

    /**
     * Converts raw Bedrock {@code *.geo.json} pixel coordinates into rendered entity-local
     * pixels after GeckoLib's X-negation and the settled {@code restRollDeg} around (0, restPivotYPx, 0) plus {@code restShiftYPx}.
     */
    public static Vec3 geoPixelsToRenderedPixels(
            float restRollDeg, float pivotYPx, float shiftYPx,
            float gx, float gy, float gz
    ) {
        double rx = -gx;
        double dy = gy - pivotYPx;
        double rad = Math.toRadians(restRollDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double px = rx * cos - dy * sin;
        double py = rx * sin + dy * cos + pivotYPx + shiftYPx;
        return new Vec3(px, py, gz);
    }

    public List<PartSpec> parts() {
        return this.allParts;
    }

    public List<PartSpec> outerParts() {
        return this.outerParts;
    }

    public PartSpec getBodyPart() {
        return this.allParts.get(this.allParts.size() - 1);
    }

    public int allPartsMask() {
        return this.allPartsMask;
    }

    public int outerPartsMask() {
        return this.outerPartsMask;
    }

    public PartSpec getPart(int index) {
        if (index < 0 || index >= this.allParts.size()) {
            return null;
        }
        return this.allParts.get(index);
    }

    public PartSpec getPartByBoneName(String boneName) {
        for (PartSpec part : this.allParts) {
            if (part.boneName.equals(boneName)) {
                return part;
            }
        }
        return null;
    }

    public PartSpec getPartByStumpName(String stumpBoneName) {
        for (PartSpec part : this.allParts) {
            if (part.stumpBoneName != null && part.stumpBoneName.equals(stumpBoneName)) {
                return part;
            }
        }
        return null;
    }

    public List<PrepZoneSpec> prepZones() {
        return this.prepZones;
    }

    public PrepZoneSpec getPrepZone(int index) {
        if (index < 0 || index >= this.prepZones.size()) {
            return null;
        }
        return this.prepZones.get(index);
    }

    public PrepZoneSpec getPrepZoneByBoneName(String boneName) {
        for (PrepZoneSpec zone : this.prepZones) {
            if (zone.boneName.equals(boneName)) {
                return zone;
            }
        }
        return null;
    }

    public boolean hasPrepStage() {
        return this.prepType != PrepType.NONE && !this.prepZones.isEmpty();
    }

    public int allPrepMask() {
        return hasPrepStage() ? ((1 << this.prepZones.size()) - 1) : 0;
    }

    public float getPrepStrokePx(boolean usingShears) {
        if ((this.prepType == PrepType.WOOL || this.prepType == PrepType.MUSHROOMS) && usingShears) {
            return this.shearsStrokePx;
        }
        return this.prepStrokePx;
    }

    public String getPrepRequiredLangKey() {
        return switch (this.prepType) {
            case FEATHERS -> "message.realisticbutchery.pluck_first";
            case HIDE -> "message.realisticbutchery.skin_first";
            case WOOL -> "message.realisticbutchery.shear_first";
            case SHELL -> "message.realisticbutchery.pry_shell_first";
            case MUSHROOMS -> "message.realisticbutchery.shear_mushrooms_first";
            case PUMPKIN -> "message.realisticbutchery.remove_pumpkin_first";
            case NONE -> "message.realisticbutchery.use_knife";
        };
    }

    public String getDisplayNameLangKey() {
        return "entity.realisticbutchery." + this.id + "_carcass";
    }

    /**
     * Upright carcass-local AABB (in blocks, GeckoLib X-negated) matching the unprepared outer hull
     * cube in {@code *.geo.json} so horizontal eye-level rays hitting the unprepared body cleanly
     * map to the nearest remaining preparation zone.
     */
    public AABB getPrepHullLocalAABB() {
        return this.prepHullLocalAABB;
    }

    // -------------------------------------------------------------------------
    // Core 4 legacy species anatomical definitions (100% preserved)
    // -------------------------------------------------------------------------

    private static List<PartSpec> buildChickenParts() {
        final float r = 88.0F, py = 8.0F, sy = -4.5F;
        return Arrays.asList(
                new PartSpec(0, "head", "stump_head", "part.realisticbutchery.head", r, py, sy,
                        0.0F, 9.2F, -3.6F, 0.0F, 11.5F, -5.75F, 2.0F, 3.5F, 1.85F,
                        4.4F, 3.2F, 0.0F, 0.0F, 0.0F, 0.0F, -6.0F, 1.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.22F, -1.0F),
                new PartSpec(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", r, py, sy,
                        2.8F, 10.6F, 0.0F, 3.42F, 9.0F, 0.0F, 0.48F, 2.0F, 3.0F,
                        5.4F, 2.8F, 90.0F, 0.0F, 18.0F, -12.0F, -4.0F, 0.0F, 1.0F, Mth.HALF_PI, -1.0F, 0.22F, 0.0F),
                new PartSpec(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", r, py, sy,
                        -2.8F, 10.6F, 0.0F, -3.42F, 9.0F, 0.0F, 0.48F, 2.0F, 3.0F,
                        5.4F, 2.8F, 90.0F, 0.0F, -18.0F, 12.0F, -4.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.2F, 0.28F, 0.0F),
                new PartSpec(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", r, py, sy,
                        1.5F, 5.4F, 1.0F, 1.50F, 2.48F, -0.25F, 1.30F, 2.46F, 1.75F,
                        4.0F, 2.8F, 80.0F, 0.0F, 20.0F, -14.0F, -8.0F, 0.18F, 0.98F, 1.22F, 1.0F, 0.20F, -0.35F),
                new PartSpec(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", r, py, sy,
                        -1.5F, 5.4F, 1.0F, -1.50F, 2.48F, -0.25F, 1.30F, 2.46F, 1.75F,
                        4.0F, 2.8F, 100.0F, 0.0F, -20.0F, 14.0F, -8.0F, -0.18F, 0.98F, 1.92F, 1.0F, 0.24F, 0.45F),
                new PartSpec(5, "breast_left", null, "part.realisticbutchery.breast_left", r, py, sy,
                        2.3F, 8.0F, 0.0F, 2.32F, 8.0F, 0.0F, 0.60F, 3.0F, 3.95F,
                        6.8F, 2.6F, 90.0F, 0.0F, 14.0F, -8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, -0.75F, 0.22F, 0.0F),
                new PartSpec(6, "breast_right", null, "part.realisticbutchery.breast_right", r, py, sy,
                        -2.3F, 8.0F, 0.0F, -2.32F, 8.0F, 0.0F, 0.60F, 3.0F, 3.95F,
                        6.8F, 2.6F, 90.0F, 0.0F, -14.0F, 8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.75F, 0.22F, 0.0F),
                new PartSpec(7, "body", null, "part.realisticbutchery.body", r, py, sy,
                        0.0F, 8.0F, 0.0F, 0.0F, 8.0F, 0.0F, 1.70F, 2.8F, 3.80F,
                        7.8F, 3.6F, 90.0F, 0.0F, 0.0F, 0.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.25F, 0.0F)
        );
    }

    private static List<PrepZoneSpec> buildChickenPrepZones() {
        final float r = 88.0F, py = 8.0F, sy = -4.5F;
        return Arrays.asList(
                new PrepZoneSpec(0, "tuft_neck", "prep.realisticbutchery.tuft_neck", r, py, sy, 0.0F, 10.6F, -3.2F, 1.45F, 1.55F, 1.45F, false),
                new PrepZoneSpec(1, "tuft_wing_l", "prep.realisticbutchery.tuft_wing_l", r, py, sy, 2.4F, 11.2F, -0.4F, 1.45F, 1.55F, 1.45F, false),
                new PrepZoneSpec(2, "tuft_wing_r", "prep.realisticbutchery.tuft_wing_r", r, py, sy, -3.6F, 9.2F, -0.4F, 1.45F, 1.55F, 1.45F, false),
                new PrepZoneSpec(3, "tuft_back", "prep.realisticbutchery.tuft_back", r, py, sy, -1.8F, 11.1F, 0.6F, 1.45F, 1.55F, 1.45F, false),
                new PrepZoneSpec(4, "tuft_tail", "prep.realisticbutchery.tuft_tail", r, py, sy, -0.6F, 9.2F, 4.1F, 1.45F, 1.55F, 1.45F, false)
        );
    }

    private static List<PartSpec> buildPigParts() {
        final float r = 88.0F, py = 10.0F, sy = -4.8F;
        return Arrays.asList(
                new PartSpec(0, "head", "stump_head", "part.realisticbutchery.head", r, py, sy,
                        0.0F, 11.2F, -6.5F, 0.0F, 11.6F, -11.28F, 4.0F, 4.0F, 3.22F,
                        7.0F, 4.5F, 0.0F, 0.0F, 0.0F, 0.0F, -6.0F, 1.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.24F, -1.1F),
                new PartSpec(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", r, py, sy,
                        2.9F, 6.4F, -5.0F, 2.9F, 2.98F, -5.0F, 2.0F, 2.96F, 2.0F,
                        5.5F, 3.5F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -0.95F, 0.22F, -0.45F),
                new PartSpec(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", r, py, sy,
                        -2.9F, 6.4F, -5.0F, -2.9F, 2.98F, -5.0F, 2.0F, 2.96F, 2.0F,
                        5.5F, 3.5F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.45F, 0.26F, -0.45F),
                new PartSpec(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", r, py, sy,
                        2.9F, 6.4F, 7.0F, 2.9F, 2.98F, 7.0F, 2.0F, 2.96F, 2.0F,
                        5.5F, 3.5F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -0.95F, 0.22F, 0.55F),
                new PartSpec(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", r, py, sy,
                        -2.9F, 6.4F, 7.0F, -2.9F, 2.98F, 7.0F, 2.0F, 2.96F, 2.0F,
                        5.5F, 3.5F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.45F, 0.26F, 0.55F),
                new PartSpec(5, "ribs_left", null, "part.realisticbutchery.ribs_left", r, py, sy,
                        4.2F, 9.1F, 0.0F, 4.26F, 9.05F, 0.0F, 0.74F, 3.02F, 8.0F,
                        11.5F, 3.6F, 90.0F, 0.0F, 16.0F, -8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, -0.85F, 0.24F, 0.0F),
                new PartSpec(6, "ribs_right", null, "part.realisticbutchery.ribs_right", r, py, sy,
                        -4.2F, 9.1F, 0.0F, -4.26F, 9.05F, 0.0F, 0.74F, 3.02F, 8.0F,
                        11.5F, 3.6F, 90.0F, 0.0F, -16.0F, 8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.85F, 0.24F, 0.0F),
                new PartSpec(7, "loin_back", null, "part.realisticbutchery.loin_back", r, py, sy,
                        0.0F, 13.0F, 0.0F, 0.0F, 13.06F, 0.0F, 5.0F, 0.94F, 8.0F,
                        12.0F, 3.8F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.28F, 0.0F),
                new PartSpec(8, "body", null, "part.realisticbutchery.body", r, py, sy,
                        0.0F, 10.0F, 0.0F, 0.0F, 9.15F, 0.0F, 3.50F, 2.92F, 7.8F,
                        13.0F, 4.8F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.28F, 0.0F)
        );
    }

    private static List<PartSpec> buildCowParts() {
        final float r = 88.0F, py = 17.0F, sy = -10.8F;
        return Arrays.asList(
                new PartSpec(0, "head", "stump_head", "part.realisticbutchery.head", r, py, sy,
                        0.0F, 19.2F, -7.5F, 0.0F, 19.8F, -10.78F, 4.2F, 4.3F, 2.72F,
                        7.6F, 4.8F, 0.0F, 0.0F, 0.0F, 0.0F, -6.0F, 1.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.24F, -1.2F),
                new PartSpec(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", r, py, sy,
                        3.8F, 12.4F, -6.0F, 3.8F, 5.98F, -6.0F, 2.0F, 5.96F, 2.0F,
                        6.0F, 4.0F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -1.0F, 0.22F, -0.5F),
                new PartSpec(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", r, py, sy,
                        -3.8F, 12.4F, -6.0F, -3.8F, 5.98F, -6.0F, 2.0F, 5.96F, 2.0F,
                        6.0F, 4.0F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.5F, 0.26F, -0.5F),
                new PartSpec(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", r, py, sy,
                        3.8F, 12.4F, 7.0F, 3.8F, 5.98F, 7.0F, 2.0F, 5.96F, 2.0F,
                        6.0F, 4.0F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -1.0F, 0.22F, 0.65F),
                new PartSpec(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", r, py, sy,
                        -3.8F, 12.4F, 7.0F, -3.8F, 5.98F, 7.0F, 2.0F, 5.96F, 2.0F,
                        6.0F, 4.0F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.5F, 0.26F, 0.65F),
                new PartSpec(5, "ribs_left", null, "part.realisticbutchery.ribs_left", r, py, sy,
                        5.1F, 16.0F, 1.0F, 5.21F, 15.90F, 1.0F, 0.79F, 3.88F, 9.0F,
                        13.5F, 4.4F, 90.0F, 0.0F, 16.0F, -8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, -0.95F, 0.26F, 0.0F),
                new PartSpec(6, "ribs_right", null, "part.realisticbutchery.ribs_right", r, py, sy,
                        -5.1F, 16.0F, 1.0F, -5.21F, 15.90F, 1.0F, 0.79F, 3.88F, 9.0F,
                        13.5F, 4.4F, 90.0F, 0.0F, -16.0F, 8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.95F, 0.26F, 0.0F),
                new PartSpec(7, "loin_back", null, "part.realisticbutchery.loin_back", r, py, sy,
                        0.0F, 20.9F, 1.0F, 0.0F, 20.91F, 1.0F, 6.0F, 1.09F, 9.0F,
                        14.0F, 4.6F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.30F, 0.0F),
                new PartSpec(8, "body", null, "part.realisticbutchery.body", r, py, sy,
                        0.0F, 17.0F, 1.0F, 0.0F, 16.0F, 1.0F, 4.40F, 3.78F, 8.8F,
                        15.0F, 5.4F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.30F, 0.0F)
        );
    }

    private static List<PrepZoneSpec> buildCowPrepZones() {
        final float r = 88.0F, py = 17.0F, sy = -10.8F;
        return Arrays.asList(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", r, py, sy, -4.8F, 19.2F, -6.2F, 2.2F, 2.0F, 2.0F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", r, py, sy, -6.1F, 16.5F, -3.2F, 1.8F, 2.2F, 2.2F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", r, py, sy, -3.2F, 22.1F, 1.0F, 2.2F, 1.8F, 2.4F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", r, py, sy, -6.1F, 16.0F, 3.2F, 1.8F, 2.2F, 2.2F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", r, py, sy, -4.6F, 19.0F, 8.2F, 2.2F, 2.0F, 2.0F, true)
        );
    }

    private static List<PartSpec> buildSheepParts() {
        final float r = 88.0F, py = 15.0F, sy = -9.6F;
        return Arrays.asList(
                new PartSpec(0, "head", "stump_head", "part.realisticbutchery.head", r, py, sy,
                        0.0F, 16.8F, -7.2F, 0.0F, 18.0F, -10.63F, 3.0F, 3.0F, 2.57F,
                        6.2F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F, -6.0F, 1.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.24F, -1.1F),
                new PartSpec(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", r, py, sy,
                        2.2F, 12.2F, -5.0F, 2.2F, 5.98F, -5.0F, 1.95F, 5.96F, 2.0F,
                        5.2F, 3.4F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -0.95F, 0.22F, -0.45F),
                new PartSpec(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", r, py, sy,
                        -2.2F, 12.2F, -5.0F, -2.2F, 5.98F, -5.0F, 1.95F, 5.96F, 2.0F,
                        5.2F, 3.4F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.45F, 0.26F, -0.45F),
                new PartSpec(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", r, py, sy,
                        2.2F, 12.2F, 7.0F, 2.2F, 5.98F, 7.0F, 1.95F, 5.96F, 2.0F,
                        5.2F, 3.4F, 82.0F, 0.0F, 18.0F, -12.0F, -6.0F, 0.16F, 0.99F, 1.25F, -0.95F, 0.22F, 0.55F),
                new PartSpec(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", r, py, sy,
                        -2.2F, 12.2F, 7.0F, -2.2F, 5.98F, 7.0F, 1.95F, 5.96F, 2.0F,
                        5.2F, 3.4F, 98.0F, 0.0F, -18.0F, 12.0F, -6.0F, -0.16F, 0.99F, 1.88F, 0.45F, 0.26F, 0.55F),
                new PartSpec(5, "ribs_left", null, "part.realisticbutchery.ribs_left", r, py, sy,
                        3.3F, 14.3F, 0.0F, 3.36F, 14.25F, 0.0F, 0.64F, 2.23F, 8.0F,
                        11.5F, 3.4F, 90.0F, 0.0F, 16.0F, -8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, -0.85F, 0.24F, 0.0F),
                new PartSpec(6, "ribs_right", null, "part.realisticbutchery.ribs_right", r, py, sy,
                        -3.3F, 14.3F, 0.0F, -3.36F, 14.25F, 0.0F, 0.64F, 2.23F, 8.0F,
                        11.5F, 3.4F, 90.0F, 0.0F, -16.0F, 8.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.85F, 0.24F, 0.0F),
                new PartSpec(7, "loin_back", null, "part.realisticbutchery.loin_back", r, py, sy,
                        0.0F, 17.2F, 0.0F, 0.0F, 17.26F, 0.0F, 4.0F, 0.74F, 8.0F,
                        12.0F, 3.6F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.28F, 0.0F),
                new PartSpec(8, "body", null, "part.realisticbutchery.body", r, py, sy,
                        0.0F, 15.0F, 0.0F, 0.0F, 14.35F, 0.0F, 2.70F, 2.13F, 7.8F,
                        13.0F, 4.4F, 90.0F, 0.0F, 0.0F, 0.0F, -8.0F, 0.0F, 1.0F, Mth.HALF_PI, 0.0F, 0.28F, 0.0F)
        );
    }

    private static List<PrepZoneSpec> buildSheepPrepZones() {
        final float r = 88.0F, py = 15.0F, sy = -9.6F;
        return Arrays.asList(
                new PrepZoneSpec(0, "wool_neck", "prep.realisticbutchery.wool_neck", r, py, sy, -4.0F, 16.8F, -6.2F, 2.0F, 2.0F, 2.0F, true),
                new PrepZoneSpec(1, "wool_shoulder", "prep.realisticbutchery.wool_shoulder", r, py, sy, -5.6F, 15.0F, -2.6F, 1.9F, 2.0F, 2.0F, true),
                new PrepZoneSpec(2, "wool_back", "prep.realisticbutchery.wool_back", r, py, sy, -2.5F, 19.2F, 0.5F, 2.1F, 1.8F, 2.2F, true),
                new PrepZoneSpec(3, "wool_flank", "prep.realisticbutchery.wool_flank", r, py, sy, -5.6F, 14.8F, 3.0F, 1.9F, 2.0F, 2.0F, true),
                new PrepZoneSpec(4, "wool_rump", "prep.realisticbutchery.wool_rump", r, py, sy, -3.8F, 16.5F, 7.6F, 2.0F, 2.0F, 2.0F, true)
        );
    }
}
