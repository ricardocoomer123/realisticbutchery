package com.realisticbutchery.item;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * Placement item for large animal carcasses (Pig, Cow, Sheep), preserving preparation state and wool color.
 */
public class DeadCarcassItem extends Item {
    private static final String TAG_PREPARED = "Prepared";
    private static final String TAG_WOOL_COLOR = "WoolColor";

    private final Supplier<? extends EntityType<? extends AbstractCarcassEntity>> entityTypeSupplier;
    private final CarcassSpecies species;

    public DeadCarcassItem(
            Supplier<? extends EntityType<? extends AbstractCarcassEntity>> entityTypeSupplier,
            CarcassSpecies species,
            Properties properties
    ) {
        super(properties);
        this.entityTypeSupplier = entityTypeSupplier;
        this.species = species;
    }

    public static ItemStack createStack(Item item, boolean prepared, DyeColor woolColor) {
        ItemStack stack = new ItemStack(item);
        if (prepared || woolColor != null) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                if (prepared) {
                    tag.putBoolean(TAG_PREPARED, true);
                }
                if (woolColor != null) {
                    tag.putInt(TAG_WOOL_COLOR, woolColor.getId());
                }
            });
        }
        return stack;
    }

    public static boolean isPrepared(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        CompoundTag tag = data.copyTag();
        return tag.getBoolean(TAG_PREPARED);
    }

    public static DyeColor getWoolColor(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return DyeColor.WHITE;
        }
        CompoundTag tag = data.copyTag();
        return tag.contains(TAG_WOOL_COLOR) ? DyeColor.byId(tag.getInt(TAG_WOOL_COLOR)) : DyeColor.WHITE;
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
            AbstractCarcassEntity carcass = this.entityTypeSupplier.get().create(serverLevel);
            if (carcass == null) {
                return InteractionResult.FAIL;
            }
            ItemStack stack = context.getItemInHand();
            float yaw = player != null ? player.getYRot() : 0.0F;
            carcass.moveTo(spawnX, spawnY, spawnZ, yaw, 0.0F);
            if (this.species.hasPrepStage()) {
                carcass.setPreparedState(isPrepared(stack));
            }
            if (this.species == CarcassSpecies.SHEEP) {
                carcass.setWoolColor(getWoolColor(stack));
            }
            serverLevel.addFreshEntity(carcass);

            float pitch = Mth.clamp(1.05F / this.species.massScale, 0.55F, 1.05F);
            level.playSound(null, spawnX, spawnY, spawnZ, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.NEUTRAL,
                    0.65F, pitch);
            level.playSound(null, spawnX, spawnY, spawnZ, SoundEvents.SOUL_SAND_FALL, SoundSource.NEUTRAL,
                    Math.min(0.9F, 0.45F * this.species.massScale), pitch);

            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        if (this.species == CarcassSpecies.COW && isPrepared(stack)) {
            tooltipComponents.add(Component.translatable("tooltip.realisticbutchery.skinned").withStyle(ChatFormatting.GRAY));
        } else if (this.species == CarcassSpecies.SHEEP) {
            if (isPrepared(stack)) {
                tooltipComponents.add(Component.translatable("tooltip.realisticbutchery.sheared").withStyle(ChatFormatting.GRAY));
            } else {
                DyeColor color = getWoolColor(stack);
                tooltipComponents.add(Component.translatable("tooltip.realisticbutchery.wool_color",
                        Component.translatable("color.minecraft." + color.getName())).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
