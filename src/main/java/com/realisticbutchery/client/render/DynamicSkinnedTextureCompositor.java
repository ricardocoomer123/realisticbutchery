package com.realisticbutchery.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Progressively paints realistic flayed musculature, pale connective fascia striations, fat
 * marbling specks, and organic blood-soaked tear edges onto the exact resolved texture of any
 * skinnable {@link UniversalCarcassEntity} (Villagers, Wandering Traders, and all HIDE animals)
 * as each of its 5 skinning zones is peeled off.
 */
public final class DynamicSkinnedTextureCompositor {
    private record BoxUv(int u, int v, int w, int h, int d) {
    }

    private record UvRect(int x0, int y0, int x1, int y1) {
        int width() {
            return Math.max(1, this.x1 - this.x0);
        }

        int height() {
            return Math.max(1, this.y1 - this.y0);
        }
    }

    private static final Map<String, List<BoxUv>> TORSO_BOX_UVS = Map.ofEntries(
            Map.entry("cow", List.of(new BoxUv(18, 4, 12, 18, 10))),
            Map.entry("pig", List.of(new BoxUv(28, 8, 10, 16, 8))),
            Map.entry("sheep", List.of(new BoxUv(28, 8, 8, 16, 6))),
            Map.entry("chicken", List.of(new BoxUv(0, 9, 6, 8, 6))),
            Map.entry("horse", List.of(new BoxUv(0, 32, 10, 10, 22))),
            Map.entry("donkey", List.of(new BoxUv(0, 32, 10, 10, 22))),
            Map.entry("mule", List.of(new BoxUv(0, 32, 10, 10, 22))),
            Map.entry("llama", List.of(new BoxUv(29, 0, 12, 18, 10))),
            Map.entry("trader_llama", List.of(new BoxUv(29, 0, 12, 18, 10))),
            Map.entry("camel", List.of(new BoxUv(0, 25, 15, 12, 27), new BoxUv(74, 0, 9, 5, 11))),
            Map.entry("rabbit", List.of(new BoxUv(0, 0, 6, 5, 10))),
            Map.entry("polar_bear", List.of(new BoxUv(0, 19, 14, 14, 11), new BoxUv(39, 0, 12, 12, 10))),
            Map.entry("goat", List.of(new BoxUv(1, 1, 9, 11, 16), new BoxUv(0, 28, 11, 14, 11))),
            Map.entry("hoglin", List.of(new BoxUv(1, 1, 16, 14, 26))),
            Map.entry("ravager", List.of(new BoxUv(0, 55, 14, 16, 20), new BoxUv(0, 91, 12, 13, 18))),
            Map.entry("wolf", List.of(new BoxUv(21, 0, 8, 6, 7), new BoxUv(18, 14, 6, 9, 6))),
            Map.entry("fox", List.of(new BoxUv(24, 15, 6, 11, 6))),
            Map.entry("cat", List.of(new BoxUv(20, 0, 4, 16, 6))),
            Map.entry("ocelot", List.of(new BoxUv(20, 0, 4, 16, 6))),
            Map.entry("panda", List.of(new BoxUv(0, 25, 19, 26, 13))),
            Map.entry("sniffer", List.of(new BoxUv(62, 68, 25, 29, 40), new BoxUv(62, 0, 25, 24, 40)))
    );

    private static ResourceManager cachedResourceManager;
    private static final Map<String, ResourceLocation> SKINNED_CACHE = new HashMap<>();

    private DynamicSkinnedTextureCompositor() {
    }

    public static ResourceLocation getOrBuildTexture(UniversalCarcassEntity carcass) {
        return getOrBuildSableTexture(
                carcass.getSpecies(),
                carcass.getResolvedVanillaTexture(),
                carcass.getPrepMask(),
                carcass.isBabyCarcass(),
                carcass.getVillagerTypeId(),
                carcass.getVillagerProfessionId(),
                carcass.getVillagerLevel()
        );
    }

    public static ResourceLocation getOrBuildSableTexture(
            CarcassSpecies sp,
            ResourceLocation baseTex,
            int rawPrepMask,
            boolean isBaby,
            @Nullable ResourceLocation villagerType,
            @Nullable ResourceLocation villagerProf,
            int villagerLevel
    ) {
        String spId = sp.id;
        boolean isVillager = "villager".equals(spId) || "zombie_villager".equals(spId) || "wandering_trader".equals(spId);

        int allPrep = sp.allPrepMask();
        int prepMask = rawPrepMask & allPrep;
        if (sp.prepType != CarcassSpecies.PrepType.HIDE || prepMask == allPrep || allPrep == 0) {
            if ("villager".equals(spId) || "zombie_villager".equals(spId)) {
                String path = "zombie_villager".equals(spId) ? "zombie_villager" : "villager";
                return VillagerCarcassTextureCompositor.getOrBuildTextureDirect(
                        path, baseTex, villagerType, villagerProf, villagerLevel, isBaby);
            }
            return baseTex;
        }

        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        if (rm != cachedResourceManager) {
            TextureManager tm = mc.getTextureManager();
            for (ResourceLocation loc : SKINNED_CACHE.values()) {
                tm.release(loc);
            }
            SKINNED_CACHE.clear();
            cachedResourceManager = rm;
        }

        String profileKey = isVillager
                ? (villagerType + "|" + villagerProf + "|" + villagerLevel)
                : "std";
        String cacheKey = spId + "|" + baseTex + "|" + profileKey + "|" + prepMask + "|" + (isBaby ? "b" : "a");
        ResourceLocation cached = SKINNED_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        NativeImage img = null;
        try {
            if ("villager".equals(spId) || "zombie_villager".equals(spId)) {
                String path = "zombie_villager".equals(spId) ? "zombie_villager" : "villager";
                img = VillagerCarcassTextureCompositor.buildCompositeImageDirect(
                        rm, baseTex, path, villagerType, villagerProf, villagerLevel, isBaby);
            } else {
                img = VillagerCarcassTextureCompositor.loadImage(rm, baseTex);
            }
            if (img == null) {
                return baseTex;
            }

            NativeImage working = new NativeImage(NativeImage.Format.RGBA, img.getWidth(), img.getHeight(), true);
            working.copyFrom(img);
            applyFlayingPass(working, spId, sp.tissueType, prepMask, allPrep);

            ResourceLocation dynLoc = ResourceLocation.fromNamespaceAndPath(
                    RealisticButcheryMod.MOD_ID,
                    "textures/dynamic/skinned_" + spId + "_" + Integer.toUnsignedString(cacheKey.hashCode(), 16)
                            + "_" + SKINNED_CACHE.size() + ".png"
            );
            mc.getTextureManager().register(dynLoc, new DynamicTexture(working));
            SKINNED_CACHE.put(cacheKey, dynLoc);
            return dynLoc;
        } finally {
            if (img != null) {
                img.close();
            }
        }
    }

    /**
     * Applies progressive anatomical flaying to all skinned zone regions in {@code img}.
     */
    public static void applyFlayingPass(
            NativeImage img,
            String speciesId,
            TissueType tissue,
            int prepMask,
            int allPrepMask
    ) {
        int removedMask = (~prepMask) & allPrepMask;
        if (removedMask == 0) {
            return;
        }

        int w = img.getWidth();
        int h = img.getHeight();
        float[] palette = resolveTissuePalette(speciesId, tissue);
        boolean isVillager = "villager".equals(speciesId) || "wandering_trader".equals(speciesId);

        if (isVillager) {
            paintVillagerFlaying(img, w, h, removedMask, palette);
        } else {
            paintQuadrupedFlaying(img, speciesId, w, h, removedMask, palette);
        }
    }

    private static void paintVillagerFlaying(
            NativeImage img,
            int w,
            int h,
            int removedMask,
            float[] palette
    ) {
        // Bedrock 64x64 Villager UV layout:
        // body: [16,20] size [8,12,6] -> top/bot (22..38, 20..26), faces (16..44, 26..38)
        //   east (16..22, 26..38), front (22..30, 26..38), west (30..36, 26..38), back (36..44, 26..38)
        // arms: (40..60, 22..46)
        // jacket: [0,38] size [8,20,6] -> (0..28, 38..64)
        float sx = w / 64.0F;
        float sy = h / 64.0F;

        // Zone 0 (neck / collar & upper shoulders)
        if ((removedMask & 1) != 0) {
            flayRegion(img, sx, sy, 16, 20, 44, 29, 0, palette, false);
            flayRegion(img, sx, sy, 0, 38, 28, 46, 0, palette, false);
        }
        // Zone 1 (left flank / shoulder)
        if ((removedMask & 2) != 0) {
            flayRegion(img, sx, sy, 16, 26, 23, 38, 1, palette, false);
            flayRegion(img, sx, sy, 0, 44, 7, 56, 1, palette, false);
        }
        // Zone 2 (back torso & spine)
        if ((removedMask & 4) != 0) {
            flayRegion(img, sx, sy, 35, 26, 44, 38, 2, palette, true);
            flayRegion(img, sx, sy, 20, 44, 28, 56, 2, palette, false);
        }
        // Zone 3 (front chest pectorals & abdomen)
        if ((removedMask & 8) != 0) {
            flayRegion(img, sx, sy, 22, 27, 31, 38, 3, palette, true);
            flayRegion(img, sx, sy, 6, 44, 15, 56, 3, palette, false);
        }
        // Zone 4 (right flank / lower hips & robe hem)
        if ((removedMask & 16) != 0) {
            flayRegion(img, sx, sy, 30, 26, 37, 38, 4, palette, false);
            flayRegion(img, sx, sy, 16, 34, 44, 38, 4, palette, false);
            flayRegion(img, sx, sy, 14, 44, 21, 56, 4, palette, false);
        }
    }

    private static void paintQuadrupedFlaying(
            NativeImage img,
            String speciesId,
            int w,
            int h,
            int removedMask,
            float[] palette
    ) {
        List<BoxUv> boxes = TORSO_BOX_UVS.get(speciesId);
        if (boxes == null || boxes.isEmpty()) {
            return;
        }
        for (BoxUv box : boxes) {
            int topY0 = Mth.clamp(box.v(), 0, h - 1);
            int topY1 = Mth.clamp(box.v() + box.d(), 0, h);
            int sideY0 = Mth.clamp(box.v() + box.d(), 0, h - 1);
            int sideY1 = Mth.clamp(box.v() + box.d() + box.h(), 0, h);

            int eastX0 = Mth.clamp(box.u(), 0, w - 1);
            int eastX1 = Mth.clamp(box.u() + box.d(), 0, w);
            int frontX0 = Mth.clamp(box.u() + box.d(), 0, w - 1);
            int frontX1 = Mth.clamp(box.u() + box.d() + box.w(), 0, w);
            int westX0 = Mth.clamp(box.u() + box.d() + box.w(), 0, w - 1);
            int westX1 = Mth.clamp(box.u() + 2 * box.d() + box.w(), 0, w);
            int backX0 = Mth.clamp(box.u() + 2 * box.d() + box.w(), 0, w - 1);
            int backX1 = Mth.clamp(box.u() + 2 * box.d() + 2 * box.w(), 0, w);

            int topX0 = frontX0;
            int topX1 = Mth.clamp(frontX0 + 2 * box.w(), 0, w);

            // Zone 0: neck / front chest + leading quarter of torso sides/top
            if ((removedMask & 1) != 0) {
                flayRect(img, frontX0, sideY0, frontX1, sideY1, 0, palette, false);
                flayFracRect(img, eastX0, sideY0, eastX1, sideY1, 0.0F, 0.36F, 0.0F, 1.0F, 0, palette);
                flayFracRect(img, westX0, sideY0, westX1, sideY1, 0.64F, 1.0F, 0.0F, 1.0F, 0, palette);
                flayFracRect(img, topX0, topY0, topX1, topY1, 0.0F, 1.0F, 0.0F, 0.34F, 0, palette);
            }
            // Zone 1: shoulder (front-mid upper lateral torso)
            if ((removedMask & 2) != 0) {
                flayFracRect(img, eastX0, sideY0, eastX1, sideY1, 0.28F, 0.66F, 0.0F, 0.68F, 1, palette);
                flayFracRect(img, westX0, sideY0, westX1, sideY1, 0.34F, 0.72F, 0.0F, 0.68F, 1, palette);
            }
            // Zone 2: dorsal back ridge (middle top + bottom faces)
            if ((removedMask & 4) != 0) {
                flayFracRect(img, topX0, topY0, topX1, topY1, 0.0F, 1.0F, 0.25F, 0.78F, 2, palette);
                flayFracRect(img, eastX0, sideY0, eastX1, sideY1, 0.25F, 0.78F, 0.0F, 0.35F, 2, palette);
                flayFracRect(img, westX0, sideY0, westX1, sideY1, 0.22F, 0.75F, 0.0F, 0.35F, 2, palette);
            }
            // Zone 3: mid-flank & belly
            if ((removedMask & 8) != 0) {
                flayFracRect(img, eastX0, sideY0, eastX1, sideY1, 0.34F, 0.78F, 0.42F, 1.0F, 3, palette);
                flayFracRect(img, westX0, sideY0, westX1, sideY1, 0.22F, 0.66F, 0.42F, 1.0F, 3, palette);
            }
            // Zone 4: rump / hindquarters
            if ((removedMask & 16) != 0) {
                flayRect(img, backX0, sideY0, backX1, sideY1, 4, palette, false);
                flayFracRect(img, eastX0, sideY0, eastX1, sideY1, 0.64F, 1.0F, 0.0F, 1.0F, 4, palette);
                flayFracRect(img, westX0, sideY0, westX1, sideY1, 0.0F, 0.36F, 0.0F, 1.0F, 4, palette);
                flayFracRect(img, topX0, topY0, topX1, topY1, 0.0F, 1.0F, 0.66F, 1.0F, 4, palette);
            }
        }
    }

    private static void flayFracRect(
            NativeImage img,
            int rx0, int ry0, int rx1, int ry1,
            float uMin, float uMax,
            float vMin, float vMax,
            int zoneIdx,
            float[] palette
    ) {
        int x0 = rx0 + Math.round((rx1 - rx0) * uMin);
        int x1 = rx0 + Math.round((rx1 - rx0) * uMax);
        int y0 = ry0 + Math.round((ry1 - ry0) * vMin);
        int y1 = ry0 + Math.round((ry1 - ry0) * vMax);
        flayRect(img, x0, y0, x1, y1, zoneIdx, palette, false);
    }

    private static void flayRegion(
            NativeImage img,
            float sx,
            float sy,
            int x0, int y0, int x1, int y1,
            int zoneIdx,
            float[] palette,
            boolean ribShading
    ) {
        flayRect(img,
                Math.round(x0 * sx), Math.round(y0 * sy),
                Math.round(x1 * sx), Math.round(y1 * sy),
                zoneIdx, palette, ribShading);
    }

    private static void flayRect(
            NativeImage img,
            int rawX0, int rawY0, int rawX1, int rawY1,
            int zoneIdx,
            float[] palette,
            boolean ribShading
    ) {
        int w = img.getWidth();
        int h = img.getHeight();
        int x0 = Mth.clamp(rawX0, 0, w);
        int x1 = Mth.clamp(rawX1, 0, w);
        int y0 = Mth.clamp(rawY0, 0, h);
        int y1 = Mth.clamp(rawY1, 0, h);
        if (x1 <= x0 || y1 <= y0) {
            return;
        }

        int rw = x1 - x0;
        int rh = y1 - y0;
        for (int y = y0; y < y1; y++) {
            float v = (float) (y - y0) / (float) Math.max(1, rh - 1);
            for (int x = x0; x < x1; x++) {
                int existing = img.getPixelRGBA(x, y);
                int alpha = FastColor.ABGR32.alpha(existing);
                if (alpha < 10) {
                    continue;
                }

                float u = (float) (x - x0) / (float) Math.max(1, rw - 1);
                float edgeDist = Math.min(Math.min(u, 1.0F - u) * rw, Math.min(v, 1.0F - v) * rh);
                float noise = hashNoise(x, y, zoneIdx) * 1.15F;

                if (edgeDist < noise * 0.72F) {
                    continue;
                }
                // Dark crimson/brown blood-soaked coat/cloth tear edge
                if (edgeDist < 1.55F + noise * 0.85F) {
                    int rim = blendAbgr(existing,
                            FastColor.ABGR32.color(alpha,
                                    Math.round(palette[2] * 0.30F),
                                    Math.round(palette[1] * 0.32F),
                                    Math.round(palette[0] * 0.42F)),
                            0.78F);
                    img.setPixelRGBA(x, y, rim);
                    continue;
                }

                // Striated directional muscle fibers + pale fascia highlights + arterial blood pooling + anatomical rib shading
                float fiberPhase = (float) (Math.sin((x * 1.35D + y * 0.85D + noise * 1.4D) * Math.PI) * 0.5D + 0.5D);
                float fasciaHash = hashNoise(x + 17, y - 9, zoneIdx * 3 + 7);
                float bloodPoolHash = hashNoise(x - 11, y + 23, zoneIdx * 5 + 13);
                float ribWave = ribShading ? (float) Math.max(0.0D, Math.sin(v * Math.PI * 5.0D)) * 0.22F : 0.0F;

                float r = Mth.lerp(fiberPhase, palette[0], palette[3]);
                float g = Mth.lerp(fiberPhase, palette[1], palette[4]);
                float b = Mth.lerp(fiberPhase, palette[2], palette[5]);

                if (fasciaHash > 0.82F) {
                    // Connective fascia / fat marbling streak
                    r = Mth.lerp(0.72F, r, 238.0F);
                    g = Mth.lerp(0.72F, g, 204.0F);
                    b = Mth.lerp(0.72F, b, 190.0F);
                } else if (bloodPoolHash < 0.14F) {
                    // Deep arterial crimson pooling in the muscle bed
                    r = Mth.lerp(0.55F, r, palette[0] * 0.62F);
                    g = Mth.lerp(0.55F, g, palette[1] * 0.35F);
                    b = Mth.lerp(0.55F, b, palette[2] * 0.38F);
                } else if (ribWave > 0.08F) {
                    r = Mth.lerp(ribWave, r, 236.0F);
                    g = Mth.lerp(ribWave, g, 188.0F);
                    b = Mth.lerp(ribWave, b, 174.0F);
                }

                float centerDepth = 0.84F + 0.22F * Mth.clamp(edgeDist / 3.0F, 0.0F, 1.0F);
                float grain = 0.90F + 0.18F * hashNoise(x * 3, y * 5, 19);
                int ir = Mth.clamp(Math.round(r * centerDepth * grain), 0, 255);
                int ig = Mth.clamp(Math.round(g * centerDepth * grain), 0, 255);
                int ib = Mth.clamp(Math.round(b * centerDepth * grain), 0, 255);
                img.setPixelRGBA(x, y, FastColor.ABGR32.color(alpha, ib, ig, ir));
            }
        }
    }

    private static float[] resolveTissuePalette(String speciesId, TissueType tissue) {
        if ("hoglin".equals(speciesId) || "ravager".equals(speciesId)) {
            return new float[]{132, 24, 28, 178, 58, 62};
        }
        if ("rabbit".equals(speciesId)) {
            return new float[]{174, 58, 62, 208, 108, 112};
        }
        if (tissue == null) {
            return new float[]{142, 28, 32, 196, 74, 78};
        }
        return switch (tissue) {
            case ROTTEN_UNDEAD -> new float[]{76, 86, 46, 112, 126, 72};
            case SEA_FISH -> new float[]{178, 72, 78, 212, 118, 120};
            default -> new float[]{142, 28, 32, 196, 74, 78};
        };
    }

    private static float hashNoise(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFF) / 255.0F;
    }

    private static int blendAbgr(int a, int b, float t) {
        int aa = FastColor.ABGR32.alpha(a);
        int rr = Math.round(Mth.lerp(t, FastColor.ABGR32.red(a), FastColor.ABGR32.red(b)));
        int gg = Math.round(Mth.lerp(t, FastColor.ABGR32.green(a), FastColor.ABGR32.green(b)));
        int bb = Math.round(Mth.lerp(t, FastColor.ABGR32.blue(a), FastColor.ABGR32.blue(b)));
        return FastColor.ABGR32.color(aa, bb, gg, rr);
    }
}
