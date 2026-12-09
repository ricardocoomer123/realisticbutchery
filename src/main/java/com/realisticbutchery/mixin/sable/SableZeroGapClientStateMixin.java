package com.realisticbutchery.mixin.sable;

import com.realisticbutchery.client.compat.sable.SableClientButcheryController;
import dev.leo.sableplayerragdoll.mob.client.MobRagdollClientState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobRagdollClientState.class, remap = false)
public abstract class SableZeroGapClientStateMixin {
    @Inject(method = "isDeathPending", at = @At("HEAD"), cancellable = true, require = 0)
    private static void realisticbutchery$suppressDeathTiltDuringHandoff(
            Entity entity,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SableClientButcheryController.shouldKeepSourceVisible(entity)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isHidden", at = @At("HEAD"), cancellable = true, require = 0)
    private static void realisticbutchery$preventPrematureHide(
            Entity entity,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SableClientButcheryController.shouldKeepSourceVisible(entity)) {
            cir.setReturnValue(false);
        }
    }
}
