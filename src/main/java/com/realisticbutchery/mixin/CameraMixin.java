package com.realisticbutchery.mixin;

import com.realisticbutchery.client.CinematicButcheryCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies smooth Cinematic Interactions workstation camera framing when actively
 * cutting, skinning, plucking, shearing, or turning over a carcass.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot, float roll);

    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract float getXRot();

    @Shadow
    public abstract float getRoll();

    @Inject(method = "setup", at = @At("TAIL"))
    private void realisticbutchery$applyCinematicCamera(
            BlockGetter level,
            Entity entity,
            boolean detached,
            boolean thirdPersonReverse,
            float partialTickTime,
            CallbackInfo ci
    ) {
        if (detached || entity != Minecraft.getInstance().player) {
            return;
        }
        CinematicButcheryCamera.CameraPose pose = CinematicButcheryCamera.applyToCamera(
                level,
                entity,
                this.getPosition(),
                this.getYRot(),
                this.getXRot(),
                this.getRoll(),
                partialTickTime
        );
        if (pose != null) {
            this.setPosition(pose.position());
            this.setRotation(pose.yaw(), pose.pitch(), pose.roll());
        }
    }
}
