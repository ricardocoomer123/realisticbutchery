package com.realisticbutchery.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-side configuration for positioning, scaling, and toggling the butchery body-part HUD.
 */
public final class ButcheryClientConfig {
    public enum HudAnchor {
        ABOVE_HOTBAR,
        BELOW_CROSSHAIR,
        TOP_CENTER,
        BOTTOM_LEFT,
        BOTTOM_RIGHT,
        CUSTOM
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue HUD_ENABLED;
    public static final ModConfigSpec.BooleanValue HUD_SHOW_PROGRESS_BAR;
    public static final ModConfigSpec.EnumValue<HudAnchor> HUD_ANCHOR;
    public static final ModConfigSpec.IntValue HUD_OFFSET_X;
    public static final ModConfigSpec.IntValue HUD_OFFSET_Y;
    public static final ModConfigSpec.DoubleValue HUD_SCALE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Butchery HUD settings").push("hud");
        HUD_ENABLED = builder
                .comment("Whether the body-part / prep-patch label HUD is shown.")
                .translation("realisticbutchery.configuration.hudEnabled")
                .define("hudEnabled", true);
        HUD_SHOW_PROGRESS_BAR = builder
                .comment("Whether the cutting/skinning progress bar is shown beneath the HUD label.")
                .translation("realisticbutchery.configuration.hudShowProgressBar")
                .define("hudShowProgressBar", true);
        HUD_ANCHOR = builder
                .comment("Base screen anchor for the body-part label and progress bar.")
                .translation("realisticbutchery.configuration.hudAnchor")
                .defineEnum("hudAnchor", HudAnchor.ABOVE_HOTBAR);
        HUD_OFFSET_X = builder
                .comment("Horizontal pixel offset from the chosen HUD anchor.")
                .translation("realisticbutchery.configuration.hudOffsetX")
                .defineInRange("hudOffsetX", 0, -1000, 1000);
        HUD_OFFSET_Y = builder
                .comment("Vertical pixel offset from the chosen HUD anchor.")
                .translation("realisticbutchery.configuration.hudOffsetY")
                .defineInRange("hudOffsetY", 0, -1000, 1000);
        HUD_SCALE = builder
                .comment("Scale multiplier for the body-part HUD label and progress bar.")
                .translation("realisticbutchery.configuration.hudScale")
                .defineInRange("hudScale", 1.0D, 0.5D, 3.0D);
        builder.pop();

        SPEC = builder.build();
    }

    private ButcheryClientConfig() {
    }

    public static boolean isHudEnabled() {
        return SPEC.isLoaded() ? HUD_ENABLED.get() : true;
    }

    public static boolean isProgressBarEnabled() {
        return SPEC.isLoaded() ? HUD_SHOW_PROGRESS_BAR.get() : true;
    }

    public static HudAnchor getHudAnchor() {
        return SPEC.isLoaded() ? HUD_ANCHOR.get() : HudAnchor.ABOVE_HOTBAR;
    }

    public static int getHudOffsetX() {
        return SPEC.isLoaded() ? HUD_OFFSET_X.get() : 0;
    }

    public static int getHudOffsetY() {
        return SPEC.isLoaded() ? HUD_OFFSET_Y.get() : 0;
    }

    public static float getHudScale() {
        return (float) (SPEC.isLoaded() ? HUD_SCALE.get() : 1.0D);
    }

    public static int[] computeAnchorBase(HudAnchor anchor, int screenW, int screenH) {
        if (anchor == null) {
            anchor = HudAnchor.ABOVE_HOTBAR;
        }
        return switch (anchor) {
            case BELOW_CROSSHAIR -> new int[]{screenW / 2, (screenH / 2) + 14};
            case TOP_CENTER -> new int[]{screenW / 2, 14};
            case BOTTOM_LEFT -> new int[]{64, screenH - 28};
            case BOTTOM_RIGHT -> new int[]{screenW - 64, screenH - 28};
            case ABOVE_HOTBAR, CUSTOM -> new int[]{screenW / 2, screenH - 74};
        };
    }
}
