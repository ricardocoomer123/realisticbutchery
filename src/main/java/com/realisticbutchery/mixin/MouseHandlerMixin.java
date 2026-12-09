package com.realisticbutchery.mixin;

import com.realisticbutchery.client.ClientButcheryGestureController;
import com.realisticbutchery.client.compat.sable.SableClientCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects raw mouse movement from camera turning into the first-person Butcher Knife
 * gesture plane while holding Right-Click on a ground carcass.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void realisticbutchery$redirectMouseToKnife(double movementTime, CallbackInfo ci) {
        if (ClientButcheryGestureController.isCameraLocked(this.minecraft)) {
            ClientButcheryGestureController.consumeMouseDelta(this.minecraft, this.accumulatedDX, this.accumulatedDY);
            this.accumulatedDX = 0.0D;
            this.accumulatedDY = 0.0D;
            ci.cancel();
        } else if (SableClientCompat.isCameraLocked(this.minecraft)) {
            SableClientCompat.consumeMouseDelta(this.minecraft, this.accumulatedDX, this.accumulatedDY);
            this.accumulatedDX = 0.0D;
            this.accumulatedDY = 0.0D;
            ci.cancel();
        }
    }
}
