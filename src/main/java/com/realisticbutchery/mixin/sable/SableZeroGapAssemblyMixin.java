package com.realisticbutchery.mixin.sable;

import com.realisticbutchery.client.compat.sable.SableClientButcheryController;
import dev.leo.sableplayerragdoll.mob.MobRagdollAssembly;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobRagdollAssembly.class, remap = false)
public abstract class SableZeroGapAssemblyMixin {
    @Inject(method = "isConverted", at = @At("HEAD"), cancellable = true, require = 0)
    private static void realisticbutchery$holdVisibleUntilFirstRagdollRender(
            Entity entity,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (entity != null && entity.level().isClientSide()
                && SableClientButcheryController.shouldKeepSourceVisible(entity)) {
            cir.setReturnValue(false);
        }
    }
}
