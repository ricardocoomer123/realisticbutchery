package com.realisticbutchery.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Composites Minecraft 1.21.1's 4-layer Villager / Zombie Villager skin (base skin, biome type,
 * profession outfit, and trade-level badge with exact {@code .png.mcmeta} hat conflict rules) into
 * a single cached {@link DynamicTexture} returned directly from {@code CarcassGeoModel#getTextureResource}.
 */
public final class VillagerCarcassTextureCompositor {
    private static final ResourceLocation NONE_PROFESSION = ResourceLocation.withDefaultNamespace("none");
    private static final ResourceLocation NITWIT_PROFESSION = ResourceLocation.withDefaultNamespace("nitwit");

    private static ResourceManager cachedResourceManager;
    private static final Map<String, ResourceLocation> COMPOSITE_CACHE = new HashMap<>();
    private static final Map<ResourceLocation, VillagerMetaDataSection.Hat> HAT_CACHE = new HashMap<>();

    private VillagerCarcassTextureCompositor() {
    }

    public static ResourceLocation getOrBuildTexture(UniversalCarcassEntity carcass) {
        String spId = carcass.getSpecies().id;
        String path = "zombie_villager".equals(spId) ? "zombie_villager" : "villager";
        return getOrBuildTextureDirect(
                path,
                carcass.getResolvedVanillaTexture(),
                carcass.getVillagerTypeId(),
                carcass.getVillagerProfessionId(),
                carcass.getVillagerLevel(),
                carcass.isBabyCarcass()
        );
    }

    public static ResourceLocation getOrBuildTextureDirect(
            String path,
            ResourceLocation baseTex,
            ResourceLocation typeId,
            ResourceLocation profId,
            int rawLevel,
            boolean isBaby
    ) {
        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        if (rm != cachedResourceManager) {
            TextureManager tm = mc.getTextureManager();
            for (ResourceLocation loc : COMPOSITE_CACHE.values()) {
                tm.release(loc);
            }
            COMPOSITE_CACHE.clear();
            HAT_CACHE.clear();
            cachedResourceManager = rm;
        }

        int level = Mth.clamp(rawLevel, 1, 5);
        ResourceLocation safeType = typeId != null ? typeId : ResourceLocation.withDefaultNamespace("plains");
        ResourceLocation safeProf = profId != null ? profId : NONE_PROFESSION;

        String cacheKey = path + "|" + baseTex + "|" + safeType + "|" + safeProf + "|" + level + "|" + (isBaby ? "b" : "a");
        ResourceLocation cached = COMPOSITE_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        NativeImage out = buildCompositeImage(rm, baseTex, path, safeType, safeProf, level, isBaby);
        if (out == null) {
            return baseTex;
        }

        ResourceLocation dynLoc = ResourceLocation.fromNamespaceAndPath(
                RealisticButcheryMod.MOD_ID,
                "textures/dynamic/" + path + "_" + Integer.toUnsignedString(cacheKey.hashCode(), 16)
                        + "_" + COMPOSITE_CACHE.size() + ".png"
        );
        mc.getTextureManager().register(dynLoc, new DynamicTexture(out));
        COMPOSITE_CACHE.put(cacheKey, dynLoc);
        return dynLoc;
    }

    public static NativeImage buildCompositeImageDirect(
            ResourceManager rm,
            ResourceLocation baseTex,
            String path,
            ResourceLocation typeId,
            ResourceLocation profId,
            int level,
            boolean isBaby
    ) {
        ResourceLocation safeType = typeId != null ? typeId : ResourceLocation.withDefaultNamespace("plains");
        ResourceLocation safeProf = profId != null ? profId : NONE_PROFESSION;
        return buildCompositeImage(rm, baseTex, path, safeType, safeProf, Mth.clamp(level, 1, 5), isBaby);
    }

    static NativeImage buildCompositeImage(UniversalCarcassEntity carcass) {
        Minecraft mc = Minecraft.getInstance();
        ResourceManager rm = mc.getResourceManager();
        String spId = carcass.getSpecies().id;
        String path = "zombie_villager".equals(spId) ? "zombie_villager" : "villager";
        ResourceLocation baseTex = carcass.getResolvedVanillaTexture();
        ResourceLocation typeId = carcass.getVillagerTypeId();
        ResourceLocation profId = carcass.getVillagerProfessionId();
        int level = Mth.clamp(carcass.getVillagerLevel(), 1, 5);
        boolean isBaby = carcass.isBabyCarcass();
        return buildCompositeImage(rm, baseTex, path, typeId, profId, level, isBaby);
    }

    private static NativeImage buildCompositeImage(
            ResourceManager rm,
            ResourceLocation baseTex,
            String path,
            ResourceLocation typeId,
            ResourceLocation profId,
            int level,
            boolean isBaby
    ) {
        ResourceLocation typeTex = typeId.withPath(p -> "textures/entity/" + path + "/type/" + p + ".png");
        boolean hasProfession = !isBaby && !NONE_PROFESSION.equals(profId);
        boolean hasBadge = hasProfession && !NITWIT_PROFESSION.equals(profId);
        ResourceLocation profTex = hasProfession
                ? profId.withPath(p -> "textures/entity/" + path + "/profession/" + p + ".png")
                : null;
        String levelName = switch (level) {
            case 1 -> "stone";
            case 2 -> "iron";
            case 3 -> "gold";
            case 4 -> "emerald";
            default -> "diamond";
        };
        ResourceLocation levelTex = hasBadge
                ? ResourceLocation.withDefaultNamespace("textures/entity/" + path + "/profession_level/" + levelName + ".png")
                : null;

        VillagerMetaDataSection.Hat typeHat = getHatData(rm, typeTex);
        VillagerMetaDataSection.Hat profHat = hasProfession ? getHatData(rm, profTex) : VillagerMetaDataSection.Hat.NONE;
        boolean showTypeHat = profHat == VillagerMetaDataSection.Hat.NONE
                || (profHat == VillagerMetaDataSection.Hat.PARTIAL && typeHat != VillagerMetaDataSection.Hat.FULL);

        NativeImage baseImg = null;
        NativeImage typeImg = null;
        NativeImage profImg = null;
        NativeImage levelImg = null;
        try {
            baseImg = loadImage(rm, baseTex);
            if (baseImg == null) {
                return null;
            }
            typeImg = loadImage(rm, typeTex);
            profImg = hasProfession ? loadImage(rm, profTex) : null;
            levelImg = hasBadge ? loadImage(rm, levelTex) : null;

            int outW = baseImg.getWidth();
            int outH = baseImg.getHeight();
            if (typeImg != null) {
                outW = Math.max(outW, typeImg.getWidth());
                outH = Math.max(outH, typeImg.getHeight());
            }
            if (profImg != null) {
                outW = Math.max(outW, profImg.getWidth());
                outH = Math.max(outH, profImg.getHeight());
            }
            if (levelImg != null) {
                outW = Math.max(outW, levelImg.getWidth());
                outH = Math.max(outH, levelImg.getHeight());
            }

            NativeImage out = new NativeImage(NativeImage.Format.RGBA, outW, outH, true);
            blitLayer(out, baseImg, false);
            if (typeImg != null) {
                blitLayer(out, typeImg, !showTypeHat);
            }
            if (profImg != null) {
                blitLayer(out, profImg, false);
            }
            if (levelImg != null) {
                blitLayer(out, levelImg, false);
            }
            return out;
        } finally {
            closeQuietly(baseImg);
            closeQuietly(typeImg);
            closeQuietly(profImg);
            closeQuietly(levelImg);
        }
    }

    private static void blitLayer(NativeImage dst, NativeImage src, boolean skipHeadAndHat) {
        int dstW = dst.getWidth();
        int dstH = dst.getHeight();
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        for (int y = 0; y < dstH; y++) {
            int sy = (y * srcH) / dstH;
            int v64 = (y * 64) / dstH;
            for (int x = 0; x < dstW; x++) {
                if (skipHeadAndHat) {
                    int u64 = (x * 64) / dstW;
                    // Skip head/nose/hat [0..64, 0..18) and hat_rim [30..64, 47..64) when !showTypeHat
                    if (v64 < 18 || (u64 >= 30 && v64 >= 47)) {
                        continue;
                    }
                }
                int sx = (x * srcW) / dstW;
                int srcPx = src.getPixelRGBA(sx, sy);
                int srcA = (srcPx >>> 24) & 0xFF;
                if (srcA == 0) {
                    continue;
                }
                int dstPx = dst.getPixelRGBA(x, y);
                int dstA = (dstPx >>> 24) & 0xFF;
                if (srcA >= 250 || dstA == 0) {
                    dst.setPixelRGBA(x, y, srcPx);
                } else {
                    dst.blendPixel(x, y, srcPx);
                }
            }
        }
    }

    static NativeImage loadImage(ResourceManager rm, ResourceLocation loc) {
        if (loc == null) {
            return null;
        }
        Optional<Resource> res = rm.getResource(loc);
        if (res.isEmpty()) {
            return null;
        }
        try (InputStream is = res.get().open()) {
            return NativeImage.read(is);
        } catch (IOException ignored) {
            return null;
        }
    }

    private static VillagerMetaDataSection.Hat getHatData(ResourceManager rm, ResourceLocation texture) {
        if (texture == null) {
            return VillagerMetaDataSection.Hat.NONE;
        }
        return HAT_CACHE.computeIfAbsent(texture, loc ->
                rm.getResource(loc).flatMap(res -> {
                    try {
                        return res.metadata()
                                .getSection(VillagerMetaDataSection.SERIALIZER)
                                .map(VillagerMetaDataSection::getHat);
                    } catch (IOException ignored) {
                        return Optional.empty();
                    }
                }).orElse(VillagerMetaDataSection.Hat.NONE)
        );
    }

    private static void closeQuietly(NativeImage img) {
        if (img != null) {
            img.close();
        }
    }
}
