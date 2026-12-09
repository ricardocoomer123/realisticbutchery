package com.realisticbutchery.item;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Severed animal head item that can be equipped in the player's helmet slot,
 * replacing the wearer's head with the actual 1:1 in-game animal head model.
 */
public class AnimalHeadItem extends Item implements Equipable {
    private static final String TAG_WOOL_COLOR = "WoolColor";
    private final CarcassSpecies species;

    public AnimalHeadItem(CarcassSpecies species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public CarcassSpecies getSpecies() {
        return this.species;
    }

    public static ItemStack createSheepHead(DyeColor woolColor) {
        ItemStack stack = new ItemStack(ModItems.SHEEP_HEAD.get());
        if (woolColor != null && woolColor != DyeColor.WHITE) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_WOOL_COLOR, woolColor.getId()));
        }
        return stack;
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
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getCount() > 1) {
            if (player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                if (!level.isClientSide) {
                    player.setItemSlot(EquipmentSlot.HEAD, held.copyWithCount(1));
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                }
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        this.getEquipSound().value(), player.getSoundSource(), 1.0F, 1.0F);
                return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
            }
            return InteractionResultHolder.pass(held);
        }
        return this.swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.realisticbutchery.wearable_head").withStyle(ChatFormatting.GRAY));
        if (this.species == CarcassSpecies.SHEEP) {
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if (data != null && data.copyTag().contains(TAG_WOOL_COLOR)) {
                DyeColor color = getWoolColor(stack);
                tooltipComponents.add(Component.translatable("tooltip.realisticbutchery.wool_color",
                        Component.translatable("color.minecraft." + color.getName())).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
