package com.realisticbutchery.item;

import com.realisticbutchery.entity.ChickenCarcassEntity;
import com.realisticbutchery.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Carcass item that places a physical {@link ChickenCarcassEntity} onto the ground when right-clicked on a block.
 */
public class DeadChickenCarcassItem extends Item {
    private final boolean plucked;

    public DeadChickenCarcassItem(boolean plucked, Properties properties) {
        super(properties);
        this.plucked = plucked;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        Direction face = context.getClickedFace();
        Vec3 clickLoc = context.getClickLocation();

        double spawnX;
        double spawnY;
        double spawnZ;
        if (face == Direction.UP) {
            spawnX = clickLoc.x;
            spawnY = clickLoc.y + 0.02D;
            spawnZ = clickLoc.z;
        } else {
            BlockPos targetPos = context.getClickedPos().relative(face);
            spawnX = targetPos.getX() + 0.5D;
            spawnY = targetPos.getY() + 0.05D;
            spawnZ = targetPos.getZ() + 0.5D;
        }

        if (level instanceof ServerLevel serverLevel) {
            ChickenCarcassEntity carcass = ModEntities.CHICKEN_CARCASS.get().create(serverLevel);
            if (carcass == null) {
                return InteractionResult.FAIL;
            }
            float yaw = player != null ? player.getYRot() : 0.0F;
            carcass.moveTo(spawnX, spawnY, spawnZ, yaw, 0.0F);
            carcass.setPluckedState(this.plucked);
            serverLevel.addFreshEntity(carcass);

            level.playSound(null, spawnX, spawnY, spawnZ, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.NEUTRAL, 0.55F, 0.9F);
            level.playSound(null, spawnX, spawnY, spawnZ, SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 0.65F, 1.05F);

            ItemStack stack = context.getItemInHand();
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
