package com.realisticbutchery.compat.sable;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.network.SableRagdollCutBloodPayload;
import com.realisticbutchery.network.SableRagdollPushPayload;
import com.realisticbutchery.network.SableRagdollSeverPartPayload;
import com.realisticbutchery.network.SableRagdollSkinZonePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;

/**
 * Common-safe compatibility facade for Sable + Sable Ragdolls ({@code sable_player_ragdoll}).
 * Contains zero direct Sable class references so RealisticButchery runs cleanly with
 * procedural deaths whenever Sable is not installed.
 */
public final class SableRagdollCompat {
    private SableRagdollCompat() {
    }

    public static boolean isAvailable() {
        ModList mods = ModList.get();
        return mods.isLoaded("sable") && mods.isLoaded("sable_player_ragdoll");
    }

    public static boolean tryStartDeathRagdoll(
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
            float impactSpeed,
            float hitLocalX,
            float hitLocalZ,
            int hitZone
    ) {
        if (!isAvailable()) {
            return false;
        }
        return SableRagdollBridge.tryStartDeathRagdoll(
                level, entity, damageSource, species, variantTexture, variantGeo,
                tintColor, extraScale, isBaby, onFire, woolColor, sheared,
                villagerType, villagerProfession, villagerLevel, lootingLevel,
                initialBlood, fallSide, impactSpeed
        );
    }

    public static void handleSkinZone(ServerPlayer player, SableRagdollSkinZonePayload payload) {
        if (isAvailable()) {
            SableRagdollBridge.handleSkinZone(player, payload);
        }
    }

    public static void handleSeverPart(ServerPlayer player, SableRagdollSeverPartPayload payload) {
        if (isAvailable()) {
            SableRagdollBridge.handleSeverPart(player, payload);
        }
    }

    public static void handleCutBlood(ServerPlayer player, SableRagdollCutBloodPayload payload) {
        if (isAvailable()) {
            SableRagdollBridge.handleCutBlood(player, payload);
        }
    }

    public static void handlePush(ServerPlayer player, SableRagdollPushPayload payload) {
        if (isAvailable()) {
            SableRagdollBridge.handlePush(player, payload);
        }
    }

    public static void tickLevel(ServerLevel level) {
        if (isAvailable()) {
            SableRagdollBridge.tickLevel(level);
        }
    }

    public static boolean onRightClickBlock(ServerLevel level, BlockPos pos, Player player) {
        if (!isAvailable()) {
            return false;
        }
        return SableRagdollBridge.onRightClickBlock(level, pos, player);
    }

    public static void clearLevel(ServerLevel level) {
        if (isAvailable()) {
            SableRagdollBridge.clearLevel(level);
        }
    }

    public static void clearAll() {
        if (isAvailable()) {
            SableRagdollBridge.clearAll();
        }
    }
}
