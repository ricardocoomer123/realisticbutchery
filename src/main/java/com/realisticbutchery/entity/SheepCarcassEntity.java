package com.realisticbutchery.entity;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.item.AnimalHeadItem;
import com.realisticbutchery.item.DeadCarcassItem;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Physical in-world ground carcass spawned where sheep die (or placed from {@code DEAD_SHEEP_CARCASS}).
 */
public class SheepCarcassEntity extends AbstractCarcassEntity {
    public SheepCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public CarcassSpecies getSpecies() {
        return CarcassSpecies.SHEEP;
    }

    @Override
    protected ItemStack createPickupStack() {
        return DeadCarcassItem.createStack(ModItems.DEAD_SHEEP_CARCASS.get(), isPrepared(), getWoolColor());
    }

    @Override
    protected void ejectSeveredItems(ServerLevel serverLevel, PartSpec part) {
        Vec3 anchor = part.getWorldCenter(this);
        boolean cooked = isSinged();

        switch (part.index) {
            case 0 -> launchPiece(serverLevel, anchor, AnimalHeadItem.createSheepHead(getWoolColor()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 1, 2 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_LAMB_SHOULDER.get() : ModItems.RAW_LAMB_SHOULDER.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 3, 4 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_LAMB_LEG.get() : ModItems.RAW_LAMB_LEG.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 5, 6, 7 -> launchPiece(serverLevel, anchor,
                    new ItemStack(cooked ? ModItems.COOKED_LAMB_RACK.get() : ModItems.RAW_LAMB_RACK.get()),
                    part.ejectLocalX, part.ejectLocalY, part.ejectLocalZ);
            case 8 -> {
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), -0.75F, 0.24F, 0.0F);
                launchPiece(serverLevel, anchor, new ItemStack(Items.BONE), 0.75F, 0.24F, 0.0F);
            }
            default -> {
            }
        }
    }
}
