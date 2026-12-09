package com.realisticbutchery.client;

import com.mojang.math.Axis;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.client.compat.sable.SableClientCompat;
import com.realisticbutchery.config.ButcheryClientConfig;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Minimal, diegetic crosshair tag that fades in smoothly only while aiming directly
 * at a cuttable anatomical part or removable prep patch, paired with a surgical reticle
 * while camera-locked.
 */
public final class ClientButcheryHud {
    private static float fadeAlpha;
    private static String lastLabel = "";
    private static int lastBaseRgb = 0xFFF2CC;

    private ClientButcheryHud() {
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || mc.player == null) {
            fadeAlpha = 0.0F;
            return;
        }

        AbstractCarcassEntity carcass = ClientButcheryGestureController.getHudTargetCarcass(mc);
        PartSpec part = (carcass != null && carcass.isPrepared()) ? ClientButcheryGestureController.getHudHighlightedPart() : null;
        if (part != null && !carcass.isPartUnlocked(part)) {
            part = null;
        }
        PrepZoneSpec prep = (carcass != null && !carcass.isPrepared()) ? ClientButcheryGestureController.getHudHighlightedPrepZone() : null;
        boolean locked = ClientButcheryGestureController.isHudLocked() && carcass != null;

        float progress = 0.0F;
        boolean turnMode = ClientButcheryGestureController.isHudTurnMode();
        if (locked) {
            if (turnMode) {
                progress = ClientButcheryGestureController.getHudTurnProgress(partialTick);
            } else {
                progress = ClientButcheryGestureController.isHudKnifeMode()
                        ? ClientButcheryGestureController.getHudCutProgress(partialTick)
                        : ClientButcheryGestureController.getHudPrepProgress(partialTick);
            }
        }

        String activeLabel = null;
        int activeRgb = 0xFFF2CC;
        boolean skinMode = locked && ClientButcheryGestureController.isHudKnifeSkinMode() && prep != null;
        boolean partTarget = part != null;
        float skinPrecision = ClientButcheryGestureController.getHudSkinPrecision();
        float cursorNdcX = ClientButcheryGestureController.getCursorNdcX(partialTick);
        float cursorNdcY = ClientButcheryGestureController.getCursorNdcY(partialTick);

        if (carcass == null && SableClientCompat.hasHudState()) {
            activeLabel = SableClientCompat.getHudLabel();
            activeRgb = SableClientCompat.getHudRgb();
            locked = SableClientCompat.isHudLocked();
            progress = SableClientCompat.getHudProgress(partialTick);
            skinMode = SableClientCompat.isHudSkinMode();
            skinPrecision = SableClientCompat.getHudSkinPrecision();
            partTarget = SableClientCompat.isHudPartTarget();
            cursorNdcX = SableClientCompat.getHudCursorNdcX(partialTick);
            cursorNdcY = SableClientCompat.getHudCursorNdcY(partialTick);
        } else if (locked && turnMode) {
            String dirKey = "hud.realisticbutchery.turning_body";
            if (progress > 0.08F) {
                float pr = ClientButcheryGestureController.getHudTurnPushRight();
                float pf = ClientButcheryGestureController.getHudTurnPushFwd();
                if (Math.abs(pr) >= Math.abs(pf)) {
                    dirKey = pr >= 0.0F ? "hud.realisticbutchery.turning_right" : "hud.realisticbutchery.turning_left";
                } else {
                    dirKey = pf >= 0.0F ? "hud.realisticbutchery.turning_forward" : "hud.realisticbutchery.turning_backward";
                }
            }
            activeLabel = Component.translatable(dirKey).getString();
            activeRgb = 0xFFE8B8;
        } else if (part != null) {
            String partName = Component.translatable(part.langKey).getString();
            String heightKey = ClientButcheryGestureController.getRelativeHeightLabelKey(carcass, part);
            activeLabel = (heightKey != null)
                    ? Component.translatable(heightKey).getString() + " " + partName
                    : partName;
            int r = 255;
            int g = Mth.lerpInt(progress, 242, 64);
            int b = Mth.lerpInt(progress, 204, 64);
            activeRgb = (r << 16) | (g << 8) | b;
        } else if (prep != null) {
            if (skinMode && progress > 0.02F) {
                activeLabel = Component.translatable(ClientButcheryGestureController.getHudSkinPhaseLangKey(progress)).getString();
                activeRgb = skinPrecision >= 0.78F ? 0xFFE598 : 0xFF9F5A;
            } else {
                activeLabel = Component.translatable(prep.langKey).getString();
                activeRgb = 0xFFF2CC;
            }
        } else if (carcass != null && !locked && !carcass.isTurningOver()
                && mc.player.getMainHandItem().isEmpty()
                && (carcass.isPrepared() || mc.player.isShiftKeyDown())) {
            activeLabel = Component.translatable("hud.realisticbutchery.turn_body").getString();
            activeRgb = 0xFFD8CCB8;
        }

        if (activeLabel != null) {
            lastLabel = activeLabel;
            lastBaseRgb = activeRgb;
            fadeAlpha = Math.min(1.0F, fadeAlpha + 0.18F);
        } else {
            fadeAlpha = Math.max(0.0F, fadeAlpha - 0.14F);
        }

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();

        if (ButcheryClientConfig.isHudEnabled() && fadeAlpha > 0.03F && !lastLabel.isEmpty()) {
            Font font = mc.font;
            int alphaByte = Mth.clamp(Math.round(fadeAlpha * 245.0F), 4, 255);
            int argb = (alphaByte << 24) | (lastBaseRgb & 0x00FFFFFF);
            int[] anchorBase = ButcheryClientConfig.computeAnchorBase(ButcheryClientConfig.getHudAnchor(), screenW, screenH);
            int cx = Mth.clamp(anchorBase[0] + ButcheryClientConfig.getHudOffsetX(), 8, screenW - 8);
            int labelY = Mth.clamp(anchorBase[1] + ButcheryClientConfig.getHudOffsetY(), 4, screenH - 20);
            float scale = ButcheryClientConfig.getHudScale();
            int textW = font.width(lastLabel);

            graphics.pose().pushPose();
            graphics.pose().translate(cx, labelY, 0.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawString(font, lastLabel, -textW / 2, 0, argb, true);

            if (locked && progress > 0.01F && ButcheryClientConfig.isProgressBarEnabled()) {
                int barW = 54;
                int barX = -barW / 2;
                int barY = 11;
                int bgAlpha = Mth.clamp(Math.round(fadeAlpha * 165.0F), 4, 255);
                graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + 3, (bgAlpha << 24));
                int fillW = Mth.clamp(Math.round(barW * progress), 1, barW);
                int prepColor = (skinMode && skinPrecision >= 0.78F)
                        ? 0x7AE57A
                        : (skinMode ? 0xE67E35 : 0xF2C45A);
                int barCol = (alphaByte << 24) | (partTarget ? 0xE63939 : prepColor);
                graphics.fill(barX, barY, barX + fillW, barY + 2, barCol);
                if (skinMode && !partTarget) {
                    int divCol = (bgAlpha << 24) | 0x201818;
                    graphics.fill(barX + Math.round(barW * 0.18F), barY - 1, barX + Math.round(barW * 0.18F) + 1, barY + 3, divCol);
                    graphics.fill(barX + Math.round(barW * 0.52F), barY - 1, barX + Math.round(barW * 0.52F) + 1, barY + 3, divCol);
                    graphics.fill(barX + Math.round(barW * 0.88F), barY - 1, barX + Math.round(barW * 0.88F) + 1, barY + 3, divCol);
                }
            }
            graphics.pose().popPose();
        }

        // Crisp surgical WYSIWYG cursor reticle while locked onto carcass
        if (locked) {
            int rx = Math.round(screenW * (0.5F + cursorNdcX * 0.5F));
            int ry = Math.round(screenH * (0.5F + cursorNdcY * 0.5F));
            boolean targeted = (partTarget || prep != null || skinMode || activeLabel != null);
            boolean sawing = ClientButcheryGestureController.hasLockedJoint() || progress > 0.01F;
            int reticleCol = sawing ? 0xFFFF3838 : (targeted ? 0xFFFFE590 : 0xB8EAE2DA);
            int arm = sawing ? 5 : (targeted ? 4 : 2);
            graphics.fill(rx - 1, ry - 1, rx + 2, ry + 2, reticleCol);
            if (targeted || sawing) {
                graphics.fill(rx - arm, ry, rx - 1, ry + 1, reticleCol);
                graphics.fill(rx + 2, ry, rx + arm + 1, ry + 1, reticleCol);
                graphics.fill(rx, ry - arm, rx + 1, ry - 1, reticleCol);
                graphics.fill(rx, ry + 2, rx + 1, ry + arm + 1, reticleCol);
            }

            // Diegetic directional slice minigame track & animated chevron matched to corpse's 3D orientation
            if (carcass == null && SableClientCompat.hasSliceMinigame()) {
                float angleRad = SableClientCompat.getSliceGuideAngleRad();
                float passProg = Mth.clamp(SableClientCompat.getSlicePassProgress(), 0.0F, 1.0F);
                float align = Mth.clamp(SableClientCompat.getSliceAlignment(), 0.0F, 1.0F);
                long gt = mc.level != null ? mc.level.getGameTime() : 0L;
                float animSlide = ((gt + partialTick) * 0.09F) % 1.0F;

                int trackLen = 28;
                int halfLen = trackLen / 2;
                int fillPx = Math.round(trackLen * passProg);
                int guideCol = align > 0.55F ? 0xF0FF4A36 : 0xD8FFE68A;
                int trackBg = 0x70161010;
                int fillCol = align > 0.55F ? 0xFFFF3030 : 0xFFE8A838;

                graphics.pose().pushPose();
                graphics.pose().translate(rx, ry, 0.0F);
                graphics.pose().mulPose(Axis.ZP.rotation(angleRad));

                // Cut seam guide bar
                graphics.fill(-halfLen - 1, -2, halfLen + 1, 2, trackBg);
                if (fillPx > 0) {
                    graphics.fill(-halfLen, -1, -halfLen + fillPx, 1, fillCol);
                }

                // Animated directional chevron gliding along the slice direction (+X in rotated space)
                int chevX = Math.round(Mth.lerp(animSlide, -halfLen + 2, halfLen - 2));
                graphics.fill(chevX, -1, chevX + 2, 1, guideCol);
                graphics.fill(chevX - 2, -3, chevX, -1, guideCol);
                graphics.fill(chevX - 2, 1, chevX, 3, guideCol);

                // End-cap arrowhead at +halfLen pointing along slice vector
                int tipX = halfLen + 3;
                graphics.fill(tipX, -1, tipX + 2, 1, guideCol);
                graphics.fill(tipX - 2, -3, tipX, -1, guideCol);
                graphics.fill(tipX - 2, 1, tipX, 3, guideCol);

                graphics.pose().popPose();
            }
        }
    }
}
