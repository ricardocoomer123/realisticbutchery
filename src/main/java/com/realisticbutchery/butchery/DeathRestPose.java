package com.realisticbutchery.butchery;

import net.minecraft.util.Mth;

/**
 * 20 distinct, non-clipping resting death positions (each supporting mirrored L/R orientations)
 * expressed in left-fall ({@code fallSide >= 0}) entity rotation space across all 82 mobs.
 *
 * <p>Rotation convention matching {@code CarcassDeathAnimation} and GeckoLib:
 * {@code jsonRot = (-entityX, -entityY, +entityZ)}. Positive entity X pitches head backward toward
 * supine (+88° = face up); negative entity X pitches forward toward prone (-88° = face down).</p>
 */
public enum DeathRestPose {
    // -------------------------------------------------------------------------
    // Side Lying Variants (0..7) — turning flips Left <-> Right on side
    // -------------------------------------------------------------------------
    P00_SIDE_CLASSIC(0, "rest_p00", 0,
            0.0F, -4.0F, 88.0F, 1.00F,
            0.0F, -4.0F, 88.0F, 1.00F,
            -10.0F, 10.0F, 9.0F, -16.0F, -6.0F, 7.0F, 16.0F, 7.0F, -12.0F, 13.0F, -6.0F, 7.0F, -12.0F, 8.0F, -13.0F),
    P01_SIDE_FETAL_CURL(1, "rest_p01", 1,
            -10.0F, -8.0F, 84.0F, 1.00F,
            -6.0F, -6.0F, 84.0F, 1.00F,
            -22.0F, 12.0F, 16.0F, 52.0F, -10.0F, 12.0F, 44.0F, 8.0F, -14.0F, 48.0F, -12.0F, 14.0F, 54.0F, 14.0F, -16.0F),
    P02_SIDE_SPRAWLED_WIDE(2, "rest_p02", 2,
            6.0F, 6.0F, 89.0F, 1.00F,
            4.0F, 4.0F, 89.0F, 1.00F,
            14.0F, 18.0F, 12.0F, -44.0F, -18.0F, 28.0F, 44.0F, 16.0F, -32.0F, 34.0F, -12.0F, 22.0F, -28.0F, 14.0F, -26.0F),
    P03_SIDE_HEAD_BACK(3, "rest_p03", 3,
            14.0F, -12.0F, 86.0F, 1.00F,
            8.0F, -8.0F, 86.0F, 1.00F,
            26.0F, 14.0F, 18.0F, -14.0F, -4.0F, 12.0F, 26.0F, 6.0F, -18.0F, 18.0F, -8.0F, 10.0F, -22.0F, 10.0F, -18.0F),
    P04_SIDE_RECOVERY(4, "rest_p04", 4,
            -12.0F, -16.0F, 72.0F, 0.96F,
            -8.0F, -12.0F, 72.0F, 0.96F,
            -16.0F, -16.0F, 22.0F, 38.0F, -14.0F, 18.0F, 22.0F, 12.0F, -26.0F, 26.0F, -10.0F, 12.0F, -42.0F, 12.0F, -22.0F),
    P05_SIDE_SLUMPED_FWD(5, "rest_p05", 5,
            -18.0F, 8.0F, 82.0F, 1.00F,
            -10.0F, 6.0F, 82.0F, 1.00F,
            -24.0F, 8.0F, 14.0F, 34.0F, -8.0F, 10.0F, -18.0F, 8.0F, -14.0F, 24.0F, -6.0F, 8.0F, -16.0F, 8.0F, -16.0F),
    P06_SIDE_REACHING(6, "rest_p06", 6,
            4.0F, -10.0F, 87.0F, 1.00F,
            2.0F, -10.0F, 87.0F, 1.00F,
            8.0F, 18.0F, -12.0F, 68.0F, -10.0F, 16.0F, 48.0F, 12.0F, -18.0F, -28.0F, -6.0F, 10.0F, -14.0F, 10.0F, -16.0F),
    P07_SIDE_CROSSED(7, "rest_p07", 7,
            -4.0F, 14.0F, 86.0F, 1.00F,
            -4.0F, 10.0F, 86.0F, 1.00F,
            -10.0F, -16.0F, 8.0F, -14.0F, 12.0F, -10.0F, 24.0F, -10.0F, 14.0F, -22.0F, 14.0F, -8.0F, 26.0F, -12.0F, 12.0F),

    // -------------------------------------------------------------------------
    // Supine / Flat on Back / Belly-Up Variants (8..13) — turning flips to Prone
    // -------------------------------------------------------------------------
    P08_SUPINE_STARFISH(8, "rest_p08", 14,
            88.0F, 0.0F, 6.0F, 1.00F,
            4.0F, -8.0F, 168.0F, 1.02F,
            6.0F, 18.0F, 6.0F, 22.0F, 0.0F, 48.0F, 18.0F, 0.0F, -48.0F, 14.0F, -6.0F, 42.0F, 12.0F, 6.0F, -42.0F),
    P09_SUPINE_ARMS_UP(9, "rest_p09", 15,
            87.0F, 0.0F, -8.0F, 1.00F,
            -6.0F, 6.0F, 172.0F, 1.02F,
            -8.0F, -14.0F, -8.0F, 28.0F, 10.0F, 68.0F, 26.0F, -10.0F, -64.0F, 16.0F, -8.0F, 20.0F, 14.0F, 8.0F, -22.0F),
    P10_SUPINE_ONE_ARM_OUT(10, "rest_p10", 16,
            88.0F, 0.0F, 12.0F, 1.00F,
            0.0F, -10.0F, 164.0F, 1.00F,
            4.0F, 24.0F, 10.0F, 14.0F, 4.0F, 56.0F, 10.0F, -8.0F, -16.0F, 18.0F, -10.0F, 24.0F, 6.0F, 8.0F, -18.0F),
    P11_SUPINE_HEAD_SIDE(11, "rest_p11", 14,
            86.0F, 0.0F, -10.0F, 1.00F,
            6.0F, 0.0F, 176.0F, 1.02F,
            -6.0F, 38.0F, -14.0F, 18.0F, 8.0F, 28.0F, 14.0F, -8.0F, -28.0F, 22.0F, -12.0F, 26.0F, 18.0F, 12.0F, -26.0F),
    P12_SUPINE_DRAMATIC(12, "rest_p12", 17,
            88.0F, 0.0F, 4.0F, 1.00F,
            -4.0F, 12.0F, 166.0F, 1.02F,
            -12.0F, -22.0F, 12.0F, 32.0F, 10.0F, 42.0F, 24.0F, -12.0F, -38.0F, 24.0F, -8.0F, 32.0F, 16.0F, 10.0F, -28.0F),
    P13_SUPINE_TWISTED(13, "rest_p13", 15,
            85.0F, 0.0F, 18.0F, 1.00F,
            -8.0F, -14.0F, 160.0F, 1.00F,
            8.0F, 28.0F, 14.0F, 26.0F, 6.0F, 38.0F, 14.0F, -6.0F, -20.0F, 14.0F, -12.0F, 34.0F, 22.0F, 10.0F, -22.0F),

    // -------------------------------------------------------------------------
    // Prone / Face-Down / Belly-Splay Variants (14..17) — turning flips to Supine
    // -------------------------------------------------------------------------
    P14_PRONE_FACE_LEFT(14, "rest_p14", 8,
            -88.0F, 0.0F, -6.0F, 1.00F,
            -4.0F, -6.0F, 18.0F, 0.88F,
            6.0F, 42.0F, -10.0F, -16.0F, 6.0F, 34.0F, -22.0F, -6.0F, -28.0F, -68.0F, 6.0F, 24.0F, -72.0F, -6.0F, -24.0F),
    P15_PRONE_FACE_RIGHT(15, "rest_p15", 9,
            -87.0F, 0.0F, 8.0F, 1.00F,
            4.0F, 8.0F, 16.0F, 0.88F,
            6.0F, -42.0F, 10.0F, -20.0F, 8.0F, 28.0F, -16.0F, -8.0F, -36.0F, -72.0F, 8.0F, 26.0F, -66.0F, -8.0F, -22.0F),
    P16_PRONE_ARMS_BACK(16, "rest_p16", 10,
            -88.0F, 0.0F, -10.0F, 1.00F,
            -6.0F, -4.0F, 22.0F, 0.78F,
            -8.0F, 24.0F, -12.0F, -24.0F, -8.0F, 18.0F, -28.0F, 8.0F, -18.0F, -68.0F, -10.0F, 18.0F, -72.0F, 10.0F, -18.0F),
    P17_PRONE_FROG_SPLAY(17, "rest_p17", 12,
            -86.0F, 0.0F, 6.0F, 1.00F,
            0.0F, 0.0F, 10.0F, 0.88F,
            4.0F, 16.0F, 14.0F, -18.0F, -8.0F, 68.0F, -22.0F, 8.0F, -68.0F, -38.0F, -10.0F, 66.0F, -42.0F, 10.0F, -66.0F),

    // -------------------------------------------------------------------------
    // 3/4 Diagonal Twisted Recovery Variants (18..19) — flip back <-> belly
    // -------------------------------------------------------------------------
    P18_THREE_QUARTER_BACK(18, "rest_p18", 19,
            68.0F, 0.0F, 48.0F, 0.98F,
            10.0F, -10.0F, 134.0F, 0.90F,
            12.0F, 24.0F, 18.0F, 28.0F, -8.0F, 36.0F, 20.0F, 10.0F, -24.0F, 22.0F, -10.0F, 26.0F, -24.0F, 12.0F, -20.0F),
    P19_THREE_QUARTER_BELLY(19, "rest_p19", 18,
            -68.0F, 0.0F, 46.0F, 0.98F,
            -8.0F, 8.0F, 56.0F, 0.95F,
            -10.0F, -24.0F, 16.0F, -22.0F, -12.0F, 34.0F, -28.0F, 10.0F, -28.0F, -34.0F, -8.0F, 24.0F, -28.0F, 12.0F, -26.0F);

    public static final int COUNT = values().length;

    public final int index;
    public final String animSuffix;
    public final int oppositeIndex;

    public final float humanoidPitchDeg;
    public final float humanoidYawDeg;
    public final float humanoidRollDeg;
    public final float humanoidShiftScale;

    public final float horizPitchDeg;
    public final float horizYawDeg;
    public final float horizRollDeg;
    public final float horizShiftScale;

    public final float headX, headY, headZ;
    public final float limbFLX, limbFLY, limbFLZ;
    public final float limbFRX, limbFRY, limbFRZ;
    public final float limbBLX, limbBLY, limbBLZ;
    public final float limbBRX, limbBRY, limbBRZ;

    DeathRestPose(
            int index,
            String animSuffix,
            int oppositeIndex,
            float humanoidPitchDeg,
            float humanoidYawDeg,
            float humanoidRollDeg,
            float humanoidShiftScale,
            float horizPitchDeg,
            float horizYawDeg,
            float horizRollDeg,
            float horizShiftScale,
            float headX, float headY, float headZ,
            float limbFLX, float limbFLY, float limbFLZ,
            float limbFRX, float limbFRY, float limbFRZ,
            float limbBLX, float limbBLY, float limbBLZ,
            float limbBRX, float limbBRY, float limbBRZ
    ) {
        this.index = index;
        this.animSuffix = animSuffix;
        this.oppositeIndex = oppositeIndex;
        this.humanoidPitchDeg = humanoidPitchDeg;
        this.humanoidYawDeg = humanoidYawDeg;
        this.humanoidRollDeg = humanoidRollDeg;
        this.humanoidShiftScale = humanoidShiftScale;
        this.horizPitchDeg = horizPitchDeg;
        this.horizYawDeg = horizYawDeg;
        this.horizRollDeg = horizRollDeg;
        this.horizShiftScale = horizShiftScale;
        this.headX = headX;
        this.headY = headY;
        this.headZ = headZ;
        this.limbFLX = limbFLX;
        this.limbFLY = limbFLY;
        this.limbFLZ = limbFLZ;
        this.limbFRX = limbFRX;
        this.limbFRY = limbFRY;
        this.limbFRZ = limbFRZ;
        this.limbBLX = limbBLX;
        this.limbBLY = limbBLY;
        this.limbBLZ = limbBLZ;
        this.limbBRX = limbBRX;
        this.limbBRY = limbBRY;
        this.limbBRZ = limbBRZ;
    }

    public String getRestAnimationName(boolean leftFall) {
        return "anim." + this.animSuffix + (leftFall ? "_l" : "_r");
    }

    public static boolean usesHumanoidOrientation(CarcassSpecies.RigType rigType) {
        return rigType == CarcassSpecies.RigType.HUMANOID || rigType == CarcassSpecies.RigType.CREEPER;
    }

    public static DeathRestPose byIndex(int idx) {
        DeathRestPose[] all = values();
        return all[Mth.clamp(idx, 0, all.length - 1)];
    }
}
