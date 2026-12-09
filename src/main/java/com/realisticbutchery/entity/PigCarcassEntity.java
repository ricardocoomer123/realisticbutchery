package com.realisticbutchery.entity;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.item.DeadCarcassItem;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Physical in-world ground carcass spawned where pigs die (or placed from {@code DEAD_PIG_CARCASS}).
 */
public class PigCarcassEntity extends AbstractCarcassEntity {
    public PigCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public CarcassSpecies getSpecies() {
        return CarcassSpecies.PIG;
    }

    @Override
    protected ItemStack createPickupStack() {
        return DeadCarcassItem.createStack(ModItems.DEAD_PIG_CARCASS.get(), isPrepared(), null);
    }

    @Override
    protected void ejectSeveredItems(ServerLevel serverLevel, PartSpec part) {
        Vec3 anchor = part.getWorldCenter(this);
        boolean cooked = isSinged();

        switch (part.index) {
            case 0 -> launchPiece(serverLevel, anchor, new ItemStack(ModItems.PIG_HEAD.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 1, 2 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_PORK_SHOULDER.get() : ModItems.RAW_PORK_SHOULDER.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 3, 4 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_PORK_HAM.get() : ModItems.RAW_PORK_HAM.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 5, 6 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_PORK_RIBS.get() : ModItems.RAW_PORK_RIBS.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 7 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_PORK_LOIN.get() : ModItems.RAW_PORK_LOIN.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 8 -> {
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), -0.75F, 0.24F, -0.25F);
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), 0.75F, 0.24F, 0.25F);
                launchPiece(serverLevel, anchor,
                        new ItemStack(cooked ? ModItems.COOKED_PORK_LOIN.get() : ModItems.RAW_PORK_LOIN.get()),
                        0.0F, 0.28F, 0.0F);
            }
            default -> {
            }
        }
    }
}
