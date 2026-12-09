package com.realisticbutchery.butchery;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Registry of 30 distinct, snappy Minecraft-aesthetic death choreographies (mirrored natively
 * for left and right fall directions = 60 directional animations), with per-choreography
 * timing curves, velocity modifiers, contextual kill weighting, and a 6-slot anti-repeat bag.
 */
public enum DeathChoreography {
    CLASSIC_HOP(0, "death_01_classic_hop", 24, 11, 15, 16, 24, new int[]{3}, 1.00F, 1.05F, Category.CLASSIC, 0),
    CRISP_SIDEFLOP(1, "death_02_crisp_sideflop", 22, 9, 13, 15, 22, new int[]{3}, 0.85F, 0.85F, Category.CLASSIC, 2),
    SPRING_POP(2, "death_03_spring_pop", 25, 12, 16, 18, 25, new int[]{3}, 0.95F, 1.25F, Category.CLASSIC, 8),
    HEAVY_THUMP(3, "death_04_heavy_thump", 20, 8, 12, 13, 20, new int[]{3}, 0.60F, 0.50F, Category.CLASSIC, 5),
    WHIPLASH_SNAP(4, "death_05_whiplash_snap", 23, 10, 14, 16, 23, new int[]{3}, 1.05F, 0.95F, Category.CLASSIC, 3),
    KICK_SETTLE(5, "death_06_kick_settle", 28, 10, 14, 15, 28, new int[]{3, 21}, 0.90F, 0.90F, Category.CLASSIC, 10),

    STUMBLE_DROP(6, "death_07_stumble_drop", 30, 16, 20, 22, 30, new int[]{3, 8}, 1.20F, 0.25F, Category.STUMBLE, 14),
    KNEEL_FAINT(7, "death_08_kneel_faint", 30, 18, 22, 24, 30, new int[]{4}, 0.55F, 0.20F, Category.STUMBLE, 16),
    DRAMATIC_TIMBER(8, "death_09_dramatic_timber", 32, 20, 25, 26, 32, new int[]{5}, 0.45F, 0.15F, Category.STUMBLE, 15),
    WOBBLE_TOPPLE(9, "death_10_wobble_topple", 32, 19, 24, 26, 32, new int[]{4, 10}, 0.65F, 0.25F, Category.STUMBLE, 4),
    SIT_AND_TIP(10, "death_11_sit_and_tip", 28, 16, 20, 22, 28, new int[]{5}, 0.50F, 0.20F, Category.STUMBLE, 13),
    LIMP_CRUMPLE(11, "death_12_limp_crumple", 24, 12, 16, 18, 24, new int[]{3}, 0.40F, 0.18F, Category.STUMBLE, 1),

    HEADSHOT_WHIP(12, "death_13_headshot_whip", 26, 13, 17, 19, 26, new int[]{3}, 0.95F, 0.85F, Category.RECOIL, 11),
    GUT_PUNCH_CURL(13, "death_14_gut_punch_curl", 26, 14, 18, 20, 26, new int[]{4}, 0.80F, 0.70F, Category.RECOIL, 1),
    REAR_BUCK(14, "death_15_rear_buck", 27, 14, 18, 20, 27, new int[]{3}, 1.05F, 1.05F, Category.RECOIL, 9),
    CHEST_STAGGER(15, "death_16_chest_stagger", 28, 16, 20, 22, 28, new int[]{4, 9}, 1.15F, 0.35F, Category.RECOIL, 18),
    JAW_DROP_SLUMP(16, "death_17_jaw_drop_slump", 26, 14, 18, 19, 26, new int[]{4}, 0.60F, 0.35F, Category.RECOIL, 7),
    FLINCH_DROP(17, "death_18_flinch_drop", 24, 12, 16, 18, 24, new int[]{3}, 0.75F, 0.65F, Category.RECOIL, 6),

    BARREL_ROLL(18, "death_19_barrel_roll", 28, 14, 19, 21, 28, new int[]{4}, 1.30F, 1.25F, Category.TUMBLE, 19),
    HELICOPTER_SPIN(19, "death_20_helicopter_spin", 27, 13, 18, 20, 27, new int[]{3}, 1.15F, 1.20F, Category.TUMBLE, 2),
    NOSE_DIVE_ROLL(20, "death_21_nose_dive_roll", 28, 15, 20, 21, 28, new int[]{9}, 1.25F, 0.85F, Category.TUMBLE, 15),
    SKID_SLIDE(21, "death_22_skid_slide", 26, 10, 16, 18, 26, new int[]{5, 9, 13}, 1.45F, 0.40F, Category.TUMBLE, 16),
    TRIP_FACEPLANT(22, "death_23_trip_faceplant", 29, 14, 19, 21, 29, new int[]{7}, 1.20F, 0.55F, Category.TUMBLE, 14),
    CARTWHEEL_FLOP(23, "death_24_cartwheel_flop", 28, 14, 19, 21, 28, new int[]{3}, 1.25F, 1.25F, Category.TUMBLE, 12),

    DRAMATIC_FAINT(24, "death_25_dramatic_faint", 34, 21, 26, 28, 34, new int[]{5}, 0.45F, 0.25F, Category.EXPRESSIVE, 9),
    STARFISH_SPLAT(25, "death_26_starfish_splat", 28, 14, 19, 21, 28, new int[]{3}, 1.05F, 1.30F, Category.EXPRESSIVE, 8),
    FROG_FLOP(26, "death_27_frog_flop", 27, 12, 17, 19, 27, new int[]{3}, 1.00F, 1.15F, Category.EXPRESSIVE, 17),
    BACK_ROCK_ROLL(27, "death_28_back_rock_roll", 30, 13, 19, 22, 30, new int[]{4}, 0.90F, 0.95F, Category.EXPRESSIVE, 18),
    SLOW_LEAN_CRASH(28, "death_29_slow_lean_crash", 30, 18, 23, 25, 30, new int[]{4}, 0.55F, 0.20F, Category.EXPRESSIVE, 19),
    CORKSCREW_SLAM(29, "death_30_corkscrew_slam", 28, 14, 19, 21, 28, new int[]{3}, 1.20F, 1.15F, Category.EXPRESSIVE, 13);

    public enum Category {
        CLASSIC,
        STUMBLE,
        RECOIL,
        TUMBLE,
        EXPRESSIVE
    }

    public static final int COUNT = values().length;
    private static final int ANTI_REPEAT_WINDOW = 10;
    private static final Deque<Integer> RECENT_HISTORY = new ArrayDeque<>(ANTI_REPEAT_WINDOW);
    private static int lastRestPoseIndex = -1;

    public final int index;
    public final String animId;
    public final int durationTicks;
    public final int impactTick;
    public final int bounceTick;
    public final int headSlapTick;
    public final int settleTick;
    public final int[] scuffTicks;
    public final float horizVelMult;
    public final float hopYMult;
    public final Category category;
    public final int restPoseIndex;

    DeathChoreography(
            int index,
            String animId,
            int durationTicks,
            int impactTick,
            int bounceTick,
            int headSlapTick,
            int settleTick,
            int[] scuffTicks,
            float horizVelMult,
            float hopYMult,
            Category category,
            int restPoseIndex
    ) {
        this.index = index;
        this.animId = animId;
        this.durationTicks = durationTicks;
        this.impactTick = impactTick;
        this.bounceTick = bounceTick;
        this.headSlapTick = headSlapTick;
        this.settleTick = settleTick;
        this.scuffTicks = scuffTicks;
        this.horizVelMult = horizVelMult;
        this.hopYMult = hopYMult;
        this.category = category;
        this.restPoseIndex = restPoseIndex;
    }

    public boolean isScuffTick(int tick) {
        for (int s : this.scuffTicks) {
            if (s == tick) {
                return true;
            }
        }
        return false;
    }

    public String getAnimationName(boolean leftFall) {
        return "anim." + this.animId + (leftFall ? "_l" : "_r");
    }

    public static DeathChoreography byIndex(int idx) {
        DeathChoreography[] all = values();
        return all[Mth.clamp(idx, 0, all.length - 1)];
    }

    /**
     * Picks a death choreography weighted by kill context while forbidding repeats of the last 6 selections.
     */
    public static DeathChoreography selectContextual(
            RandomSource random,
            float impactSpeed,
            int hitZone,
            boolean isFireOrExplosion,
            boolean isProjectile,
            boolean isCrit
    ) {
        DeathChoreography[] all = values();
        float[] weights = new float[all.length];

        synchronized (RECENT_HISTORY) {
            float totalWeight = 0.0F;
            for (int i = 0; i < all.length; i++) {
                DeathChoreography c = all[i];
                if (RECENT_HISTORY.contains(i) || c.restPoseIndex == lastRestPoseIndex) {
                    weights[i] = 0.0F;
                    continue;
                }
                float w = 1.0F;
                if (isFireOrExplosion || impactSpeed > 0.85F) {
                    if (c.category == Category.TUMBLE || c.category == Category.EXPRESSIVE) {
                        w += 2.2F;
                    }
                    if (c == SPRING_POP || c == WHIPLASH_SNAP) {
                        w += 1.2F;
                    }
                } else if (isCrit) {
                    if (c.category == Category.TUMBLE || c == WHIPLASH_SNAP || c == CORKSCREW_SLAM) {
                        w += 1.8F;
                    }
                } else {
                    if (c.category == Category.CLASSIC || c.category == Category.STUMBLE) {
                        w += 0.8F;
                    }
                }

                if (isProjectile || hitZone == 1) { // HIT_ZONE_HEAD
                    if (c == HEADSHOT_WHIP || c == JAW_DROP_SLUMP || c == DRAMATIC_FAINT || c == BACK_ROCK_ROLL) {
                        w += 2.6F;
                    }
                } else if (hitZone == 2) { // HIT_ZONE_FRONT
                    if (c == CHEST_STAGGER || c == GUT_PUNCH_CURL || c == REAR_BUCK || c == BARREL_ROLL) {
                        w += 2.0F;
                    }
                } else if (hitZone == 3) { // HIT_ZONE_REAR
                    if (c == TRIP_FACEPLANT || c == NOSE_DIVE_ROLL || c == STUMBLE_DROP || c == SKID_SLIDE) {
                        w += 2.2F;
                    }
                }

                weights[i] = w;
                totalWeight += w;
            }

            int chosen = 0;
            if (totalWeight > 0.0F) {
                float r = random.nextFloat() * totalWeight;
                float acc = 0.0F;
                for (int i = 0; i < all.length; i++) {
                    acc += weights[i];
                    if (r <= acc) {
                        chosen = i;
                        break;
                    }
                }
            } else {
                chosen = random.nextInt(all.length);
            }

            while (RECENT_HISTORY.size() >= ANTI_REPEAT_WINDOW) {
                RECENT_HISTORY.removeFirst();
            }
            RECENT_HISTORY.addLast(chosen);
            lastRestPoseIndex = all[chosen].restPoseIndex;
            return all[chosen];
        }
    }
}
