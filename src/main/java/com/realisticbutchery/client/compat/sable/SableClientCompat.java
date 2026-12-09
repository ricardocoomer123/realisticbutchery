package com.realisticbutchery.client.compat.sable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.compat.sable.SableRagdollCompat;
import com.realisticbutchery.network.SableRagdollSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Client-side facade guarding all Sable client references behind {@link SableRagdollCompat#isAvailable()}.
 */
public final class SableClientCompat {
    private SableClientCompat() {
    }

    public static void handleSync(SableRagdollSyncPayload payload) {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.handleSync(payload);
        }
    }

    public static void tick(Minecraft mc) {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.tick(mc);
        }
    }

    public static void reset() {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.reset();
        }
    }

    public static boolean isCameraLocked(Minecraft mc) {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isCameraLocked(mc);
    }

    public static void consumeMouseDelta(Minecraft mc, double dx, double dy) {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.consumeMouseDelta(mc, dx, dy);
        }
    }

    public static boolean shouldInterceptUseClick(Minecraft mc) {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.shouldInterceptUseClick(mc);
    }

    public static boolean hasHudState() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.hasHudState();
    }

    @Nullable
    public static String getHudLabel() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudLabel() : null;
    }

    public static int getHudRgb() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudRgb() : 0xFFF2CC;
    }

    public static float getHudProgress(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudProgress(partialTick) : 0.0F;
    }

    public static boolean isHudLocked() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isHudLocked();
    }

    public static boolean isHudSkinMode() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isHudSkinMode();
    }

    public static float getHudSkinPrecision() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudSkinPrecision() : 1.0F;
    }

    public static boolean isHudPartTarget() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isHudPartTarget();
    }

    public static float getHudCursorNdcX(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudCursorNdcX(partialTick) : 0.0F;
    }

    public static float getHudCursorNdcY(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getHudCursorNdcY(partialTick) : 0.0F;
    }

    public static float getInterpolatedRecoilPitch(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getInterpolatedRecoilPitch(partialTick) : 0.0F;
    }

    public static float getInterpolatedRecoilRoll(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getInterpolatedRecoilRoll(partialTick) : 0.0F;
    }

    public static boolean hasKnifePose(Minecraft mc) {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.hasKnifePose(mc);
    }

    @Nullable
    public static Vec3 getKnifeTargetWorldPos() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeTargetWorldPos() : null;
    }

    public static float getKnifeReachBlend(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeReachBlend(partialTick) : 0.0F;
    }

    public static float getKnifeSawOffset(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeSawOffset(partialTick) : 0.0F;
    }

    public static float getKnifePitchOffsetDeg() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifePitchOffsetDeg() : 0.0F;
    }

    public static float getKnifeRollDeg() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeRollDeg() : 0.0F;
    }

    public static boolean isKnifeSkinMode() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isKnifeSkinMode();
    }

    public static float getKnifeActionProgress(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeActionProgress(partialTick) : 0.0F;
    }

    public static float getKnifeSawSweep() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeSawSweep() : 0.0F;
    }

    @Nullable
    public static Vec3 getKnifeSeamDir() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getKnifeSeamDir() : null;
    }

    public static boolean hasSliceMinigame() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.hasSliceMinigame();
    }

    public static float getSliceGuideAngleRad() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSliceGuideAngleRad() : 0.0F;
    }

    public static float getSlicePassProgress() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSlicePassProgress() : 0.0F;
    }

    public static float getSliceAlignment() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSliceAlignment() : 0.0F;
    }

    public static float getSliceMotionScreenX() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSliceMotionScreenX() : 0.0F;
    }

    public static float getSliceMotionScreenY() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSliceMotionScreenY() : 0.0F;
    }

    public static float getSlicePressure() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getSlicePressure() : 0.0F;
    }

    public static boolean shouldRenderCustomHand(Minecraft mc, ItemStack mainStack) {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.shouldRenderCustomHand(mc, mainStack);
    }

    public static void renderCustomHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            float equipProgress,
            ItemStack mainStack
    ) {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.renderCustomHand(poseStack, bufferSource, packedLight, partialTick, equipProgress, mainStack);
        }
    }

    public static void renderCinematicOffHand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick
    ) {
        if (SableRagdollCompat.isAvailable()) {
            SableClientButcheryController.renderCinematicOffHand(poseStack, bufferSource, packedLight, partialTick);
        }
    }

    public static boolean isCinematicActive(Minecraft mc) {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isCinematicActive(mc);
    }

    @Nullable
    public static CarcassSpecies getCinematicSpecies() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicSpecies() : null;
    }

    public static float getCinematicScale() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicScale() : 1.0F;
    }

    @Nullable
    public static Vec3 getCinematicCenterWorldPos(Minecraft mc) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicCenterWorldPos(mc) : null;
    }

    @Nullable
    public static Vec3 getCinematicFocusWorldPos(Minecraft mc) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicFocusWorldPos(mc) : null;
    }

    public static float getCinematicActionProgress(float partialTick) {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicActionProgress(partialTick) : 0.0F;
    }

    public static boolean isCinematicKnifeMode() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isCinematicKnifeMode();
    }

    public static boolean isCinematicSkinMode() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isCinematicSkinMode();
    }

    public static boolean isCinematicTurnActive() {
        return SableRagdollCompat.isAvailable() && SableClientButcheryController.isCinematicTurnActive();
    }

    public static float getCinematicSawOffset() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicSawOffset() : 0.0F;
    }

    public static float getCinematicTurnPushRight() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicTurnPushRight() : 0.0F;
    }

    public static float getCinematicTurnPushFwd() {
        return SableRagdollCompat.isAvailable() ? SableClientButcheryController.getCinematicTurnPushFwd() : 0.0F;
    }
}
