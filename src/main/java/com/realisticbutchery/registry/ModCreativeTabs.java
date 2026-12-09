package com.realisticbutchery.registry;

import com.realisticbutchery.RealisticButcheryMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RealisticButcheryMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> REALISTIC_BUTCHERY_TAB =
            CREATIVE_MODE_TABS.register("realistic_butchery", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.realisticbutchery"))
                    .icon(() -> new ItemStack(ModItems.BUTCHER_KNIFE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BUTCHER_KNIFE.get());

                        // Chicken
                        output.accept(ModItems.DEAD_CHICKEN_CARCASS.get());
                        output.accept(ModItems.PLUCKED_CHICKEN.get());
                        output.accept(ModItems.CHICKEN_HEAD.get());
                        output.accept(ModItems.RAW_CHICKEN_WING.get());
                        output.accept(ModItems.RAW_CHICKEN_LEG.get());
                        output.accept(ModItems.RAW_CHICKEN_BREAST.get());
                        output.accept(ModItems.COOKED_CHICKEN_WING.get());
                        output.accept(ModItems.COOKED_CHICKEN_LEG.get());
                        output.accept(ModItems.COOKED_CHICKEN_BREAST.get());
                        output.accept(ModItems.WHOLE_ROAST_CHICKEN.get());

                        // Pig
                        output.accept(ModItems.DEAD_PIG_CARCASS.get());
                        output.accept(ModItems.PIG_HEAD.get());
                        output.accept(ModItems.RAW_PORK_SHOULDER.get());
                        output.accept(ModItems.RAW_PORK_HAM.get());
                        output.accept(ModItems.RAW_PORK_RIBS.get());
                        output.accept(ModItems.RAW_PORK_LOIN.get());
                        output.accept(ModItems.COOKED_PORK_SHOULDER.get());
                        output.accept(ModItems.COOKED_PORK_HAM.get());
                        output.accept(ModItems.COOKED_PORK_RIBS.get());
                        output.accept(ModItems.COOKED_PORK_LOIN.get());

                        // Cow
                        output.accept(ModItems.DEAD_COW_CARCASS.get());
                        output.accept(ModItems.COW_HEAD.get());
                        output.accept(ModItems.RAW_BEEF_CHUCK.get());
                        output.accept(ModItems.RAW_BEEF_SHANK.get());
                        output.accept(ModItems.RAW_BEEF_RIBS.get());
                        output.accept(ModItems.RAW_BEEF_RIBEYE.get());
                        output.accept(ModItems.COOKED_BEEF_CHUCK.get());
                        output.accept(ModItems.COOKED_BEEF_SHANK.get());
                        output.accept(ModItems.COOKED_BEEF_RIBS.get());
                        output.accept(ModItems.COOKED_BEEF_RIBEYE.get());

                        // Sheep
                        output.accept(ModItems.DEAD_SHEEP_CARCASS.get());
                        output.accept(ModItems.SHEEP_HEAD.get());
                        output.accept(ModItems.RAW_LAMB_SHOULDER.get());
                        output.accept(ModItems.RAW_LAMB_LEG.get());
                        output.accept(ModItems.RAW_LAMB_RACK.get());
                        output.accept(ModItems.COOKED_LAMB_SHOULDER.get());
                        output.accept(ModItems.COOKED_LAMB_LEG.get());
                        output.accept(ModItems.COOKED_LAMB_RACK.get());

                        // Villager
                        output.accept(ModItems.RAW_VILLAGER_MEAT.get());
                        output.accept(ModItems.COOKED_VILLAGER_MEAT.get());
                        output.accept(ModItems.RAW_VILLAGER_RIBS.get());
                        output.accept(ModItems.COOKED_VILLAGER_RIBS.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
