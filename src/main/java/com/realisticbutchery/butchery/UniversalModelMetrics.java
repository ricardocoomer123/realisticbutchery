package com.realisticbutchery.butchery;

import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Auto-generated 1:1 vanilla model geometry metrics, ground-flush rest shifts, and exact
 * per-bone raycast hitboxes derived from Minecraft 1.21.1's compiled LayerDefinitions.
 */
public final class UniversalModelMetrics {
    public record Metric(
            String geoId,
            float pivotYPx,
            float restShiftYPx,
            float entityWidth,
            float entityHeight,
            float shadowRadius,
            float separationRadius,
            float capsuleHalfLength,
            List<PartSpec> parts,
            List<PrepZoneSpec> prepZones
    ) {}

    private static final Map<String, Metric> BY_GEO = new HashMap<>();

    static {
        reg0();
        reg1();
        reg2();
        reg3();
        reg4();
        reg5();
        reg6();
        reg7();
        reg8();
        reg9();
        reg10();
        reg11();
        reg12();
        reg13();
        reg14();
        reg15();
        reg16();
        reg17();
        reg18();
        reg19();
        reg20();
        reg21();
        reg22();
        reg23();
        reg24();
        reg25();
        reg26();
        reg27();
        reg28();
        reg29();
        reg30();
        reg31();
        reg32();
        reg33();
        reg34();
        reg35();
        reg36();
        reg37();
        reg38();
        reg39();
        reg40();
        reg41();
        reg42();
        reg43();
        reg44();
        reg45();
        reg46();
        reg47();
        reg48();
        reg49();
        reg50();
        reg51();
        reg52();
        reg53();
        reg54();
        reg55();
        reg56();
        reg57();
        reg58();
        reg59();
    }

    private UniversalModelMetrics() {}

    public static Metric get(String geoId) {
        Metric m = BY_GEO.get(geoId);
        if (m == null) throw new IllegalStateException("Missing UniversalModelMetrics for " + geoId);
        return m;
    }

    private static PartSpec p(int idx, String bone, String stump, String lang, int reqMask, float py, float sy,
                              float ax, float ay, float az, float bx, float by, float bz,
                              float hw, float hh, float hd, float gw, float gh, float ex, float ey, float ez) {
        return new PartSpec(idx, bone, stump, lang, reqMask, 88.0F, py, sy, ax, ay, az, bx, by, bz, hw, hh, hd,
                gw, gh, Math.abs(ex) > 0.1F ? 90.0F : 0.0F, 0.0F, 0.0F, 0.0F, -6.0F, 0.0F, 1.0F, Mth.HALF_PI,
                ex * 0.9F, 0.24F + ey * 0.1F, ez * 0.6F);
    }

    private static void reg0() {
        float py = 18.000F, sy = -14.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, 0.000F, 4.850F, 4.850F, 4.850F, 6.79F, 5.82F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 1.900F, 12.000F, 0.000F, 1.900F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -1.900F, 12.000F, 0.000F, -1.900F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("humanoid_carcass", new Metric("humanoid_carcass", py, sy, 0.664F, 1.000F, 0.500F, 0.300F, 0.080F, parts, preps));
    }
    private static void reg1() {
        float py = 18.000F, sy = -14.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, 0.000F, 4.850F, 4.850F, 4.850F, 6.79F, 5.82F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 1.900F, 12.000F, 0.000F, 1.900F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -1.900F, 12.000F, 0.000F, -1.900F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("drowned_carcass", new Metric("drowned_carcass", py, sy, 0.664F, 1.000F, 0.500F, 0.300F, 0.080F, parts, preps));
    }
    private static void reg2() {
        float py = 18.000F, sy = -13.750F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, -0.500F, 8.216F, 4.350F, 4.850F, 11.50F, 5.22F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 6.000F, 18.000F, 0.000F, 2.600F, 6.600F, 2.600F, 4.00F, 3.12F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -6.000F, 18.000F, 0.000F, 2.600F, 6.600F, 2.600F, 4.00F, 3.12F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 1.900F, 12.000F, 0.000F, 1.900F, 6.000F, 0.000F, 2.600F, 6.600F, 2.600F, 4.00F, 3.12F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -1.900F, 12.000F, 0.000F, -1.900F, 6.000F, 0.000F, 2.600F, 6.600F, 2.600F, 4.00F, 3.12F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("piglin_carcass", new Metric("piglin_carcass", py, sy, 0.677F, 1.031F, 0.516F, 0.309F, 0.080F, parts, preps));
    }
    private static void reg3() {
        float py = 18.000F, sy = -14.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, 0.000F, 4.850F, 4.850F, 4.850F, 6.79F, 5.82F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 5.000F, 18.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -5.000F, 18.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("skeleton_carcass", new Metric("skeleton_carcass", py, sy, 0.558F, 0.750F, 0.375F, 0.250F, 0.080F, parts, preps));
    }
    private static void reg4() {
        float py = 18.000F, sy = -14.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, 0.000F, 4.850F, 4.850F, 4.850F, 6.79F, 5.82F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 5.000F, 18.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -5.000F, 18.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 1.350F, 6.350F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "mush_front", "prep.realisticbutchery.mushrooms_front", 88.0F, py, sy, 3.000F, 33.000F, 3.000F, 2.521F, 2.400F, 2.521F, false),
                new PrepZoneSpec(1, "mush_back", "prep.realisticbutchery.mushrooms_back", 88.0F, py, sy, -2.500F, 28.939F, 1.439F, 3.021F, 6.461F, 6.961F, false)
        );
        BY_GEO.put("bogged_carcass", new Metric("bogged_carcass", py, sy, 0.558F, 0.750F, 0.375F, 0.250F, 0.080F, parts, preps));
    }
    private static void reg5() {
        float py = 14.000F, sy = -6.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.755F, -0.745F, 4.860F, 6.105F, 5.605F, 7.85F, 5.83F, 0, 0, -1),
                p(1, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(2, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(3, "ribs_left", null, "part.realisticbutchery.ribs_left", 2, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 2.900F, 4.06F, 3.00F, -1, 0, 0),
                p(4, "ribs_right", null, "part.realisticbutchery.ribs_right", 4, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 2.900F, 4.06F, 3.00F, 1, 0, 0),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 3.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, 0.000F, 22.600F, -3.150F, 3.200F, 1.900F, 1.800F, false),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -4.150F, 19.800F, -0.400F, 1.900F, 2.600F, 2.400F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, 0.000F, 19.400F, 3.150F, 3.200F, 2.400F, 1.800F, false),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, 0.000F, 16.000F, -3.150F, 3.200F, 2.400F, 1.800F, false),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -4.150F, 14.400F, 0.400F, 1.900F, 2.600F, 2.400F, true)
        );
        BY_GEO.put("villager_carcass", new Metric("villager_carcass", py, sy, 0.719F, 1.000F, 0.500F, 0.500F, 0.080F, parts, preps));
    }
    private static void reg6() {
        float py = 14.000F, sy = -9.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.000F, -0.775F, 4.800F, 6.800F, 5.575F, 7.80F, 5.76F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 14.000F, 0.000F, 2.751F, 14.000F, 0.000F, 1.149F, 9.900F, 2.900F, 4.06F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 14.000F, 0.000F, -2.751F, 14.000F, 0.000F, 1.149F, 9.900F, 2.900F, 4.06F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 14.000F, 0.000F, 0.000F, 14.000F, 0.000F, 4.350F, 10.350F, 3.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("illager_carcass", new Metric("illager_carcass", py, sy, 0.703F, 1.000F, 0.500F, 0.300F, 0.080F, parts, preps));
    }
    private static void reg7() {
        float py = 14.000F, sy = -6.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 33.379F, -0.750F, 5.350F, 10.729F, 6.100F, 8.54F, 6.42F, 0, 0, -1),
                p(1, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(2, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(3, "ribs_left", null, "part.realisticbutchery.ribs_left", 2, py, sy, 1.953F, 18.000F, 0.000F, 2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 2.900F, 4.06F, 3.00F, -1, 0, 0),
                p(4, "ribs_right", null, "part.realisticbutchery.ribs_right", 4, py, sy, -1.953F, 18.000F, 0.000F, -2.751F, 18.000F, 0.000F, 1.149F, 5.900F, 2.900F, 4.06F, 3.00F, 1, 0, 0),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 6.350F, 3.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("witch_carcass", new Metric("witch_carcass", py, sy, 0.732F, 1.000F, 0.500F, 0.500F, 0.080F, parts, preps));
    }
    private static void reg8() {
        float py = 14.000F, sy = -10.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 28.750F, -0.750F, 4.850F, 6.100F, 5.600F, 7.84F, 5.82F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 22.000F, 0.000F, 6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 22.000F, 0.000F, -6.000F, 18.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 12.000F, 0.000F, 2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 12.000F, 0.000F, -2.000F, 6.000F, 0.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 14.000F, 0.000F, 2.751F, 14.000F, 0.000F, 1.149F, 9.900F, 2.900F, 4.06F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 14.000F, 0.000F, -2.751F, 14.000F, 0.000F, 1.149F, 9.900F, 2.900F, 4.06F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 14.000F, 0.000F, 0.000F, 14.000F, 0.000F, 4.350F, 10.350F, 3.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("zombie_villager_carcass", new Metric("zombie_villager_carcass", py, sy, 0.704F, 1.000F, 0.500F, 0.300F, 0.080F, parts, preps));
    }
    private static void reg9() {
        float py = 32.000F, sy = -28.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 37.000F, 0.000F, 0.000F, 41.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 36.000F, 0.000F, 5.000F, 23.000F, 0.000F, 1.350F, 15.350F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 36.000F, 0.000F, -5.000F, 23.000F, 0.000F, 1.350F, 15.350F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 2.000F, 29.000F, 0.000F, 2.000F, 14.000F, 0.000F, 1.350F, 15.350F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -2.000F, 29.000F, 0.000F, -2.000F, 14.000F, 0.000F, 1.350F, 15.350F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 32.000F, 0.000F, 2.751F, 32.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 32.000F, 0.000F, -2.751F, 32.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 32.000F, 0.000F, 0.000F, 32.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("enderman_carcass", new Metric("enderman_carcass", py, sy, 0.531F, 0.750F, 0.375F, 0.250F, 0.080F, parts, preps));
    }
    private static void reg10() {
        float py = 24.500F, sy = -15.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 31.000F, -2.000F, 0.000F, 37.500F, -4.500F, 4.350F, 5.850F, 5.350F, 7.49F, 5.22F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 0.000F, 31.000F, 0.000F, 11.000F, 18.500F, 0.000F, 2.350F, 15.350F, 3.350F, 4.69F, 3.00F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, 0.000F, 31.000F, 0.000F, -11.000F, 18.500F, 0.000F, 2.350F, 15.350F, 3.350F, 4.69F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 5.000F, 13.000F, 0.000F, 4.500F, 8.000F, -0.500F, 3.350F, 8.350F, 2.850F, 4.69F, 4.02F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -4.000F, 13.000F, 0.000F, -4.500F, 8.000F, -0.500F, 3.350F, 8.350F, 2.850F, 4.69F, 4.02F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 4.703F, 24.500F, -0.500F, 6.626F, 24.500F, -0.500F, 2.274F, 8.400F, 5.400F, 7.56F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -4.703F, 24.500F, -0.500F, -6.626F, 24.500F, -0.500F, 2.274F, 8.400F, 5.400F, 7.56F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 24.500F, -0.500F, 0.000F, 24.500F, -0.500F, 9.350F, 8.850F, 5.850F, 13.09F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("iron_golem_carcass", new Metric("iron_golem_carcass", py, sy, 1.076F, 1.375F, 0.813F, 0.563F, 0.080F, parts, preps));
    }
    private static void reg11() {
        float py = 23.500F, sy = -14.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 34.000F, 0.000F, 0.000F, 46.500F, 0.000F, 24.350F, 12.850F, 5.350F, 18.00F, 8.00F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 13.000F, 34.000F, 1.000F, 13.000F, 20.000F, 1.000F, 4.350F, 14.350F, 4.350F, 6.09F, 5.22F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -13.000F, 34.000F, 1.000F, -13.000F, 20.000F, 1.000F, 4.350F, 14.350F, 4.350F, 6.09F, 5.22F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 5.900F, 13.000F, 0.000F, 6.000F, 6.500F, 0.000F, 3.350F, 6.850F, 3.350F, 4.69F, 4.02F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -5.900F, 13.000F, 0.000F, -6.000F, 6.500F, 0.000F, 3.350F, 6.850F, 3.350F, 4.69F, 4.02F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 4.703F, 23.500F, 1.500F, 6.626F, 23.500F, 1.500F, 2.274F, 10.400F, 5.400F, 7.56F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -4.703F, 23.500F, 1.500F, -6.626F, 23.500F, 1.500F, 2.274F, 10.400F, 5.400F, 7.56F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 23.500F, 1.500F, 0.000F, 23.500F, 1.500F, 9.350F, 10.850F, 5.850F, 13.09F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("warden_carcass", new Metric("warden_carcass", py, sy, 1.594F, 1.375F, 1.500F, 0.900F, 0.080F, parts, preps));
    }
    private static void reg12() {
        float py = 10.500F, sy = -5.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 20.000F, 0.000F, 0.000F, 24.000F, 0.000F, 3.850F, 3.850F, 3.850F, 5.39F, 4.62F, 0, 0, -1),
                p(1, "arm_left", "stump_arm_l", "part.realisticbutchery.arm_left", 0, py, sy, 5.000F, 18.000F, 1.000F, 6.860F, 13.252F, 1.000F, 3.742F, 5.248F, 0.850F, 5.24F, 4.49F, -1, 0, 0),
                p(2, "arm_right", "stump_arm_r", "part.realisticbutchery.arm_right", 0, py, sy, -5.000F, 18.000F, -1.000F, -6.860F, 13.252F, -1.000F, 3.742F, 5.248F, 0.850F, 5.24F, 4.49F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 6.000F, 0.000F, 0.000F, 6.000F, 0.000F, 6.350F, 6.350F, 6.350F, 8.89F, 7.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("snow_golem_carcass", new Metric("snow_golem_carcass", py, sy, 0.837F, 1.282F, 0.641F, 0.384F, 0.080F, parts, preps));
    }
    private static void reg13() {
        float py = 12.000F, sy = -8.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 22.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 2.000F, 6.000F, -4.000F, 2.000F, 3.000F, -4.000F, 2.350F, 3.350F, 2.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -2.000F, 6.000F, -4.000F, -2.000F, 3.000F, -4.000F, 2.350F, 3.350F, 2.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 2.000F, 6.000F, 4.000F, 2.000F, 3.000F, 4.000F, 2.350F, 3.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -2.000F, 6.000F, 4.000F, -2.000F, 3.000F, 4.000F, 2.350F, 3.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "gunpowder_left", null, "part.realisticbutchery.gunpowder_left", 10, py, sy, 1.953F, 12.000F, 0.000F, 2.751F, 12.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, -1, 0, 0),
                p(6, "gunpowder_right", null, "part.realisticbutchery.gunpowder_right", 20, py, sy, -1.953F, 12.000F, 0.000F, -2.751F, 12.000F, 0.000F, 1.149F, 5.900F, 1.900F, 4.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 12.000F, 0.000F, 0.000F, 12.000F, 0.000F, 4.350F, 6.350F, 2.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("creeper_carcass", new Metric("creeper_carcass", py, sy, 0.531F, 0.500F, 0.375F, 0.250F, 0.125F, parts, preps));
    }
    private static void reg14() {
        float py = 16.500F, sy = -10.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 20.000F, -8.000F, 0.000F, 20.500F, -11.000F, 5.350F, 4.850F, 3.350F, 7.49F, 5.82F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 12.000F, -6.000F, 4.000F, 6.000F, -6.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 12.000F, -6.000F, -4.000F, 6.000F, -6.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.000F, 12.000F, 7.000F, 4.000F, 6.000F, 7.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.000F, 12.000F, 7.000F, -4.000F, 6.000F, 7.000F, 2.350F, 6.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.053F, 16.500F, 1.000F, 4.301F, 16.500F, 1.000F, 1.599F, 5.400F, 8.900F, 12.46F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -3.053F, 16.500F, 1.000F, -4.301F, 16.500F, 1.000F, 1.599F, 5.400F, 8.900F, 12.46F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 16.500F, 1.000F, 0.000F, 16.500F, 1.000F, 6.350F, 5.850F, 9.350F, 13.09F, 7.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "mush_front", "prep.realisticbutchery.mushrooms_front", 88.0F, py, sy, -1.500F, 23.500F, -2.500F, 1.900F, 1.900F, 1.900F, false),
                new PrepZoneSpec(1, "mush_back", "prep.realisticbutchery.mushrooms_back", 88.0F, py, sy, 1.500F, 23.500F, 4.500F, 1.900F, 1.900F, 1.900F, false)
        );
        BY_GEO.put("mooshroom_carcass", new Metric("mooshroom_carcass", py, sy, 0.956F, 0.750F, 0.750F, 0.375F, 0.375F, parts, preps));
    }
    private static void reg15() {
        float py = 13.500F, sy = -8.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 20.000F, -12.000F, 0.000F, 23.780F, -13.496F, 3.350F, 10.327F, 10.417F, 14.58F, 4.02F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 10.000F, -12.000F, 3.000F, 5.510F, -11.900F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 10.000F, -12.000F, -3.000F, 5.510F, -11.900F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.000F, 10.000F, 7.000F, 3.000F, 5.510F, 8.000F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.000F, 10.000F, 7.000F, -3.000F, 5.510F, 8.000F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 2.503F, 16.000F, -1.000F, 3.526F, 16.000F, -1.000F, 1.374F, 4.900F, 10.900F, 15.26F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -2.503F, 16.000F, -1.000F, -3.526F, 16.000F, -1.000F, 1.374F, 4.900F, 10.900F, 15.26F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 16.000F, -1.000F, 0.000F, 16.000F, -1.000F, 5.350F, 5.350F, 11.350F, 15.89F, 6.42F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -5.080F, 17.400F, -8.260F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -5.120F, 16.000F, -3.420F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -2.400F, 21.060F, -0.560F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -5.120F, 15.600F, 2.520F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -5.080F, 17.200F, 6.700F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("horse_carcass", new Metric("horse_carcass", py, sy, 1.358F, 0.631F, 1.282F, 0.316F, 0.966F, parts, preps));
    }
    private static void reg16() {
        float py = 13.500F, sy = -8.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 20.000F, -12.000F, 0.000F, 25.069F, -13.496F, 4.383F, 11.615F, 10.417F, 14.58F, 5.26F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 10.000F, -12.000F, 3.000F, 5.510F, -11.900F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 10.000F, -12.000F, -3.000F, 5.510F, -11.900F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.000F, 10.000F, 7.000F, 3.000F, 5.510F, 8.000F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.000F, 10.000F, 7.000F, -3.000F, 5.510F, 8.000F, 2.350F, 5.850F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 2.503F, 16.000F, -1.000F, 3.526F, 16.000F, -1.000F, 1.374F, 4.900F, 10.900F, 15.26F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -2.503F, 16.000F, -1.000F, -3.526F, 16.000F, -1.000F, 1.374F, 4.900F, 10.900F, 15.26F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 16.000F, -1.000F, 0.000F, 16.000F, -1.000F, 5.350F, 5.350F, 11.350F, 15.89F, 6.42F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -5.080F, 17.400F, -8.260F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -5.120F, 16.000F, -3.420F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -2.400F, 21.060F, -0.560F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -5.120F, 15.600F, 2.520F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -5.080F, 17.200F, 6.700F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("donkey_carcass", new Metric("donkey_carcass", py, sy, 1.358F, 0.631F, 1.282F, 0.316F, 0.966F, parts, preps));
    }
    private static void reg17() {
        float py = 17.000F, sy = -11.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 17.000F, -6.000F, 0.000F, 25.500F, -11.000F, 4.350F, 10.850F, 5.350F, 7.49F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 3.500F, 14.000F, -5.000F, 3.500F, 7.000F, -5.000F, 2.350F, 7.350F, 2.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -3.500F, 14.000F, -5.000F, -3.500F, 7.000F, -5.000F, 2.350F, 7.350F, 2.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 3.500F, 14.000F, 6.000F, 3.500F, 7.000F, 6.000F, 2.350F, 7.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.500F, 14.000F, 6.000F, -3.500F, 7.000F, 6.000F, 2.350F, 7.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.053F, 17.000F, 1.000F, 4.301F, 17.000F, 1.000F, 1.599F, 4.900F, 8.900F, 12.46F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -3.053F, 17.000F, 1.000F, -4.301F, 17.000F, 1.000F, 1.599F, 4.900F, 8.900F, 12.46F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 17.000F, 1.000F, 0.000F, 17.000F, 1.000F, 6.350F, 5.350F, 9.350F, 13.09F, 6.42F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -6.080F, 18.400F, -4.940F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -6.120F, 17.000F, -0.980F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -2.880F, 22.060F, 1.360F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -6.120F, 16.600F, 3.880F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -6.080F, 18.200F, 7.300F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("llama_carcass", new Metric("llama_carcass", py, sy, 1.009F, 0.750F, 0.813F, 0.375F, 0.438F, parts, preps));
    }
    private static void reg18() {
        float py = 26.000F, sy = -18.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 23.000F, -10.000F, 0.000F, 33.000F, -18.500F, 5.350F, 11.350F, 12.850F, 17.99F, 6.42F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.900F, 23.000F, -10.500F, 4.900F, 10.500F, -10.500F, 2.850F, 10.850F, 2.850F, 4.00F, 3.42F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.900F, 23.000F, -10.500F, -4.900F, 10.500F, -10.500F, 2.850F, 10.850F, 2.850F, 4.00F, 3.42F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.900F, 23.000F, 9.500F, 4.900F, 10.500F, 9.500F, 2.850F, 10.850F, 2.850F, 4.00F, 3.42F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.900F, 23.000F, 9.500F, -4.900F, 10.500F, 9.500F, 2.850F, 10.850F, 2.850F, 4.00F, 3.42F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.878F, 26.000F, -0.500F, 5.464F, 26.000F, -0.500F, 1.936F, 5.900F, 13.400F, 18.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -3.878F, 26.000F, -0.500F, -5.464F, 26.000F, -0.500F, 1.936F, 5.900F, 13.400F, 18.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 26.000F, -0.500F, 0.000F, 26.000F, -0.500F, 7.850F, 6.350F, 13.850F, 18.00F, 7.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -7.580F, 27.680F, -9.410F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -7.620F, 26.000F, -3.470F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -3.600F, 32.060F, 0.040F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -7.620F, 25.520F, 3.820F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -7.580F, 27.440F, 8.950F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("camel_carcass", new Metric("camel_carcass", py, sy, 1.567F, 0.938F, 1.375F, 0.469F, 0.906F, parts, preps));
    }
    private static void reg19() {
        float py = 9.500F, sy = -5.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, -1.000F, 10.500F, -7.000F, 0.000F, 11.500F, -8.500F, 3.350F, 4.350F, 3.850F, 5.39F, 4.02F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 0.500F, 8.000F, -4.000F, 1.500F, 4.000F, -4.000F, 1.350F, 4.350F, 1.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -2.500F, 8.000F, -4.000F, -1.500F, 4.000F, -4.000F, 1.350F, 4.350F, 1.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 0.500F, 8.000F, 7.000F, 1.500F, 4.000F, 7.000F, 1.350F, 4.350F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -2.500F, 8.000F, 7.000F, -1.500F, 4.000F, 7.000F, 1.350F, 4.350F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 1.953F, 10.500F, -3.000F, 2.751F, 10.500F, -3.000F, 1.149F, 3.400F, 2.900F, 4.06F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -1.953F, 10.500F, -3.000F, -2.751F, 10.500F, -3.000F, 1.149F, 3.400F, 2.900F, 4.06F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 10.500F, -3.000F, 0.000F, 10.500F, -3.000F, 4.350F, 3.850F, 3.350F, 6.09F, 4.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -4.080F, 11.480F, -4.980F, 1.600F, 2.960F, 1.650F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -4.120F, 10.500F, -3.660F, 1.600F, 2.960F, 1.650F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -1.920F, 14.060F, -2.880F, 2.860F, 1.600F, 1.725F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -4.120F, 10.220F, -2.040F, 1.600F, 2.960F, 1.650F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -4.080F, 11.340F, -0.900F, 1.600F, 2.960F, 1.650F, true)
        );
        BY_GEO.put("wolf_carcass", new Metric("wolf_carcass", py, sy, 0.890F, 0.500F, 0.797F, 0.250F, 0.547F, parts, preps));
    }
    private static void reg20() {
        float py = 7.500F, sy = -4.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, -1.000F, 7.500F, -3.000F, 0.000F, 7.495F, -6.500F, 4.350F, 4.355F, 4.850F, 6.79F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, -1.000F, 6.500F, 0.000F, 2.000F, 3.000F, 0.000F, 1.351F, 3.351F, 1.351F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -5.000F, 6.500F, 0.000F, -2.000F, 3.000F, 0.000F, 1.351F, 3.351F, 1.351F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, -1.000F, 6.500F, 7.000F, 2.000F, 3.000F, 7.000F, 1.351F, 3.351F, 1.351F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -5.000F, 6.500F, 7.000F, -2.000F, 3.000F, 7.000F, 1.351F, 3.351F, 1.351F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 7.500F, 3.499F, 0.000F, 7.500F, 3.499F, 3.350F, 3.350F, 5.850F, 8.19F, 4.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -3.080F, 8.340F, -0.131F, 1.600F, 2.680F, 2.275F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -3.120F, 7.500F, 2.289F, 1.600F, 2.680F, 2.275F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -1.440F, 10.560F, 3.719F, 2.420F, 1.600F, 2.412F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -3.120F, 7.260F, 5.259F, 1.600F, 2.680F, 2.275F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -3.080F, 8.220F, 7.349F, 1.600F, 2.680F, 2.275F, true)
        );
        BY_GEO.put("fox_carcass", new Metric("fox_carcass", py, sy, 0.988F, 0.500F, 0.912F, 0.188F, 0.725F, parts, preps));
    }
    private static void reg21() {
        float py = 3.000F, sy = -1.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 9.000F, -9.000F, 0.000F, 9.500F, -10.000F, 2.850F, 2.850F, 3.350F, 4.69F, 3.42F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 1.200F, 9.900F, -5.000F, 1.200F, 4.900F, -4.000F, 1.350F, 5.350F, 1.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -1.200F, 9.900F, -5.000F, -1.200F, 4.900F, -4.000F, 1.350F, 5.350F, 1.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 1.100F, 6.000F, 5.000F, 1.100F, 3.000F, 7.000F, 1.350F, 3.350F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -1.100F, 6.000F, 5.000F, -1.100F, 3.000F, 7.000F, 1.350F, 3.350F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 7.000F, 1.000F, 0.000F, 7.000F, 1.000F, 2.350F, 3.350F, 8.350F, 11.69F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -2.080F, 7.840F, -4.280F, 1.600F, 2.680F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -2.120F, 7.000F, -0.760F, 1.600F, 2.680F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -0.960F, 10.060F, 1.320F, 1.980F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -2.120F, 6.760F, 3.560F, 1.600F, 2.680F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -2.080F, 7.720F, 6.600F, 1.600F, 2.680F, 2.600F, true)
        );
        BY_GEO.put("cat_carcass", new Metric("cat_carcass", py, sy, 0.876F, 0.313F, 0.874F, 0.180F, 0.749F, parts, preps));
    }
    private static void reg22() {
        float py = 6.000F, sy = -3.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 8.000F, -1.000F, 0.000F, 12.500F, -3.750F, 2.850F, 4.850F, 3.100F, 4.34F, 3.42F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 3.000F, 7.000F, -1.000F, 3.000F, 3.553F, -1.608F, 1.350F, 3.970F, 1.943F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -3.000F, 7.000F, -1.000F, -3.000F, 3.553F, -1.608F, 1.350F, 3.970F, 1.943F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 3.000F, 6.500F, 3.700F, 3.000F, 3.250F, 4.199F, 1.350F, 3.600F, 4.549F, 6.37F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.000F, 6.500F, 3.700F, -3.000F, 3.250F, 4.199F, 1.350F, 3.600F, 4.549F, 6.37F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 6.240F, 3.131F, 0.000F, 6.240F, 3.131F, 3.350F, 4.409F, 5.904F, 8.26F, 4.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -3.080F, 7.377F, -0.535F, 1.600F, 3.100F, 2.289F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -3.120F, 6.240F, 1.909F, 1.600F, 3.100F, 2.289F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -1.440F, 10.360F, 3.353F, 2.420F, 1.600F, 2.427F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -3.120F, 5.916F, 4.908F, 1.600F, 3.100F, 2.289F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -3.080F, 7.214F, 7.018F, 1.600F, 3.100F, 2.289F, true)
        );
        BY_GEO.put("rabbit_carcass", new Metric("rabbit_carcass", py, sy, 0.635F, 0.500F, 0.497F, 0.188F, 0.309F, parts, preps));
    }
    private static void reg23() {
        float py = 5.500F, sy = -1.250F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 5.000F, -7.000F, 0.000F, 4.938F, -7.574F, 3.698F, 4.366F, 2.231F, 5.18F, 4.44F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 2.000F, 3.000F, -4.000F, 2.000F, 1.500F, -4.000F, 1.350F, 1.850F, 1.350F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -2.000F, 3.000F, -4.000F, -2.000F, 1.500F, -4.000F, 1.350F, 1.850F, 1.350F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 2.000F, 3.000F, 4.000F, 2.000F, 1.500F, 4.000F, 1.350F, 1.850F, 1.350F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -2.000F, 3.000F, 4.000F, -2.000F, 1.500F, 4.000F, 1.350F, 1.850F, 1.350F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 6.000F, 0.000F, 0.000F, 6.000F, 0.000F, 4.350F, 4.350F, 6.350F, 8.89F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "shell_front", "prep.realisticbutchery.shell_plate", 88.0F, py, sy, 0.000F, 9.750F, -2.400F, 3.760F, 1.650F, 2.800F, false),
                new PrepZoneSpec(1, "shell_back", "prep.realisticbutchery.shell_plate", 88.0F, py, sy, 0.000F, 9.750F, 2.400F, 3.760F, 1.650F, 2.800F, false)
        );
        BY_GEO.put("armadillo_carcass", new Metric("armadillo_carcass", py, sy, 0.714F, 0.538F, 0.571F, 0.269F, 0.302F, parts, preps));
    }
    private static void reg24() {
        float py = 4.500F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 5.000F, -10.000F, 0.000F, 3.500F, -10.000F, 3.350F, 2.850F, 3.350F, 4.69F, 3.42F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 5.000F, 3.000F, -4.000F, 11.500F, 2.500F, -3.500F, 6.850F, 0.850F, 2.850F, 9.59F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -5.000F, 3.000F, -4.000F, -11.500F, 2.500F, -3.500F, 6.850F, 0.850F, 2.850F, 9.59F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 3.500F, 2.000F, 11.000F, 3.500F, 1.500F, 16.000F, 2.350F, 0.850F, 5.350F, 7.49F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.500F, 2.000F, 11.000F, -3.500F, 1.500F, 16.000F, 2.350F, 0.850F, 5.350F, 7.49F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 4.978F, 4.500F, 3.000F, 7.014F, 4.500F, 3.000F, 2.386F, 4.400F, 9.900F, 13.86F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -4.978F, 4.500F, 3.000F, -7.014F, 4.500F, 3.000F, 2.386F, 4.400F, 9.900F, 13.86F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 4.500F, 3.000F, 0.000F, 4.500F, 3.000F, 9.850F, 4.850F, 10.350F, 14.49F, 5.82F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "shell_front", "prep.realisticbutchery.shell_plate", 88.0F, py, sy, 0.000F, 8.750F, -1.000F, 8.380F, 1.650F, 4.400F, false),
                new PrepZoneSpec(1, "shell_back", "prep.realisticbutchery.shell_plate", 88.0F, py, sy, 0.000F, 8.750F, 7.000F, 8.380F, 1.650F, 4.400F, false)
        );
        BY_GEO.put("turtle_carcass", new Metric("turtle_carcass", py, sy, 1.859F, 1.375F, 1.125F, 0.675F, 0.469F, parts, preps));
    }
    private static void reg25() {
        float py = 2.500F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 4.000F, 3.000F, 0.000F, 5.500F, 0.500F, 3.850F, 2.850F, 4.850F, 6.79F, 3.42F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 3.000F, -2.500F, 4.000F, 1.495F, -3.500F, 4.350F, 1.855F, 4.350F, 6.09F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 3.000F, -2.500F, -4.000F, 1.495F, -3.500F, 4.350F, 1.855F, 4.350F, 6.09F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 3.500F, 3.000F, 4.000F, 5.500F, 1.495F, 4.000F, 4.350F, 1.855F, 4.350F, 6.09F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.500F, 3.000F, 4.000F, -5.500F, 1.495F, 4.000F, 4.350F, 1.855F, 4.350F, 6.09F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 2.500F, 0.500F, 0.000F, 2.500F, 0.500F, 3.850F, 1.850F, 4.850F, 6.79F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("frog_carcass", new Metric("frog_carcass", py, sy, 0.916F, 1.188F, 0.594F, 0.356F, 0.266F, parts, preps));
    }
    private static void reg26() {
        float py = 4.500F, sy = -0.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 4.000F, -4.000F, 0.000F, 6.000F, -6.500F, 7.351F, 4.351F, 2.851F, 10.29F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 3.500F, 3.000F, -3.000F, 4.000F, 0.500F, -3.000F, 1.851F, 2.851F, 0.800F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -3.500F, 3.000F, -3.000F, -4.000F, 0.500F, -3.000F, 1.851F, 2.851F, 0.800F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 3.500F, 3.000F, 4.000F, 4.000F, 0.500F, 4.000F, 1.851F, 2.851F, 0.800F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.500F, 3.000F, 4.000F, -4.000F, 0.500F, 4.000F, 1.851F, 2.851F, 0.800F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 4.500F, 1.000F, 0.000F, 4.500F, 1.000F, 4.350F, 2.850F, 5.350F, 7.49F, 3.42F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("axolotl_carcass", new Metric("axolotl_carcass", py, sy, 1.089F, 0.875F, 0.844F, 0.263F, 0.594F, parts, preps));
    }
    private static void reg27() {
        float py = 13.500F, sy = -6.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 14.000F, -16.000F, 0.000F, 14.000F, -17.000F, 4.850F, 4.350F, 5.350F, 7.49F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 3.500F, 10.000F, -8.000F, 3.500F, 5.000F, -7.000F, 2.350F, 5.350F, 3.350F, 4.69F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -3.500F, 10.000F, -8.000F, -3.500F, 5.000F, -7.000F, 2.350F, 5.350F, 3.350F, 4.69F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.500F, 10.000F, 6.000F, 4.500F, 5.000F, 8.000F, 2.350F, 5.350F, 4.350F, 6.09F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.500F, 10.000F, 6.000F, -4.500F, 5.000F, 8.000F, 2.350F, 5.350F, 4.350F, 6.09F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.603F, 13.500F, 0.000F, 5.076F, 13.500F, 0.000F, 1.824F, 5.400F, 12.900F, 18.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -3.603F, 13.500F, 0.000F, -5.076F, 13.500F, 0.000F, 1.824F, 5.400F, 12.900F, 18.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 13.500F, 0.000F, 0.000F, 13.500F, 0.000F, 7.350F, 5.850F, 13.350F, 18.00F, 7.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -7.080F, 15.040F, -8.580F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -7.120F, 13.500F, -2.860F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -3.360F, 19.060F, 0.520F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -7.120F, 13.060F, 4.160F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -7.080F, 14.820F, 9.100F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("polar_bear_carcass", new Metric("polar_bear_carcass", py, sy, 1.302F, 0.875F, 1.094F, 0.438F, 0.656F, parts, preps));
    }
    private static void reg28() {
        float py = 14.000F, sy = -4.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 12.500F, -17.000F, 0.000F, 14.000F, -17.500F, 8.850F, 6.850F, 5.850F, 12.39F, 8.00F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 5.500F, 9.000F, -9.000F, 5.500F, 4.500F, -9.000F, 3.350F, 4.850F, 3.350F, 4.69F, 4.02F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -5.500F, 9.000F, -9.000F, -5.500F, 4.500F, -9.000F, 3.350F, 4.850F, 3.350F, 4.69F, 4.02F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 5.500F, 9.000F, 9.000F, 5.500F, 4.500F, 9.000F, 3.350F, 4.850F, 3.350F, 4.69F, 4.02F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -5.500F, 9.000F, 9.000F, -5.500F, 4.500F, 9.000F, 3.350F, 4.850F, 3.350F, 4.69F, 4.02F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 4.978F, 14.000F, 0.000F, 7.014F, 14.000F, 0.000F, 2.386F, 6.400F, 12.900F, 18.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -4.978F, 14.000F, 0.000F, -7.014F, 14.000F, 0.000F, 2.386F, 6.400F, 12.900F, 18.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 14.000F, 0.000F, 0.000F, 14.000F, 0.000F, 9.850F, 6.850F, 13.350F, 18.00F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -9.580F, 15.820F, -8.580F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -9.620F, 14.000F, -2.860F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -4.560F, 20.560F, 0.520F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -9.620F, 13.480F, 4.160F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -9.580F, 15.560F, 9.100F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("panda_carcass", new Metric("panda_carcass", py, sy, 1.461F, 1.188F, 1.125F, 0.594F, 0.531F, parts, preps));
    }
    private static void reg29() {
        float py = 11.000F, sy = -5.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 1.000F, 10.000F, 0.000F, 0.500F, 16.000F, -10.130F, 5.850F, 10.350F, 6.085F, 8.52F, 7.02F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 1.000F, 10.000F, -6.000F, 2.500F, 5.000F, -4.500F, 1.850F, 5.350F, 1.850F, 4.00F, 3.00F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -3.000F, 10.000F, -6.000F, -1.500F, 5.000F, -4.500F, 1.850F, 5.350F, 1.850F, 4.00F, 3.00F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 1.000F, 10.000F, 4.000F, 2.500F, 3.000F, 5.500F, 1.850F, 3.350F, 1.850F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -3.000F, 10.000F, 4.000F, -1.500F, 3.000F, 5.500F, 1.850F, 3.350F, 1.850F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.278F, 11.000F, 0.500F, 4.414F, 11.000F, 0.500F, 1.486F, 6.900F, 8.400F, 11.76F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -2.278F, 11.000F, 0.500F, -3.414F, 11.000F, 0.500F, 1.486F, 6.900F, 8.400F, 11.76F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.500F, 11.000F, 0.500F, 0.500F, 11.000F, 0.500F, 5.850F, 7.350F, 8.850F, 12.39F, 7.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -5.080F, 12.960F, -5.110F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -5.120F, 11.000F, -1.370F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -2.140F, 18.060F, 0.840F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -5.120F, 10.440F, 3.220F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -5.080F, 12.680F, 6.450F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("goat_carcass", new Metric("goat_carcass", py, sy, 0.953F, 0.688F, 0.777F, 0.344F, 0.433F, parts, preps));
    }
    private static void reg30() {
        float py = 20.500F, sy = -12.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 22.000F, -12.000F, 0.000F, 14.723F, -18.476F, 11.589F, 9.556F, 9.124F, 16.22F, 8.00F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 14.000F, -8.500F, 4.000F, 7.000F, -8.500F, 3.350F, 7.350F, 3.350F, 4.69F, 4.02F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 14.000F, -8.500F, -4.000F, 7.000F, -8.500F, 3.350F, 7.350F, 3.350F, 4.69F, 4.02F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 5.000F, 11.000F, 10.000F, 5.000F, 5.500F, 10.000F, 2.850F, 5.850F, 2.850F, 4.00F, 3.42F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -5.000F, 11.000F, 10.000F, -5.000F, 5.500F, 10.000F, 2.850F, 5.850F, 2.850F, 4.00F, 3.42F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 4.153F, 17.000F, 0.000F, 5.851F, 17.000F, 0.000F, 2.049F, 6.900F, 12.900F, 18.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -4.153F, 17.000F, 0.000F, -5.851F, 17.000F, 0.000F, 2.049F, 6.900F, 12.900F, 18.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 17.000F, 0.000F, 0.000F, 17.000F, 0.000F, 8.350F, 7.350F, 13.350F, 18.00F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -8.080F, 18.960F, -8.580F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -8.120F, 17.000F, -2.860F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -3.840F, 24.060F, 0.520F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -8.120F, 16.440F, 4.160F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -8.080F, 18.680F, 9.100F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("hoglin_carcass", new Metric("hoglin_carcass", py, sy, 1.666F, 1.375F, 1.258F, 0.500F, 0.758F, parts, preps));
    }
    private static void reg31() {
        float py = 26.000F, sy = -19.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 31.000F, 5.500F, 0.000F, 25.069F, -13.691F, 10.350F, 12.419F, 19.541F, 18.00F, 8.00F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 8.000F, 37.000F, -5.000F, 8.000F, 18.500F, -5.000F, 4.350F, 18.850F, 4.350F, 6.09F, 5.22F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -8.000F, 37.000F, -5.000F, -8.000F, 18.500F, -5.000F, 4.350F, 18.850F, 4.350F, 6.09F, 5.22F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 8.000F, 37.000F, 18.000F, 8.000F, 18.500F, 18.000F, 4.350F, 18.850F, 4.350F, 6.09F, 5.22F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -8.000F, 37.000F, 18.000F, -8.000F, 18.500F, 18.000F, 4.350F, 18.850F, 4.350F, 6.09F, 5.22F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 3.603F, 26.000F, 6.500F, 5.076F, 26.000F, 6.500F, 1.824F, 9.900F, 14.400F, 18.00F, 3.00F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -3.603F, 26.000F, 6.500F, -5.076F, 26.000F, 6.500F, 1.824F, 9.900F, 14.400F, 18.00F, 3.00F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 26.000F, 6.500F, 0.000F, 26.000F, 6.500F, 7.350F, 10.350F, 14.850F, 18.00F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -7.080F, 28.800F, -3.070F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -7.120F, 26.000F, 3.310F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -3.360F, 36.060F, 7.080F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -7.120F, 25.200F, 11.140F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -7.080F, 28.400F, 16.650F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("ravager_carcass", new Metric("ravager_carcass", py, sy, 2.095F, 1.375F, 1.715F, 0.450F, 1.278F, parts, preps));
    }
    private static void reg32() {
        float py = 19.000F, sy = -6.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 12.500F, -19.480F, 0.000F, 10.500F, -29.980F, 7.860F, 9.850F, 10.350F, 14.49F, 8.00F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 7.500F, 9.000F, -15.000F, 7.500F, 5.000F, -15.000F, 3.850F, 5.350F, 4.350F, 6.09F, 4.62F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -7.500F, 9.000F, -15.000F, -7.500F, 5.000F, -15.000F, 3.850F, 5.350F, 4.350F, 6.09F, 4.62F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 7.500F, 9.000F, 15.000F, 7.500F, 5.000F, 7.500F, 3.850F, 5.350F, 11.850F, 16.59F, 4.62F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -7.500F, 9.000F, 15.000F, -7.500F, 5.000F, 7.500F, 3.850F, 5.350F, 11.850F, 16.59F, 4.62F, 1, 0, 1),
                p(5, "ribs_left", null, "part.realisticbutchery.ribs_left", 10, py, sy, 6.628F, 18.500F, 0.000F, 9.339F, 18.500F, 0.000F, 3.061F, 14.400F, 19.900F, 18.00F, 3.67F, -1, 0, 0),
                p(6, "ribs_right", null, "part.realisticbutchery.ribs_right", 20, py, sy, -6.628F, 18.500F, 0.000F, -9.339F, 18.500F, 0.000F, 3.061F, 14.400F, 19.900F, 18.00F, 3.67F, 1, 0, 0),
                p(7, "body", null, "part.realisticbutchery.body", 127, py, sy, 0.000F, 18.500F, 0.000F, 0.000F, 18.500F, 0.000F, 12.850F, 14.850F, 20.350F, 18.00F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "hide_neck", "prep.realisticbutchery.hide_neck", 88.0F, py, sy, -12.580F, 22.560F, -13.200F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(1, "hide_shoulder", "prep.realisticbutchery.hide_shoulder", 88.0F, py, sy, -12.620F, 18.500F, -4.400F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(2, "hide_back", "prep.realisticbutchery.hide_back", 88.0F, py, sy, -6.000F, 33.060F, 0.800F, 3.200F, 1.600F, 2.770F, true),
                new PrepZoneSpec(3, "hide_flank", "prep.realisticbutchery.hide_flank", 88.0F, py, sy, -12.620F, 17.340F, 6.400F, 1.600F, 3.100F, 2.600F, true),
                new PrepZoneSpec(4, "hide_rump", "prep.realisticbutchery.hide_rump", 88.0F, py, sy, -12.580F, 21.980F, 14.000F, 1.600F, 3.100F, 2.600F, true)
        );
        BY_GEO.put("sniffer_carcass", new Metric("sniffer_carcass", py, sy, 2.297F, 1.375F, 1.890F, 0.813F, 1.077F, parts, preps));
    }
    private static void reg33() {
        float py = 18.500F, sy = -2.750F;
        List<PartSpec> parts = List.of(
                p(0, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 4.000F, 16.000F, 0.000F, 4.000F, 8.000F, 0.000F, 2.350F, 8.350F, 2.350F, 4.00F, 3.00F, -1, 0, 1),
                p(1, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -4.000F, 16.000F, 0.000F, -4.000F, 8.000F, 0.000F, 2.350F, 8.350F, 2.350F, 4.00F, 3.00F, 1, 0, 1),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 22.000F, 0.000F, 0.000F, 22.000F, 0.000F, 8.350F, 7.350F, 8.350F, 11.69F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("strider_carcass", new Metric("strider_carcass", py, sy, 1.260F, 1.375F, 0.982F, 0.982F, 0.080F, parts, preps));
    }
    private static void reg34() {
        float py = 9.000F, sy = -6.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 9.000F, -3.000F, 0.000F, 9.000F, -7.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 0, -1),
                p(1, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 4.000F, 9.000F, 0.000F, 9.372F, 5.500F, -5.504F, 7.429F, 5.557F, 7.160F, 10.40F, 6.67F, -1, 0, -1),
                p(2, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -4.000F, 9.000F, -1.000F, -9.372F, 5.500F, -5.504F, 7.429F, 5.557F, 7.160F, 10.40F, 6.67F, 1, 0, -1),
                p(3, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 4.000F, 9.000F, 2.000F, 9.372F, 5.500F, 6.504F, 7.429F, 5.557F, 7.160F, 10.40F, 6.67F, -1, 0, 1),
                p(4, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -4.000F, 9.000F, 2.000F, -9.372F, 5.500F, 6.504F, 7.429F, 5.557F, 7.160F, 10.40F, 6.67F, 1, 0, 1),
                p(5, "abdomen", "stump_abdomen", "part.realisticbutchery.abdomen", 24, py, sy, 0.000F, 9.000F, 9.000F, 0.000F, 9.000F, 9.000F, 5.350F, 4.350F, 6.350F, 8.89F, 5.22F, 0, 0, 1),
                p(6, "body", null, "part.realisticbutchery.body", 63, py, sy, 0.000F, 9.000F, 0.000F, 0.000F, 9.000F, 0.000F, 3.350F, 3.350F, 3.350F, 4.69F, 4.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("spider_carcass", new Metric("spider_carcass", py, sy, 1.600F, 1.375F, 1.028F, 0.617F, 0.666F, parts, preps));
    }
    private static void reg35() {
        float py = 4.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 3.000F, -1.500F, 0.000F, 1.500F, -2.500F, 2.350F, 1.850F, 2.350F, 4.00F, 3.00F, 0, 0, -1),
                p(1, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 4.000F, 7.000F, 0.000F, 2.000F, 9.000F, 3.350F, 2.350F, 3.850F, 5.39F, 3.00F, 0, 0, 1),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 4.000F, 1.000F, 0.000F, 4.000F, 1.000F, 5.350F, 4.350F, 1.850F, 7.49F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("silverfish_carcass", new Metric("silverfish_carcass", py, sy, 0.717F, 0.625F, 0.531F, 0.313F, 0.219F, parts, preps));
    }
    private static void reg36() {
        float py = 2.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 3.000F, -3.500F, 0.000F, 1.500F, -3.500F, 2.350F, 1.850F, 1.350F, 4.00F, 3.00F, 0, 0, -1),
                p(1, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 3.000F, 3.000F, 0.000F, 1.500F, 3.500F, 1.850F, 1.850F, 1.350F, 4.00F, 3.00F, 0, 0, 1),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 2.000F, 0.000F, 0.000F, 2.000F, 0.000F, 3.350F, 2.350F, 2.850F, 4.69F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("endermite_carcass", new Metric("endermite_carcass", py, sy, 0.398F, 0.375F, 0.281F, 0.188F, 0.094F, parts, preps));
    }
    private static void reg37() {
        float py = 3.500F, sy = -2.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 8.310F, -2.760F, 0.000F, 10.635F, -3.185F, 1.350F, 4.175F, 2.925F, 4.09F, 3.00F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 1.500F, 7.060F, -2.760F, 1.500F, 4.560F, -2.760F, 0.850F, 2.850F, 1.850F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -1.500F, 7.060F, -2.760F, -1.500F, 4.560F, -2.760F, 0.850F, 2.850F, 1.850F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "leg_left", "stump_leg_l", "part.realisticbutchery.leg_left", 0, py, sy, 1.000F, 2.000F, -1.050F, 1.000F, 1.000F, -1.050F, 0.850F, 1.350F, 0.850F, 4.00F, 3.00F, -1, 0, 1),
                p(4, "leg_right", "stump_leg_r", "part.realisticbutchery.leg_right", 0, py, sy, -1.000F, 2.000F, -1.050F, -1.000F, 1.000F, -1.050F, 0.850F, 1.350F, 0.850F, 4.00F, 3.00F, 1, 0, 1),
                p(5, "body", null, "part.realisticbutchery.body", 31, py, sy, 0.000F, 4.500F, -3.000F, 0.000F, 4.500F, -3.000F, 1.850F, 3.350F, 1.850F, 4.00F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "tuft_neck", "prep.realisticbutchery.tuft_neck", 88.0F, py, sy, 0.000F, 6.660F, -3.900F, 1.600F, 1.400F, 1.600F, false),
                new PrepZoneSpec(1, "tuft_wing_l", "prep.realisticbutchery.tuft_wing_l", 88.0F, py, sy, 1.425F, 5.940F, -3.000F, 1.600F, 1.400F, 1.600F, false),
                new PrepZoneSpec(2, "tuft_wing_r", "prep.realisticbutchery.tuft_wing_r", 88.0F, py, sy, -1.425F, 5.940F, -3.000F, 1.600F, 1.400F, 1.600F, false),
                new PrepZoneSpec(3, "tuft_back", "prep.realisticbutchery.tuft_back", 88.0F, py, sy, 0.000F, 6.660F, -2.100F, 1.600F, 1.400F, 1.600F, false)
        );
        BY_GEO.put("parrot_carcass", new Metric("parrot_carcass", py, sy, 0.320F, 0.260F, 0.216F, 0.180F, 0.122F, parts, preps));
    }
    private static void reg38() {
        float py = 4.500F, sy = -1.000F;
        List<PartSpec> parts = List.of(
                p(0, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 1.500F, 9.000F, -3.000F, 6.623F, 9.000F, -1.267F, 5.474F, 0.800F, 4.414F, 7.66F, 3.00F, -1, 0, 0),
                p(1, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -1.500F, 9.000F, -3.000F, -6.623F, 9.000F, -1.267F, 5.474F, 0.800F, 4.414F, 7.66F, 3.00F, 1, 0, 0),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 5.500F, 0.000F, 0.000F, 5.500F, 0.000F, 3.850F, 3.850F, 5.350F, 7.49F, 4.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("bee_carcass", new Metric("bee_carcass", py, sy, 1.023F, 1.375F, 0.734F, 0.441F, 0.250F, parts, preps));
    }
    private static void reg39() {
        float py = 3.500F, sy = -2.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 7.000F, 0.000F, 0.000F, 10.000F, 0.000F, 4.350F, 3.350F, 1.350F, 6.09F, 4.02F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 1.500F, 7.000F, 0.000F, 5.500F, 5.000F, 0.000F, 4.350F, 4.350F, 0.800F, 6.09F, 5.22F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -1.500F, 7.000F, 0.000F, -5.500F, 5.000F, 0.000F, 4.350F, 4.350F, 0.800F, 6.09F, 5.22F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 4.500F, 0.000F, 0.000F, 4.500F, 0.000F, 1.850F, 2.850F, 1.350F, 4.00F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("bat_carcass", new Metric("bat_carcass", py, sy, 0.558F, 1.188F, 0.594F, 0.356F, 0.080F, parts, preps));
    }
    private static void reg40() {
        float py = 2.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 4.490F, 0.000F, 0.000F, 6.990F, 0.000F, 2.850F, 2.850F, 2.850F, 4.00F, 3.42F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 0.500F, 4.500F, 0.600F, 0.500F, 1.000F, 4.600F, 0.800F, 2.850F, 4.350F, 6.09F, 3.00F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -0.500F, 4.500F, 0.600F, -0.500F, 1.000F, 4.600F, 0.800F, 2.850F, 4.350F, 6.09F, 3.00F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 2.000F, 0.000F, 0.000F, 2.000F, 0.000F, 1.850F, 2.850F, 1.350F, 4.00F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("allay_carcass", new Metric("allay_carcass", py, sy, 0.428F, 0.313F, 0.347F, 0.180F, 0.191F, parts, preps));
    }
    private static void reg41() {
        float py = 3.500F, sy = -0.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 6.500F, 0.000F, 0.000F, 9.000F, 0.000F, 2.850F, 2.850F, 2.850F, 4.00F, 3.42F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 0.500F, 5.500F, 1.000F, 0.500F, 3.000F, 5.000F, 0.800F, 2.850F, 4.350F, 6.09F, 3.00F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -0.500F, 5.500F, 1.000F, -0.500F, 3.000F, 5.000F, 0.800F, 2.850F, 4.350F, 6.09F, 3.00F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 3.500F, 0.000F, 0.000F, 3.500F, 0.000F, 1.850F, 3.350F, 1.350F, 4.00F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("vex_carcass", new Metric("vex_carcass", py, sy, 0.460F, 0.362F, 0.359F, 0.181F, 0.178F, parts, preps));
    }
    private static void reg42() {
        float py = 25.000F, sy = -22.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 23.000F, -7.000F, -0.500F, 22.993F, -9.550F, 3.850F, 2.317F, 3.098F, 5.39F, 3.00F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 2.000F, 26.000F, -8.000F, 11.256F, 23.919F, -3.500F, 9.805F, 2.431F, 4.850F, 13.73F, 3.00F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -3.000F, 26.000F, -8.000F, -12.256F, 23.919F, -3.500F, 9.805F, 2.431F, 4.850F, 13.73F, 3.00F, 1, 0, 0),
                p(3, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 26.000F, 1.000F, -0.500F, 25.000F, 7.000F, 1.850F, 1.350F, 6.350F, 8.89F, 3.00F, 0, 0, 1),
                p(4, "body", null, "part.realisticbutchery.body", 15, py, sy, -0.500F, 24.847F, -3.433F, -0.500F, 24.847F, -3.433F, 2.850F, 2.292F, 4.977F, 6.97F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("phantom_carcass", new Metric("phantom_carcass", py, sy, 1.799F, 1.375F, 1.326F, 0.795F, 0.634F, parts, preps));
    }
    private static void reg43() {
        float py = 10.500F, sy = -0.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 18.000F, 0.000F, 0.000F, 18.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 0, -1),
                p(1, "rods_left", null, "part.realisticbutchery.rods_left", 0, py, sy, 9.000F, 20.000F, 0.000F, 5.748F, 9.500F, 4.787F, 5.602F, 10.850F, 5.137F, 7.84F, 6.72F, -1, 0, 0),
                p(2, "rods_right", null, "part.realisticbutchery.rods_right", 0, py, sy, -3.745F, 20.000F, 8.184F, -4.200F, 9.500F, 2.991F, 5.060F, 10.850F, 7.543F, 10.56F, 6.07F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 1.045F, 10.500F, 2.991F, 1.045F, 10.500F, 2.991F, 10.305F, 11.850F, 7.543F, 14.43F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("blaze_carcass", new Metric("blaze_carcass", py, sy, 0.911F, 1.244F, 0.622F, 0.622F, 0.080F, parts, preps));
    }
    private static void reg44() {
        float py = 19.000F, sy = -13.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 20.000F, 0.000F, 0.000F, 24.000F, -0.100F, 5.350F, 4.350F, 4.450F, 7.49F, 5.22F, 0, 0, -1),
                p(1, "rods_left", null, "part.realisticbutchery.rods_left", 0, py, sy, 0.000F, 16.000F, 0.000F, 2.249F, 14.539F, -1.010F, 3.599F, 4.428F, 5.112F, 7.16F, 4.32F, -1, 0, 0),
                p(2, "rods_right", null, "part.realisticbutchery.rods_right", 0, py, sy, 0.000F, 16.000F, 0.000F, -2.873F, 14.539F, 1.659F, 2.976F, 4.428F, 2.443F, 4.17F, 3.57F, 1, 0, 0),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, -0.000F, 19.230F, -0.886F, -0.000F, 19.230F, -0.886F, 5.848F, 9.120F, 5.236F, 8.19F, 7.02F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("breeze_carcass", new Metric("breeze_carcass", py, sy, 0.552F, 0.687F, 0.344F, 0.344F, 0.080F, parts, preps));
    }
    private static void reg45() {
        float py = 6.500F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "tentacles_left", "stump_tent_l", "part.realisticbutchery.tentacles_left", 0, py, sy, -3.750F, -0.600F, -5.000F, -2.500F, -7.100F, 0.000F, 5.100F, 6.850F, 6.350F, 8.89F, 6.12F, -1, 0, 0),
                p(1, "tentacles_right", "stump_tent_r", "part.realisticbutchery.tentacles_right", 0, py, sy, 6.250F, -0.600F, 5.000F, 3.750F, -6.600F, 0.000F, 3.850F, 6.350F, 6.350F, 8.89F, 4.62F, 1, 0, 0),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 6.400F, 0.000F, 0.000F, 6.400F, 0.000F, 8.350F, 8.350F, 8.350F, 11.69F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("ghast_carcass", new Metric("ghast_carcass", py, sy, 0.850F, 1.000F, 0.500F, 0.500F, 0.080F, parts, preps));
    }
    private static void reg46() {
        float py = 13.500F, sy = -3.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 24.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 0, -1),
                p(1, "head_left", "stump_head_l", "part.realisticbutchery.head_left", 0, py, sy, 10.000F, 20.000F, 0.000F, 9.000F, 21.000F, -1.000F, 3.350F, 3.350F, 3.350F, 4.69F, 4.02F, -1, 0, -1),
                p(2, "head_right", "stump_head_r", "part.realisticbutchery.head_right", 0, py, sy, -8.000F, 20.000F, 0.000F, -9.000F, 21.000F, -1.000F, 3.350F, 3.350F, 3.350F, 4.69F, 4.02F, 1, 0, -1),
                p(3, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, -2.000F, 7.308F, 1.527F, -0.500F, 6.398F, 4.756F, 1.850F, 3.478F, 3.578F, 5.01F, 3.00F, 0, 0, 1),
                p(4, "body", null, "part.realisticbutchery.body", 15, py, sy, -0.500F, 12.508F, 1.983F, -0.500F, 12.508F, 1.983F, 5.850F, 5.550F, 2.833F, 8.19F, 6.66F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("wither_carcass", new Metric("wither_carcass", py, sy, 0.956F, 1.375F, 0.750F, 0.625F, 0.080F, parts, preps));
    }
    private static void reg47() {
        float py = 2.500F, sy = -1.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 2.000F, 0.000F, 0.000F, 2.000F, -2.000F, 1.350F, 2.350F, 2.350F, 4.00F, 3.00F, 0, 0, -1),
                p(1, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 1.000F, 1.000F, 0.000F, 1.707F, 0.293F, 0.000F, 1.057F, 1.057F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -1.000F, 1.000F, 0.000F, -1.707F, 0.293F, 0.000F, 1.057F, 1.057F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 2.000F, 7.000F, 0.000F, 2.000F, 9.000F, 0.800F, 2.350F, 2.350F, 4.00F, 3.00F, 0, 0, 1),
                p(4, "body", null, "part.realisticbutchery.body", 15, py, sy, 0.000F, 2.000F, 3.500F, 0.000F, 2.000F, 3.500F, 1.350F, 2.350F, 3.850F, 5.39F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("cod_carcass", new Metric("cod_carcass", py, sy, 0.527F, 0.302F, 0.469F, 0.180F, 0.406F, parts, preps));
    }
    private static void reg48() {
        float py = 3.500F, sy = -2.000F;
        List<PartSpec> parts = List.of(
                p(0, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 1.000F, 1.500F, 0.000F, 1.707F, 1.500F, 0.707F, 1.057F, 1.350F, 1.057F, 4.00F, 3.00F, -1, 0, 0),
                p(1, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -1.000F, 1.500F, 0.000F, -1.707F, 1.500F, 0.707F, 1.057F, 1.350F, 1.057F, 4.00F, 3.00F, 1, 0, 0),
                p(2, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 2.000F, 3.000F, 0.000F, 2.000F, 6.000F, 0.800F, 1.850F, 3.350F, 4.69F, 3.00F, 0, 0, 1),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 2.000F, 0.000F, 0.000F, 2.000F, 0.000F, 1.350F, 1.850F, 3.350F, 4.69F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("tropical_fish_a_carcass", new Metric("tropical_fish_a_carcass", py, sy, 0.447F, 0.302F, 0.375F, 0.180F, 0.313F, parts, preps));
    }
    private static void reg49() {
        float py = 5.000F, sy = -3.500F;
        List<PartSpec> parts = List.of(
                p(0, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 1.000F, 4.000F, 0.000F, 1.707F, 3.000F, 0.707F, 1.057F, 1.350F, 1.057F, 4.00F, 3.00F, -1, 0, 0),
                p(1, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -1.000F, 4.000F, 0.000F, -1.707F, 3.000F, 0.707F, 1.057F, 1.350F, 1.057F, 4.00F, 3.00F, 1, 0, 0),
                p(2, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 5.000F, 3.000F, 0.000F, 5.000F, 5.500F, 0.800F, 3.350F, 2.850F, 4.00F, 3.00F, 0, 0, 1),
                p(3, "body", null, "part.realisticbutchery.body", 7, py, sy, 0.000F, 5.000F, 0.000F, 0.000F, 5.000F, 0.000F, 1.350F, 3.350F, 3.350F, 4.69F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("tropical_fish_b_carcass", new Metric("tropical_fish_b_carcass", py, sy, 0.420F, 0.302F, 0.344F, 0.180F, 0.281F, parts, preps));
    }
    private static void reg50() {
        float py = 5.000F, sy = -3.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 4.000F, 0.000F, 0.000F, 4.000F, -1.500F, 1.350F, 2.350F, 1.850F, 4.00F, 3.00F, 0, 0, -1),
                p(1, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 1.500F, 2.500F, 0.000F, 2.207F, 1.793F, 1.000F, 1.057F, 1.057F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(2, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -1.500F, 2.500F, 0.000F, -2.207F, 1.793F, 1.000F, 1.057F, 1.057F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(3, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 4.000F, 8.000F, 0.000F, 5.000F, 14.500F, 1.850F, 3.850F, 7.850F, 10.99F, 3.00F, 0, 0, 1),
                p(4, "body", null, "part.realisticbutchery.body", 15, py, sy, 0.000F, 4.000F, 4.000F, 0.000F, 4.000F, 4.000F, 1.850F, 2.850F, 4.350F, 6.09F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("salmon_carcass", new Metric("salmon_carcass", py, sy, 0.819F, 0.364F, 0.781F, 0.180F, 0.688F, parts, preps));
    }
    private static void reg51() {
        float py = 6.000F, sy = -1.250F;
        List<PartSpec> parts = List.of(
                p(0, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 4.000F, 9.000F, -2.000F, 5.000F, 8.500F, -2.000F, 1.350F, 0.850F, 1.350F, 4.00F, 3.00F, -1, 0, 0),
                p(1, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -4.000F, 9.000F, -2.000F, -5.000F, 8.500F, -2.000F, 1.350F, 0.850F, 1.350F, 4.00F, 3.00F, 1, 0, 0),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 6.000F, 0.000F, 0.000F, 6.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("pufferfish_carcass", new Metric("pufferfish_carcass", py, sy, 0.569F, 0.750F, 0.375F, 0.294F, 0.080F, parts, preps));
    }
    private static void reg52() {
        float py = 2.000F, sy = -0.500F;
        List<PartSpec> parts = List.of(
                p(0, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 2.000F, 0.000F, 0.000F, 2.000F, 3.500F, 0.800F, 1.350F, 3.850F, 5.39F, 3.00F, 0, 0, 1),
                p(1, "body", null, "part.realisticbutchery.body", 1, py, sy, 0.000F, 2.000F, -1.500F, 0.000F, 2.000F, -1.500F, 1.850F, 1.350F, 1.850F, 4.00F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("tadpole_carcass", new Metric("tadpole_carcass", py, sy, 0.345F, 0.260F, 0.313F, 0.180F, 0.219F, parts, preps));
    }
    private static void reg53() {
        float py = 7.500F, sy = -3.500F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, 6.000F, -8.000F, 0.000F, 5.500F, -10.000F, 4.350F, 3.850F, 5.350F, 7.49F, 4.62F, 0, 0, -1),
                p(1, "fin_left", "stump_fin_l", "part.realisticbutchery.fin_left", 0, py, sy, 2.000F, 4.000F, -1.000F, 5.491F, 1.984F, -0.982F, 4.091F, 2.799F, 3.832F, 5.73F, 3.36F, -1, 0, 0),
                p(2, "fin_right", "stump_fin_r", "part.realisticbutchery.fin_right", 0, py, sy, -2.000F, 4.000F, -1.000F, -5.491F, 1.984F, -0.982F, 4.091F, 2.799F, 3.832F, 5.73F, 3.36F, 1, 0, 0),
                p(3, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 4.500F, 6.000F, 0.000F, 3.925F, 13.354F, 5.350F, 3.411F, 7.966F, 11.15F, 4.09F, 0, 0, 1),
                p(4, "body", null, "part.realisticbutchery.body", 15, py, sy, 0.000F, 5.500F, 1.500F, 0.000F, 5.500F, 1.500F, 4.350F, 3.850F, 6.850F, 9.59F, 4.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("dolphin_carcass", new Metric("dolphin_carcass", py, sy, 1.446F, 1.154F, 1.124F, 0.346F, 0.874F, parts, preps));
    }
    private static void reg54() {
        float py = 8.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, 24.000F, 0.000F, 0.000F, 8.000F, 19.500F, 2.350F, 4.850F, 12.850F, 17.99F, 3.00F, 0, 0, 1),
                p(1, "body", null, "part.realisticbutchery.body", 1, py, sy, 0.000F, 8.000F, 0.000F, 0.000F, 8.000F, 0.000F, 8.350F, 8.350F, 8.350F, 11.69F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("guardian_carcass", new Metric("guardian_carcass", py, sy, 1.802F, 1.375F, 1.373F, 0.747F, 0.626F, parts, preps));
    }
    private static void reg55() {
        float py = 16.000F, sy = -10.000F;
        List<PartSpec> parts = List.of(
                p(0, "tentacles_left", "stump_tent_l", "part.realisticbutchery.tentacles_left", 0, py, sy, 5.000F, 9.000F, 0.000F, 0.525F, 0.000F, 2.500F, 5.825F, 9.350F, 3.850F, 8.15F, 6.99F, -1, 0, 0),
                p(1, "tentacles_right", "stump_tent_r", "part.realisticbutchery.tentacles_right", 0, py, sy, 0.000F, 9.000F, -5.000F, -0.525F, 0.000F, -2.500F, 5.825F, 9.350F, 3.850F, 8.16F, 6.99F, 1, 0, 0),
                p(2, "body", null, "part.realisticbutchery.body", 3, py, sy, 0.000F, 16.000F, 0.000F, 0.000F, 16.000F, 0.000F, 6.350F, 8.350F, 6.350F, 8.89F, 7.62F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("squid_carcass", new Metric("squid_carcass", py, sy, 0.640F, 0.752F, 0.376F, 0.376F, 0.080F, parts, preps));
    }
    private static void reg56() {
        float py = 4.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "body", null, "part.realisticbutchery.body", 0, py, sy, 0.000F, 4.000F, 0.000F, 0.000F, 4.000F, 0.000F, 4.350F, 4.350F, 4.350F, 6.09F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("slime_carcass", new Metric("slime_carcass", py, sy, 0.425F, 0.500F, 0.250F, 0.250F, 0.080F, parts, preps));
    }
    private static void reg57() {
        float py = 4.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "body", null, "part.realisticbutchery.body", 0, py, sy, 0.000F, 7.500F, 0.000F, 0.000F, 7.500F, 0.000F, 4.350F, 0.850F, 4.350F, 6.09F, 3.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("magma_cube_carcass", new Metric("magma_cube_carcass", py, sy, 0.425F, 0.500F, 0.250F, 0.250F, 0.080F, parts, preps));
    }
    private static void reg58() {
        float py = 4.000F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.core", 0, py, sy, 0.000F, 12.000F, 0.000F, 0.000F, 9.000F, 0.000F, 3.350F, 3.350F, 3.350F, 4.69F, 4.02F, 0, 0, -1),
                p(1, "body", null, "part.realisticbutchery.body", 1, py, sy, 0.000F, 4.000F, 0.000F, 0.000F, 4.000F, 0.000F, 8.350F, 4.350F, 8.350F, 11.69F, 5.22F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of(
                new PrepZoneSpec(0, "shell_front", "prep.realisticbutchery.shell_plate", 88.0F, py, sy, 0.000F, 10.000F, 0.000F, 8.400F, 6.400F, 8.400F, false)
        );
        BY_GEO.put("shulker_carcass", new Metric("shulker_carcass", py, sy, 0.850F, 1.000F, 0.500F, 0.500F, 0.080F, parts, preps));
    }
    private static void reg59() {
        float py = 1.500F, sy = 0.000F;
        List<PartSpec> parts = List.of(
                p(0, "head", "stump_head", "part.realisticbutchery.head", 0, py, sy, 0.000F, -42.000F, -66.000F, 0.000F, -40.000F, -75.000F, 8.350F, 10.350F, 15.350F, 18.00F, 8.00F, 0, 0, -1),
                p(1, "wing_left", "stump_wing_l", "part.realisticbutchery.wing_left", 0, py, sy, 12.000F, -33.000F, 2.000F, 67.569F, -36.352F, 29.000F, 56.398F, 7.673F, 31.350F, 18.00F, 8.00F, -1, 0, 0),
                p(2, "wing_right", "stump_wing_r", "part.realisticbutchery.wing_right", 0, py, sy, -12.000F, -33.000F, 2.000F, -67.569F, -36.352F, 29.000F, 56.398F, 7.673F, 31.350F, 18.00F, 8.00F, 1, 0, 0),
                p(3, "leg_front_left", "stump_leg_fl", "part.realisticbutchery.leg_front_left", 0, py, sy, 12.000F, -48.000F, 2.000F, 12.000F, -66.100F, 17.078F, 4.350F, 23.829F, 20.807F, 18.00F, 5.22F, -1, 0, -1),
                p(4, "leg_front_right", "stump_leg_fr", "part.realisticbutchery.leg_front_right", 0, py, sy, -12.000F, -48.000F, 2.000F, -12.000F, -66.100F, 17.078F, 4.350F, 23.829F, 20.807F, 18.00F, 5.22F, 1, 0, -1),
                p(5, "leg_back_left", "stump_leg_bl", "part.realisticbutchery.leg_back_left", 0, py, sy, 16.000F, -44.000F, 42.000F, 16.000F, -72.561F, 63.330F, 9.350F, 37.804F, 29.368F, 18.00F, 8.00F, -1, 0, 1),
                p(6, "leg_back_right", "stump_leg_br", "part.realisticbutchery.leg_back_right", 0, py, sy, -16.000F, -44.000F, 42.000F, -16.000F, -72.561F, 63.330F, 9.350F, 37.804F, 29.368F, 18.00F, 8.00F, 1, 0, 1),
                p(7, "tail", "stump_tail", "part.realisticbutchery.tail", 0, py, sy, 0.000F, -42.000F, 56.000F, 0.000F, -40.000F, 116.000F, 5.350F, 7.350F, 60.350F, 18.00F, 6.42F, 0, 0, 1),
                p(8, "ribs_left", null, "part.realisticbutchery.ribs_left", 42, py, sy, 6.353F, -41.000F, 24.000F, 8.951F, -41.000F, 24.000F, 2.949F, 14.900F, 31.900F, 18.00F, 3.54F, -1, 0, 0),
                p(9, "ribs_right", null, "part.realisticbutchery.ribs_right", 84, py, sy, -6.353F, -41.000F, 24.000F, -8.951F, -41.000F, 24.000F, 2.949F, 14.900F, 31.900F, 18.00F, 3.54F, 1, 0, 0),
                p(10, "body", null, "part.realisticbutchery.body", 1023, py, sy, 0.000F, -41.000F, 24.000F, 0.000F, -41.000F, 24.000F, 12.350F, 15.350F, 32.350F, 18.00F, 8.00F, 0, 1, 0)
        );
        List<PrepZoneSpec> preps = List.of();
        BY_GEO.put("ender_dragon_carcass", new Metric("ender_dragon_carcass", py, sy, 3.500F, 1.375F, 2.500F, 2.200F, 2.200F, parts, preps));
    }
}
