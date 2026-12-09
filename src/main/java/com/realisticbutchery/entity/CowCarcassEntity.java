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
 * Physical in-world ground carcass spawned where cows die (or placed from {@code DEAD_COW_CARCASS}).
 */
public class CowCarcassEntity extends AbstractCarcassEntity {
    public CowCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public CarcassSpecies getSpecies() {
        return CarcassSpecies.COW;
    }

    @Override
    protected ItemStack createPickupStack() {
        return DeadCarcassItem.createStack(ModItems.DEAD_COW_CARCASS.get(), isPrepared(), null);
    }

    @Override
    protected void ejectSeveredItems(ServerLevel serverLevel, PartSpec part) {
        Vec3 anchor = part.getWorldCenter(this);
        boolean cooked = isSinged();

        switch (part.index) {
            case 0 -> launchPiece(serverLevel, anchor, new ItemStack(ModItems.COW_HEAD.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 1, 2 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_BEEF_CHUCK.get() : ModItems.RAW_BEEF_CHUCK.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 3, 4 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_BEEF_SHANK.get() : ModItems.RAW_BEEF_SHANK.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 5, 6 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBS.get() : ModItems.RAW_BEEF_RIBS.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 7 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBEYE.get() : ModItems.RAW_BEEF_RIBEYE.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 8 -> {
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), -0.80F, 0.25F, -0.30F);
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), 0.80F, 0.25F, 0.30F);
                launchPiece(serverLevel, anchor,
                        new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBEYE.get() : ModItems.RAW_BEEF_RIBEYE.get()),
                        0.0F, 0.30F, 0.0F);
            }
            default -> {
            }
        }
    }
}
