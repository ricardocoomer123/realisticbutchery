package com.realisticbutchery.entity;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Physical in-world ground carcass spawned where chickens die (or placed from {@code DeadChickenCarcassItem}).
 * Supports targeted 5-tuft feather plucking, free-order anatomical slicing with the Butcher Knife,
 * gravity, water floating, and fire-singed cooked drops.
 */
public class ChickenCarcassEntity extends AbstractCarcassEntity {
    public ChickenCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public CarcassSpecies getSpecies() {
        return CarcassSpecies.CHICKEN;
    }

    @Override
    protected ItemStack createPickupStack() {
        return new ItemStack(isPrepared() ? ModItems.PLUCKED_CHICKEN.get() : ModItems.DEAD_CHICKEN_CARCASS.get());
    }

    @Override
    protected void ejectSeveredItems(ServerLevel serverLevel, PartSpec part) {
        Vec3 anchor = part.getWorldCenter(this);
        boolean cooked = isSinged();

        switch (part.index) {
            case 0 -> launchPiece(serverLevel, anchor, new ItemStack(ModItems.CHICKEN_HEAD.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 1, 2 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_CHICKEN_WING.get() : ModItems.RAW_CHICKEN_WING.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 3, 4 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_CHICKEN_LEG.get() : ModItems.RAW_CHICKEN_LEG.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 5, 6 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_CHICKEN_BREAST.get() : ModItems.RAW_CHICKEN_BREAST.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 7 -> {
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), -0.55F, 0.22F, 0.0F);
                launchPiece(serverLevel, anchor,
                        new ItemStack(cooked ? ModItems.COOKED_CHICKEN_BREAST.get() : ModItems.RAW_CHICKEN_BREAST.get()),
                        0.55F, 0.24F, 0.0F);
            }
            default -> {
            }
        }
    }

    public boolean isPlucked() {
        return isPrepared();
    }

    public void setPluckedState(boolean plucked) {
        setPreparedState(plucked);
    }
}
