package com.realisticbutchery.registry;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.item.AnimalHeadItem;
import com.realisticbutchery.item.ButcherKnifeItem;
import com.realisticbutchery.item.DeadCarcassItem;
import com.realisticbutchery.item.DeadChickenCarcassItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RealisticButcheryMod.MOD_ID);

    private static FoodProperties rawPoultry(int nutrition, float saturation) {
        return new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600, 0), 0.3F)
                .build();
    }

    private static FoodProperties cookedPoultry(int nutrition, float saturation, boolean fast) {
        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation);
        if (fast) {
            builder.fast();
        }
        return builder.build();
    }

    private static FoodProperties rawRedMeat(int nutrition, float saturation) {
        return new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .build();
    }

    private static FoodProperties cookedRedMeat(int nutrition, float saturation) {
        return new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .build();
    }

    public static final DeferredItem<ButcherKnifeItem> BUTCHER_KNIFE = ITEMS.register(
            "butcher_knife",
            () -> new ButcherKnifeItem(
                    Tiers.IRON,
                    new Item.Properties()
                            .attributes(SwordItem.createAttributes(Tiers.IRON, 2, -2.6F))
                            .durability(250)
            )
    );

    // Chicken items
    public static final DeferredItem<DeadChickenCarcassItem> DEAD_CHICKEN_CARCASS = ITEMS.register(
            "dead_chicken_carcass",
            () -> new DeadChickenCarcassItem(false, new Item.Properties().stacksTo(16))
    );

    public static final DeferredItem<DeadChickenCarcassItem> PLUCKED_CHICKEN = ITEMS.register(
            "plucked_chicken",
            () -> new DeadChickenCarcassItem(true, new Item.Properties().stacksTo(16).food(rawPoultry(2, 0.3F)))
    );

    public static final DeferredItem<AnimalHeadItem> CHICKEN_HEAD = ITEMS.register(
            "chicken_head",
            () -> new AnimalHeadItem(CarcassSpecies.CHICKEN, new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> RAW_CHICKEN_WING = ITEMS.register(
            "raw_chicken_wing",
            () -> new Item(new Item.Properties().food(rawPoultry(1, 0.2F)))
    );

    public static final DeferredItem<Item> RAW_CHICKEN_LEG = ITEMS.register(
            "raw_chicken_leg",
            () -> new Item(new Item.Properties().food(rawPoultry(2, 0.3F)))
    );

    public static final DeferredItem<Item> RAW_CHICKEN_BREAST = ITEMS.register(
            "raw_chicken_breast",
            () -> new Item(new Item.Properties().food(rawPoultry(2, 0.3F)))
    );

    public static final DeferredItem<Item> COOKED_CHICKEN_WING = ITEMS.register(
            "cooked_chicken_wing",
            () -> new Item(new Item.Properties().food(cookedPoultry(4, 0.6F, true)))
    );

    public static final DeferredItem<Item> COOKED_CHICKEN_LEG = ITEMS.register(
            "cooked_chicken_leg",
            () -> new Item(new Item.Properties().food(cookedPoultry(5, 0.65F, false)))
    );

    public static final DeferredItem<Item> COOKED_CHICKEN_BREAST = ITEMS.register(
            "cooked_chicken_breast",
            () -> new Item(new Item.Properties().food(cookedPoultry(6, 0.75F, false)))
    );

    public static final DeferredItem<BlockItem> WHOLE_ROAST_CHICKEN = ITEMS.register(
            "whole_roast_chicken",
            () -> new BlockItem(ModBlocks.WHOLE_ROAST_CHICKEN.get(), new Item.Properties().stacksTo(1))
    );

    // Pig items
    public static final DeferredItem<DeadCarcassItem> DEAD_PIG_CARCASS = ITEMS.register(
            "dead_pig_carcass",
            () -> new DeadCarcassItem(ModEntities.PIG_CARCASS, CarcassSpecies.PIG, new Item.Properties().stacksTo(8))
    );

    public static final DeferredItem<AnimalHeadItem> PIG_HEAD = ITEMS.register(
            "pig_head",
            () -> new AnimalHeadItem(CarcassSpecies.PIG, new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> RAW_PORK_RIBS = ITEMS.register(
            "raw_pork_ribs",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.35F)))
    );

    public static final DeferredItem<Item> COOKED_PORK_RIBS = ITEMS.register(
            "cooked_pork_ribs",
            () -> new Item(new Item.Properties().food(cookedRedMeat(7, 0.8F)))
    );

    public static final DeferredItem<Item> RAW_PORK_SHOULDER = ITEMS.register(
            "raw_pork_shoulder",
            () -> new Item(new Item.Properties().food(rawRedMeat(2, 0.3F)))
    );

    public static final DeferredItem<Item> RAW_PORK_HAM = ITEMS.register(
            "raw_pork_ham",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.35F)))
    );

    public static final DeferredItem<Item> RAW_PORK_LOIN = ITEMS.register(
            "raw_pork_loin",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.4F)))
    );

    public static final DeferredItem<Item> COOKED_PORK_SHOULDER = ITEMS.register(
            "cooked_pork_shoulder",
            () -> new Item(new Item.Properties().food(cookedRedMeat(6, 0.7F)))
    );

    public static final DeferredItem<Item> COOKED_PORK_HAM = ITEMS.register(
            "cooked_pork_ham",
            () -> new Item(new Item.Properties().food(cookedRedMeat(7, 0.8F)))
    );

    public static final DeferredItem<Item> COOKED_PORK_LOIN = ITEMS.register(
            "cooked_pork_loin",
            () -> new Item(new Item.Properties().food(cookedRedMeat(8, 0.85F)))
    );

    // Cow items
    public static final DeferredItem<DeadCarcassItem> DEAD_COW_CARCASS = ITEMS.register(
            "dead_cow_carcass",
            () -> new DeadCarcassItem(ModEntities.COW_CARCASS, CarcassSpecies.COW, new Item.Properties().stacksTo(4))
    );

    public static final DeferredItem<AnimalHeadItem> COW_HEAD = ITEMS.register(
            "cow_head",
            () -> new AnimalHeadItem(CarcassSpecies.COW, new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> RAW_BEEF_RIBS = ITEMS.register(
            "raw_beef_ribs",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.4F)))
    );

    public static final DeferredItem<Item> COOKED_BEEF_RIBS = ITEMS.register(
            "cooked_beef_ribs",
            () -> new Item(new Item.Properties().food(cookedRedMeat(8, 0.85F)))
    );

    public static final DeferredItem<Item> RAW_BEEF_CHUCK = ITEMS.register(
            "raw_beef_chuck",
            () -> new Item(new Item.Properties().food(rawRedMeat(2, 0.3F)))
    );

    public static final DeferredItem<Item> RAW_BEEF_SHANK = ITEMS.register(
            "raw_beef_shank",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.35F)))
    );

    public static final DeferredItem<Item> RAW_BEEF_RIBEYE = ITEMS.register(
            "raw_beef_ribeye",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.45F)))
    );

    public static final DeferredItem<Item> COOKED_BEEF_CHUCK = ITEMS.register(
            "cooked_beef_chuck",
            () -> new Item(new Item.Properties().food(cookedRedMeat(6, 0.75F)))
    );

    public static final DeferredItem<Item> COOKED_BEEF_SHANK = ITEMS.register(
            "cooked_beef_shank",
            () -> new Item(new Item.Properties().food(cookedRedMeat(7, 0.8F)))
    );

    public static final DeferredItem<Item> COOKED_BEEF_RIBEYE = ITEMS.register(
            "cooked_beef_ribeye",
            () -> new Item(new Item.Properties().food(cookedRedMeat(9, 0.9F)))
    );

    // Sheep items
    public static final DeferredItem<DeadCarcassItem> DEAD_SHEEP_CARCASS = ITEMS.register(
            "dead_sheep_carcass",
            () -> new DeadCarcassItem(ModEntities.SHEEP_CARCASS, CarcassSpecies.SHEEP, new Item.Properties().stacksTo(8))
    );

    public static final DeferredItem<AnimalHeadItem> SHEEP_HEAD = ITEMS.register(
            "sheep_head",
            () -> new AnimalHeadItem(CarcassSpecies.SHEEP, new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> RAW_LAMB_SHOULDER = ITEMS.register(
            "raw_lamb_shoulder",
            () -> new Item(new Item.Properties().food(rawRedMeat(2, 0.3F)))
    );

    public static final DeferredItem<Item> RAW_LAMB_LEG = ITEMS.register(
            "raw_lamb_leg",
            () -> new Item(new Item.Properties().food(rawRedMeat(2, 0.35F)))
    );

    public static final DeferredItem<Item> RAW_LAMB_RACK = ITEMS.register(
            "raw_lamb_rack",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.4F)))
    );

    public static final DeferredItem<Item> COOKED_LAMB_SHOULDER = ITEMS.register(
            "cooked_lamb_shoulder",
            () -> new Item(new Item.Properties().food(cookedRedMeat(5, 0.7F)))
    );

    public static final DeferredItem<Item> COOKED_LAMB_LEG = ITEMS.register(
            "cooked_lamb_leg",
            () -> new Item(new Item.Properties().food(cookedRedMeat(6, 0.75F)))
    );

    public static final DeferredItem<Item> COOKED_LAMB_RACK = ITEMS.register(
            "cooked_lamb_rack",
            () -> new Item(new Item.Properties().food(cookedRedMeat(7, 0.85F)))
    );

    // Villager items
    public static final DeferredItem<Item> RAW_VILLAGER_MEAT = ITEMS.register(
            "raw_villager_meat",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.35F)))
    );

    public static final DeferredItem<Item> COOKED_VILLAGER_MEAT = ITEMS.register(
            "cooked_villager_meat",
            () -> new Item(new Item.Properties().food(cookedRedMeat(8, 0.85F)))
    );

    public static final DeferredItem<Item> RAW_VILLAGER_RIBS = ITEMS.register(
            "raw_villager_ribs",
            () -> new Item(new Item.Properties().food(rawRedMeat(3, 0.40F)))
    );

    public static final DeferredItem<Item> COOKED_VILLAGER_RIBS = ITEMS.register(
            "cooked_villager_ribs",
            () -> new Item(new Item.Properties().food(cookedRedMeat(8, 0.85F)))
    );

    private ModItems() {
    }
}
