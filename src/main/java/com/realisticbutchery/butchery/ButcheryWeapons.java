package com.realisticbutchery.butchery;

import com.realisticbutchery.item.ButcherKnifeItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;

/**
 * Classifies sharp weapons eligible for ground-carcass slicing (Butcher Knife,
 * vanilla and modded Swords, Axes, Tridents, and sharp-enchantable blades).
 */
public final class ButcheryWeapons {
    public enum WeaponKind {
        NONE,
        BUTCHER_KNIFE,
        SWORD,
        AXE,
        TRIDENT,
        OTHER_SHARP
    }

    private ButcheryWeapons() {
    }

    public static boolean isSharpWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ButcherKnifeItem
                || item instanceof SwordItem
                || item instanceof AxeItem
                || item instanceof TridentItem
                || stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE);
    }

    public static boolean isVanillaOrModdedSharpWeapon(ItemStack stack) {
        return isSharpWeapon(stack) && !(stack.getItem() instanceof ButcherKnifeItem);
    }

    public static WeaponKind classify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return WeaponKind.NONE;
        }
        Item item = stack.getItem();
        if (item instanceof ButcherKnifeItem) {
            return WeaponKind.BUTCHER_KNIFE;
        }
        if (item instanceof AxeItem || stack.is(ItemTags.AXES)) {
            return WeaponKind.AXE;
        }
        if (item instanceof TridentItem) {
            return WeaponKind.TRIDENT;
        }
        if (item instanceof SwordItem || stack.is(ItemTags.SWORDS)) {
            return WeaponKind.SWORD;
        }
        if (stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE)) {
            return WeaponKind.OTHER_SHARP;
        }
        return WeaponKind.NONE;
    }

    public static float getStrokeMultiplier(ItemStack stack) {
        WeaponKind kind = classify(stack);
        return switch (kind) {
            case BUTCHER_KNIFE -> 1.00F;
            case SWORD, OTHER_SHARP -> {
                if (stack.getItem() instanceof TieredItem tiered) {
                    float bonus = tiered.getTier().getAttackDamageBonus();
                    if (bonus <= 0.5F) {
                        yield 1.12F;
                    } else if (bonus <= 1.5F) {
                        yield 1.08F;
                    } else if (bonus <= 2.5F) {
                        yield 1.02F;
                    } else if (bonus <= 3.5F) {
                        yield 0.96F;
                    }
                    yield 0.90F;
                }
                yield 1.05F;
            }
            case AXE -> {
                if (stack.getItem() instanceof TieredItem tiered && tiered.getTier().getAttackDamageBonus() >= 3.0F) {
                    yield 0.98F;
                }
                yield 1.06F;
            }
            case TRIDENT -> 1.12F;
            case NONE -> 1.00F;
        };
    }

    public static float getRecoilMultiplier(ItemStack stack) {
        return switch (classify(stack)) {
            case AXE -> 1.20F;
            case BUTCHER_KNIFE -> 1.05F;
            default -> 1.00F;
        };
    }
}
