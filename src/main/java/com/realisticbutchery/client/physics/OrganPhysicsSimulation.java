package com.realisticbutchery.client.physics;

import com.realisticbutchery.butchery.CarcassDeathAnimation;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.client.ClientButcheryGestureController;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java Extended Position Based Dynamics (XPBD) solver for soft internal organs (heart, liver,
 * lungs, stomach) and segmented intestine ropes attached to opened {@link AbstractCarcassEntity}
 * torsos. Supports both live {@link ClientLevel} voxel collision shapes and standalone unit testing.
 */
public final class OrganPhysicsSimulation {
    public static final int INTESTINE_CHAIN_COUNT = 3;
    public static final int INTESTINE_NODES = 8;

    @FunctionalInterface
    public interface SurfaceHeightQuery {
        double resolveFloorY(double x, double y, double z);
    }

    public enum OrganKind {
        HEART(0.055F, 0.045F, 0.055F, 0.015F, 0.070F, -0.020F, 0.92F, 0.22F, 0.24F),
        LUNG_LEFT(-0.075F, 0.040F, 0.050F, -0.055F, 0.065F, -0.015F, 0.88F, 0.42F, 0.44F),
        LUNG_RIGHT(0.075F, 0.040F, 0.050F, 0.055F, 0.065F, -0.015F, 0.88F, 0.42F, 0.44F),
        LIVER(-0.045F, 0.015F, -0.040F, 0.040F, 0.000F, 0.025F, 0.62F, 0.14F, 0.16F),
        STOMACH(0.050F, 0.010F, -0.055F, -0.045F, -0.005F, 0.030F, 0.82F, 0.48F, 0.36F);

        public final float humanoidX;
        public final float humanoidY;
        public final float humanoidZ;
        public final float quadX;
        public final float quadY;
        public final float quadZ;
        public final float tintR;
        public final float tintG;
        public final float tintB;

        OrganKind(float hx, float hy, float hz, float qx, float qy, float qz, float r, float g, float b) {
            this.humanoidX = hx;
            this.humanoidY = hy;
            this.humanoidZ = hz;
            this.quadX = qx;
            this.quadY = qy;
            this.quadZ = qz;
            this.tintR = r;
            this.tintG = g;
            this.tintB = b;
        }
    }

    public static final class SoftOrgan {
        public final OrganKind kind;
        public final Vector3f prevPos = new Vector3f();
        public final Vector3f currPos = new Vector3f();
        public final Vector3f vel = new Vector3f();
        public final Vector3f anchorWorld = new Vector3f();
        public final float radius;
        public float pulseScale = 1.0F;

        SoftOrgan(OrganKind kind, float radius) {
            this.kind = kind;
            this.radius = radius;
        }
    }

    public static final class IntestineChain {
        public final int chainIndex;
        public final float tubeRadius;
        public final float restSegLen;
        public final Vector3f[] prevPos = new Vector3f[INTESTINE_NODES];
        public final Vector3f[] currPos = new Vector3f[INTESTINE_NODES];
        public final Vector3f[] workPrev = new Vector3f[INTESTINE_NODES];
        public final Vector3f anchorLocalOffset = new Vector3f();

        IntestineChain(int chainIndex, float tubeRadius, float restSegLen, float ox, float oy, float oz) {
            this.chainIndex = chainIndex;
            this.tubeRadius = tubeRadius;
            this.restSegLen = restSegLen;
            this.anchorLocalOffset.set(ox, oy, oz);
            for (int i = 0; i < INTESTINE_NODES; i++) {
                this.prevPos[i] = new Vector3f();
                this.currPos[i] = new Vector3f();
                this.workPrev[i] = new Vector3f();
            }
        }
    }

    public static final class OrganState {
        public final SoftOrgan[] organs;
        public final IntestineChain[] chains;
        public int ageTicks;
        public int lastPartsMask;
        public int lastNudgeSeq;
        public boolean initialized;

        OrganState(CarcassSpecies sp, float scale, int partsMask, int nudgeSeq) {
            this(sp.massScale, scale, partsMask, nudgeSeq);
        }

        public OrganState(float massScale, float scale, int partsMask, int nudgeSeq) {
            this.lastPartsMask = partsMask;
            this.lastNudgeSeq = nudgeSeq;

            float organSize = Mth.clamp(massScale * scale, 0.35F, 2.2F);
            OrganKind[] kinds = OrganKind.values();
            this.organs = new SoftOrgan[kinds.length];
            for (int i = 0; i < kinds.length; i++) {
                float rad = (kinds[i] == OrganKind.LIVER || kinds[i] == OrganKind.STOMACH ? 0.052F : 0.044F) * organSize;
                this.organs[i] = new SoftOrgan(kinds[i], rad);
            }

            float segLen = Mth.clamp(0.058F * organSize, 0.032F, 0.115F);
            float tubeR = Mth.clamp(0.022F * organSize, 0.012F, 0.048F);
            this.chains = new IntestineChain[INTESTINE_CHAIN_COUNT];
            this.chains[0] = new IntestineChain(0, tubeR, segLen, -0.04F * scale, -0.02F * scale, -0.05F * scale);
            this.chains[1] = new IntestineChain(1, tubeR * 0.90F, segLen * 1.08F, 0.03F * scale, -0.03F * scale, -0.04F * scale);
            this.chains[2] = new IntestineChain(2, tubeR * 0.85F, segLen * 0.95F, 0.00F, -0.05F * scale, -0.06F * scale);
        }

        public void step(
                Matrix4f bodyToWorld,
                CarcassSpecies sp,
                float totalScale,
                int currentPartsMask,
                int currentNudgeSeq,
                float nudgeX,
                float nudgeZ,
                boolean playerSawingNear,
                SurfaceHeightQuery surfaceQuery
        ) {
            boolean humanoid = sp.rigType == CarcassSpecies.RigType.HUMANOID || sp.rigType == CarcassSpecies.RigType.CREEPER;
            step(bodyToWorld, sp.massScale, humanoid, totalScale, currentPartsMask, currentNudgeSeq,
                    nudgeX, nudgeZ, playerSawingNear, surfaceQuery);
        }

        public void step(
                Matrix4f bodyToWorld,
                float massScale,
                boolean humanoid,
                float totalScale,
                int currentPartsMask,
                int currentNudgeSeq,
                float nudgeX,
                float nudgeZ,
                boolean playerSawingNear,
                SurfaceHeightQuery surfaceQuery
        ) {
            this.ageTicks++;
            float baseScale = Mth.clamp(massScale * totalScale, 0.35F, 2.2F);

            if (!this.initialized) {
                this.initialized = true;
                for (SoftOrgan organ : this.organs) {
                    computeOrganAnchor(organ.kind, humanoid, baseScale, bodyToWorld, organ.anchorWorld);
                    organ.prevPos.set(organ.anchorWorld);
                    organ.currPos.set(organ.anchorWorld);
                }
                for (IntestineChain ch : this.chains) {
                    Vector3f root = bodyToWorld.transformPosition(new Vector3f(ch.anchorLocalOffset));
                    for (int i = 0; i < INTESTINE_NODES; i++) {
                        float rx = root.x() + (ch.chainIndex - 1) * 0.03F;
                        float ry = root.y() - i * ch.restSegLen * 0.35F;
                        float rz = root.z() + i * ch.restSegLen * 0.55F;
                        double fy = surfaceQuery.resolveFloorY(rx, ry, rz) + ch.tubeRadius;
                        ry = (float) Math.max(ry, fy);
                        ch.prevPos[i].set(rx, ry, rz);
                        ch.currPos[i].set(rx, ry, rz);
                        ch.workPrev[i].set(rx, ry, rz);
                    }
                }
                return;
            }

            // Detect newly severed torso/rib cut or nudge for visceral spill burst
            int severedBits = this.lastPartsMask & ~currentPartsMask;
            boolean spillBurst = severedBits != 0;
            this.lastPartsMask = currentPartsMask;
            boolean sawBump = currentNudgeSeq != this.lastNudgeSeq;
            this.lastNudgeSeq = currentNudgeSeq;

            float dt = 0.05F;
            float decayPulse = (float) Math.exp(-this.ageTicks * 0.015D);
            float heartBeat = 1.0F + 0.11F * decayPulse * Math.max(0.0F, Mth.sin(this.ageTicks * 0.55F));

            // 1. Update damped tethered organs inside cavity
            for (SoftOrgan organ : this.organs) {
                organ.prevPos.set(organ.currPos);
                computeOrganAnchor(organ.kind, humanoid, baseScale, bodyToWorld, organ.anchorWorld);

                float dx = organ.anchorWorld.x() - organ.currPos.x();
                float dy = organ.anchorWorld.y() - organ.currPos.y();
                float dz = organ.anchorWorld.z() - organ.currPos.z();

                float springK = 145.0F;
                float damp = 14.0F;
                organ.vel.x += (dx * springK - organ.vel.x * damp) * dt;
                organ.vel.y += (dy * springK - 3.6F - organ.vel.y * damp) * dt;
                organ.vel.z += (dz * springK - organ.vel.z * damp) * dt;

                if (sawBump || playerSawingNear) {
                    organ.vel.x += nudgeX * 0.9F + (organ.kind.ordinal() % 2 == 0 ? 0.12F : -0.12F);
                    organ.vel.y += 0.25F;
                    organ.vel.z += nudgeZ * 0.9F;
                }
                if (spillBurst) {
                    organ.vel.y += 0.45F;
                }

                organ.currPos.add(organ.vel.x * dt, organ.vel.y * dt, organ.vel.z * dt);
                double floor = surfaceQuery.resolveFloorY(organ.currPos.x(), organ.currPos.y(), organ.currPos.z()) + organ.radius;
                if (organ.currPos.y() < floor) {
                    organ.currPos.y = (float) floor;
                    if (organ.vel.y < 0.0F) {
                        organ.vel.y *= -0.15F;
                    }
                    organ.vel.x *= 0.72F;
                    organ.vel.z *= 0.72F;
                }
                organ.pulseScale = organ.kind == OrganKind.HEART ? heartBeat : 1.0F + (playerSawingNear ? 0.04F * Mth.sin(this.ageTicks * 0.9F) : 0.0F);
            }

            // 2. Step XPBD Intestine Rope Chains (3 substeps x 4 distance constraint iterations)
            float subDt = dt / 3.0F;
            Vector3f tmpDir = new Vector3f();
            for (IntestineChain ch : this.chains) {
                for (int i = 0; i < INTESTINE_NODES; i++) {
                    ch.prevPos[i].set(ch.currPos[i]);
                }
                Vector3f anchor = bodyToWorld.transformPosition(new Vector3f(ch.anchorLocalOffset));
                if (spillBurst) {
                    for (int i = 1; i < INTESTINE_NODES; i++) {
                        float spreadAngle = ch.chainIndex * 2.1F + i * 0.35F;
                        ch.workPrev[i].sub(Mth.cos(spreadAngle) * 0.014F, -0.012F, Mth.sin(spreadAngle) * 0.014F);
                    }
                }
                if (sawBump) {
                    for (int i = 1; i < INTESTINE_NODES; i++) {
                        ch.workPrev[i].sub(nudgeX * 0.008F, -0.005F, nudgeZ * 0.008F);
                    }
                }

                for (int sub = 0; sub < 3; sub++) {
                    // Node 0 anchored tightly inside torso
                    ch.currPos[0].set(anchor);
                    ch.workPrev[0].set(anchor);

                    for (int i = 1; i < INTESTINE_NODES; i++) {
                        float vx = (ch.currPos[i].x() - ch.workPrev[i].x()) * 0.93F;
                        float vy = (ch.currPos[i].y() - ch.workPrev[i].y()) * 0.93F;
                        float vz = (ch.currPos[i].z() - ch.workPrev[i].z()) * 0.93F;
                        ch.workPrev[i].set(ch.currPos[i]);

                        float gentleWave = playerSawingNear
                                ? Mth.sin((this.ageTicks + sub * 0.33F) * 0.65F + i + ch.chainIndex) * 0.0018F
                                : 0.0F;
                        ch.currPos[i].add(vx + gentleWave, vy - 14.5F * subDt * subDt, vz);
                    }

                    // XPBD distance + weak bending constraints
                    for (int iter = 0; iter < 4; iter++) {
                        ch.currPos[0].set(anchor);
                        for (int i = 0; i < INTESTINE_NODES - 1; i++) {
                            Vector3f a = ch.currPos[i];
                            Vector3f b = ch.currPos[i + 1];
                            tmpDir.set(b).sub(a);
                            float dist = tmpDir.length();
                            if (dist < 1.0E-5F) {
                                tmpDir.set(0.0F, -1.0F, 0.0F);
                                dist = 1.0F;
                            }
                            float diff = (dist - ch.restSegLen) / dist;
                            float compliance = 0.03F;
                            float corr = diff / (1.0F + compliance);
                            if (i == 0) {
                                b.sub(tmpDir.x * corr, tmpDir.y * corr, tmpDir.z * corr);
                            } else {
                                float half = corr * 0.5F;
                                a.add(tmpDir.x * half, tmpDir.y * half, tmpDir.z * half);
                                b.sub(tmpDir.x * half, tmpDir.y * half, tmpDir.z * half);
                            }
                        }

                        // Soft 2-hop bend constraint keeps tubes looking coiled & fleshy rather than sharp zig-zags
                        for (int i = 0; i < INTESTINE_NODES - 2; i++) {
                            Vector3f a = ch.currPos[i];
                            Vector3f c = ch.currPos[i + 2];
                            tmpDir.set(c).sub(a);
                            float dist = tmpDir.length();
                            float minBend = ch.restSegLen * 1.35F;
                            if (dist > 1.0E-5F && dist < minBend) {
                                float push = ((minBend - dist) / dist) * 0.14F;
                                if (i == 0) {
                                    c.add(tmpDir.x * push, tmpDir.y * push, tmpDir.z * push);
                                } else {
                                    a.sub(tmpDir.x * push * 0.5F, tmpDir.y * push * 0.5F, tmpDir.z * push * 0.5F);
                                    c.add(tmpDir.x * push * 0.5F, tmpDir.y * push * 0.5F, tmpDir.z * push * 0.5F);
                                }
                            }
                        }

                        // Block surface collision & wet friction
                        for (int i = 1; i < INTESTINE_NODES; i++) {
                            Vector3f p = ch.currPos[i];
                            double floor = surfaceQuery.resolveFloorY(p.x(), p.y(), p.z()) + ch.tubeRadius;
                            if (p.y() < floor) {
                                p.y = (float) floor;
                                // High viscous wet terrain friction on resting intestine segments
                                ch.workPrev[i].x = Mth.lerp(0.45F, ch.workPrev[i].x(), p.x());
                                ch.workPrev[i].z = Mth.lerp(0.45F, ch.workPrev[i].z(), p.z());
                            }
                        }
                    }
                }
            }
        }

        private static void computeOrganAnchor(
                OrganKind kind,
                boolean humanoid,
                float scale,
                Matrix4f bodyToWorld,
                Vector3f out
        ) {
            float lx = (humanoid ? kind.humanoidX : kind.quadX) * scale;
            float ly = (humanoid ? kind.humanoidY : kind.quadY) * scale;
            float lz = (humanoid ? kind.humanoidZ : kind.quadZ) * scale;
            bodyToWorld.transformPosition(out.set(lx, ly, lz));
        }
    }

    private static final Map<Integer, OrganState> STATES = new HashMap<>();

    private OrganPhysicsSimulation() {
    }

    public static void reset() {
        STATES.clear();
    }

    public static OrganState getState(int entityId) {
        return STATES.get(entityId);
    }

    public static boolean isTorsoOpened(AbstractCarcassEntity carcass) {
        if (carcass == null || !carcass.isPrepared()) {
            return false;
        }
        CarcassSpecies sp = carcass.getSpecies();
        if (!isOrganicTissue(sp.tissueType)) {
            return false;
        }
        PartSpec ribsL = sp.getPartByBoneName("ribs_left");
        if (ribsL == null) ribsL = sp.getPartByBoneName("breast_left");
        if (ribsL == null) ribsL = sp.getPartByBoneName("gunpowder_left");
        PartSpec ribsR = sp.getPartByBoneName("ribs_right");
        if (ribsR == null) ribsR = sp.getPartByBoneName("breast_right");
        if (ribsR == null) ribsR = sp.getPartByBoneName("gunpowder_right");
        PartSpec loin = sp.getPartByBoneName("loin_back");
        if ((ribsL != null && !carcass.hasPart(ribsL))
                || (ribsR != null && !carcass.hasPart(ribsR))
                || (loin != null && !carcass.hasPart(loin))) {
            return true;
        }
        if (ribsL == null && ribsR == null && loin == null) {
            return carcass.getPartsMask() == sp.getBodyPart().bit;
        }
        return false;
    }

    public static boolean isOrganicTissue(TissueType tissue) {
        return switch (tissue) {
            case RED_MEAT, POULTRY, ROTTEN_UNDEAD, SEA_FISH, ARTHROPOD_CHITIN, SLIME_GEL, SCULK_SOUL, ENDER_VOID -> true;
            default -> false;
        };
    }

    public static void tick(ClientLevel level) {
        if (level == null) {
            return;
        }
        Iterator<Map.Entry<Integer, OrganState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, OrganState> entry = it.next();
            Entity ent = level.getEntity(entry.getKey());
            if (!(ent instanceof AbstractCarcassEntity carcass) || !carcass.isAlive() || !isTorsoOpened(carcass)) {
                it.remove();
            }
        }

        SurfaceHeightQuery query = (x, y, z) -> sampleMinecraftSurfaceY(level, x, y, z);
        for (Entity ent : level.entitiesForRendering()) {
            if (!(ent instanceof AbstractCarcassEntity carcass) || !carcass.isAlive()) {
                continue;
            }
            if (!isTorsoOpened(carcass)) {
                continue;
            }
            CarcassSpecies sp = carcass.getSpecies();
            float scale = carcass.getVisualTotalScale();
            OrganState state = STATES.computeIfAbsent(carcass.getId(),
                    id -> new OrganState(sp, scale, carcass.getPartsMask(), carcass.getNudgeSeq()));

            Matrix4f bodyToWorld = resolveBodyToWorldMatrix(carcass);
            boolean playerSawing = ClientButcheryGestureController.isLockedOnEntity(carcass.getId());
            state.step(
                    bodyToWorld,
                    sp,
                    scale,
                    carcass.getPartsMask(),
                    carcass.getNudgeSeq(),
                    carcass.getNudgeImpulseX(),
                    carcass.getNudgeImpulseZ(),
                    playerSawing,
                    query
            );
        }
    }

    private static Matrix4f resolveBodyToWorldMatrix(AbstractCarcassEntity carcass) {
        ClientButcheryGestureController.LiveBonePose liveBody =
                ClientButcheryGestureController.getLiveBonePose(carcass.getId(), "body");
        Matrix4f m = new Matrix4f().translate((float) carcass.getX(), (float) carcass.getY(), (float) carcass.getZ());
        if (liveBody != null) {
            return m.mul(liveBody.localToEntity());
        }
        return m.mul(CarcassDeathAnimation.buildCarcassToEntityMatrix(carcass, 1.0F));
    }

    public static double sampleSurfaceY(ClientLevel level, double x, double y, double z) {
        return sampleMinecraftSurfaceY(level, x, y, z);
    }

    private static double sampleMinecraftSurfaceY(ClientLevel level, double x, double y, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int byStart = Mth.floor(y + 0.35D);
        double highest = y - 3.0D;
        BlockPos.MutableBlockPos mPos = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy >= -2; dy--) {
            mPos.set(bx, byStart + dy, bz);
            BlockState st = level.getBlockState(mPos);
            if (st.isAir()) {
                continue;
            }
            VoxelShape shape = st.getCollisionShape(level, mPos);
            if (shape.isEmpty()) {
                continue;
            }
            List<AABB> aabbs = shape.toAabbs();
            for (AABB box : aabbs) {
                double minX = bx + box.minX - 0.02D;
                double maxX = bx + box.maxX + 0.02D;
                double minZ = bz + box.minZ - 0.02D;
                double maxZ = bz + box.maxZ + 0.02D;
                if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) {
                    double topY = mPos.getY() + box.maxY;
                    if (topY <= y + 0.45D && topY > highest) {
                        highest = topY;
                    }
                }
            }
        }
        return highest;
    }
}
