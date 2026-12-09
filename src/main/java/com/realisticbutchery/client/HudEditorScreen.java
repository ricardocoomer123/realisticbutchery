package com.realisticbutchery.client;

import com.realisticbutchery.config.ButcheryClientConfig;
import com.realisticbutchery.config.ButcheryClientConfig.HudAnchor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Interactive HUD layout editor opened via /butcheryhud.
 * Lets the player drag the body-part label anywhere on screen, cycle anchor presets,
 * adjust scale, toggle visibility/progress bar, and save directly to client config.
 */
public class HudEditorScreen extends Screen {
    private static final HudAnchor[] CYCLE_ANCHORS = {
            HudAnchor.ABOVE_HOTBAR,
            HudAnchor.BELOW_CROSSHAIR,
            HudAnchor.TOP_CENTER,
            HudAnchor.BOTTOM_LEFT,
            HudAnchor.BOTTOM_RIGHT
    };

    private HudAnchor anchor;
    private int offsetX;
    private int offsetY;
    private double scale;
    private boolean hudEnabled;
    private boolean showProgressBar;

    private boolean dragging;
    private double dragStartMouseX;
    private double dragStartMouseY;
    private int dragStartOffsetX;
    private int dragStartOffsetY;

    private Button anchorButton;
    private Button hudToggleButton;
    private Button barToggleButton;

    public HudEditorScreen() {
        super(Component.translatable("screen.realisticbutchery.hud_editor.title"));
        this.anchor = ButcheryClientConfig.getHudAnchor();
        this.offsetX = ButcheryClientConfig.getHudOffsetX();
        this.offsetY = ButcheryClientConfig.getHudOffsetY();
        this.scale = ButcheryClientConfig.getHudScale();
        this.hudEnabled = ButcheryClientConfig.isHudEnabled();
        this.showProgressBar = ButcheryClientConfig.isProgressBarEnabled();
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int row1Y = 24;
        int row2Y = 48;

        // Row 1: Anchor selector, Scale - / +, HUD toggle, Bar toggle
        this.anchorButton = this.addRenderableWidget(Button.builder(getAnchorButtonLabel(), btn -> {
            this.anchor = nextAnchor(this.anchor);
            this.offsetX = 0;
            this.offsetY = 0;
            this.anchorButton.setMessage(getAnchorButtonLabel());
        }).bounds(cx - 178, row1Y, 128, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("-"), btn -> adjustScale(-0.1D))
                .bounds(cx - 46, row1Y, 22, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("+"), btn -> adjustScale(0.1D))
                .bounds(cx - 22, row1Y, 22, 20).build());

        this.hudToggleButton = this.addRenderableWidget(Button.builder(getHudToggleLabel(), btn -> {
            this.hudEnabled = !this.hudEnabled;
            this.hudToggleButton.setMessage(getHudToggleLabel());
        }).bounds(cx + 4, row1Y, 84, 20).build());

        this.barToggleButton = this.addRenderableWidget(Button.builder(getBarToggleLabel(), btn -> {
            this.showProgressBar = !this.showProgressBar;
            this.barToggleButton.setMessage(getBarToggleLabel());
        }).bounds(cx + 92, row1Y, 86, 20).build());

        // Row 2: Reset, Save & Close, Cancel
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.realisticbutchery.hud_editor.reset"),
                btn -> resetWorkingValues()
        ).bounds(cx - 122, row2Y, 72, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.realisticbutchery.hud_editor.save"),
                btn -> {
                    saveToConfig();
                    this.onClose();
                }
        ).bounds(cx - 44, row2Y, 96, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.realisticbutchery.hud_editor.cancel"),
                btn -> this.onClose()
        ).bounds(cx + 58, row2Y, 64, 20).build());
    }

    private HudAnchor nextAnchor(HudAnchor current) {
        for (int i = 0; i < CYCLE_ANCHORS.length; i++) {
            if (CYCLE_ANCHORS[i] == current) {
                return CYCLE_ANCHORS[(i + 1) % CYCLE_ANCHORS.length];
            }
        }
        return HudAnchor.ABOVE_HOTBAR;
    }

    private Component getAnchorButtonLabel() {
        return Component.translatable("screen.realisticbutchery.hud_editor.anchor", formatAnchorName(this.anchor));
    }

    private String formatAnchorName(HudAnchor a) {
        return switch (a) {
            case ABOVE_HOTBAR -> "Above Hotbar";
            case BELOW_CROSSHAIR -> "Crosshair";
            case TOP_CENTER -> "Top Center";
            case BOTTOM_LEFT -> "Bottom Left";
            case BOTTOM_RIGHT -> "Bottom Right";
            case CUSTOM -> "Custom";
        };
    }

    private Component getHudToggleLabel() {
        return Component.translatable(this.hudEnabled
                ? "screen.realisticbutchery.hud_editor.hud_on"
                : "screen.realisticbutchery.hud_editor.hud_off");
    }

    private Component getBarToggleLabel() {
        return Component.translatable(this.showProgressBar
                ? "screen.realisticbutchery.hud_editor.bar_on"
                : "screen.realisticbutchery.hud_editor.bar_off");
    }

    private void adjustScale(double delta) {
        double next = Mth.clamp(this.scale + delta, 0.5D, 3.0D);
        this.scale = Math.round(next * 10.0D) / 10.0D;
    }

    private void resetWorkingValues() {
        this.anchor = HudAnchor.ABOVE_HOTBAR;
        this.offsetX = 0;
        this.offsetY = 0;
        this.scale = 1.0D;
        this.hudEnabled = true;
        this.showProgressBar = true;
        if (this.anchorButton != null) {
            this.anchorButton.setMessage(getAnchorButtonLabel());
        }
        if (this.hudToggleButton != null) {
            this.hudToggleButton.setMessage(getHudToggleLabel());
        }
        if (this.barToggleButton != null) {
            this.barToggleButton.setMessage(getBarToggleLabel());
        }
    }

    private void saveToConfig() {
        ButcheryClientConfig.HUD_ENABLED.set(this.hudEnabled);
        ButcheryClientConfig.HUD_SHOW_PROGRESS_BAR.set(this.showProgressBar);
        ButcheryClientConfig.HUD_ANCHOR.set(this.anchor);
        ButcheryClientConfig.HUD_OFFSET_X.set(Mth.clamp(this.offsetX, -1000, 1000));
        ButcheryClientConfig.HUD_OFFSET_Y.set(Mth.clamp(this.offsetY, -1000, 1000));
        ButcheryClientConfig.HUD_SCALE.set(Mth.clamp(this.scale, 0.5D, 3.0D));
        ButcheryClientConfig.SPEC.save();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        // Faint hotbar guide at bottom center so positioning above the hotbar is exact
        int hotbarLeft = (this.width / 2) - 91;
        int hotbarTop = this.height - 22;
        graphics.fill(hotbarLeft, hotbarTop, hotbarLeft + 182, this.height, 0x33FFFFFF);
        graphics.renderOutline(hotbarLeft, hotbarTop, 182, 22, 0x66EAE2DA);

        // Faint crosshair center mark
        int scx = this.width / 2;
        int scy = this.height / 2;
        graphics.fill(scx - 4, scy, scx + 5, scy + 1, 0x44FFFFFF);
        graphics.fill(scx, scy - 4, scx + 1, scy + 5, 0x44FFFFFF);

        // Compute live HUD preview coordinates matching ClientButcheryHud
        int[] base = ButcheryClientConfig.computeAnchorBase(this.anchor, this.width, this.height);
        int previewX = Mth.clamp(base[0] + this.offsetX, 8, this.width - 8);
        int previewY = Mth.clamp(base[1] + this.offsetY, 4, this.height - 20);

        String sampleLabel = Component.translatable("prep.realisticbutchery.hide_shoulder").getString();
        int textW = this.font.width(sampleLabel);
        int barW = 54;
        int boxHalfW = Math.max(textW / 2, barW / 2) + 6;
        int boxH = this.showProgressBar ? 20 : 14;
        float s = (float) this.scale;

        graphics.pose().pushPose();
        graphics.pose().translate(previewX, previewY, 0.0F);
        graphics.pose().scale(s, s, 1.0F);

        int frameCol = this.dragging ? 0xDDFFD25A : 0x88EAE2DA;
        graphics.fill(-boxHalfW, -4, boxHalfW, boxH, 0x44101010);
        graphics.renderOutline(-boxHalfW, -4, boxHalfW * 2, boxH + 4, frameCol);

        int textRgb = this.hudEnabled ? 0xFFFFF2CC : 0x77999999;
        graphics.drawString(this.font, sampleLabel, -textW / 2, 0, textRgb, true);

        if (this.showProgressBar) {
            int barX = -barW / 2;
            int barY = 11;
            int barBgAlpha = this.hudEnabled ? 0xA5000000 : 0x55000000;
            int barFillCol = this.hudEnabled ? 0xFFF2C45A : 0x77777777;
            graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + 3, barBgAlpha);
            int fillW = Math.round(barW * 0.62F);
            graphics.fill(barX, barY, barX + fillW, barY + 2, barFillCol);
        }

        graphics.pose().popPose();

        // Status & instructions banner at top
        graphics.drawCenteredString(this.font, this.title, scx, 8, 0xFFFFE8B8);
        String stats = String.format(
                "Offset: (%d, %d)   Scale: %.1fx   |   Drag anywhere to move, Scroll to resize",
                this.offsetX, this.offsetY, this.scale);
        graphics.drawCenteredString(this.font, stats, scx, 73, 0xFFD8D0C5);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            this.dragging = true;
            this.dragStartMouseX = mouseX;
            this.dragStartMouseY = mouseY;
            this.dragStartOffsetX = this.offsetX;
            this.dragStartOffsetY = this.offsetY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging && button == 0) {
            this.offsetX = Mth.clamp(this.dragStartOffsetX + (int) Math.round(mouseX - this.dragStartMouseX), -1000, 1000);
            this.offsetY = Mth.clamp(this.dragStartOffsetY + (int) Math.round(mouseY - this.dragStartMouseY), -1000, 1000);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.dragging) {
            this.dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D) {
            adjustScale(scrollY > 0.0D ? 0.1D : -0.1D);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
