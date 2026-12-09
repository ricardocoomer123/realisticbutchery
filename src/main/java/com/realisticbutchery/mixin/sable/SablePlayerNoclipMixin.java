package com.realisticbutchery.mixin.sable;

import dev.leo.sableplayerragdoll.mob.block.MobRagdollPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents Sable ragdoll part blocks from physically colliding with or launching players
 * while preserving full terrain physics (via {@code getSubLevelCollisionShape}) and
 * crosshair/butchery raycast outlines (via {@code getShape}).
 */
@Mixin(value = MobRagdollPartBlock.class, remap = false)
public abstract class SablePlayerNoclipMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void realisticbutchery$noclipPlayers(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context,
            CallbackInfoReturnable<VoxelShape> cir
    ) {
        if (context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof Player) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
