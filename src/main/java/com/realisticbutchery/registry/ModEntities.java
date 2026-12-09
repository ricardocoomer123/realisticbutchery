package com.realisticbutchery.registry;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.entity.ChickenCarcassEntity;
import com.realisticbutchery.entity.CowCarcassEntity;
import com.realisticbutchery.entity.PigCarcassEntity;
import com.realisticbutchery.entity.SheepCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, RealisticButcheryMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ChickenCarcassEntity>> CHICKEN_CARCASS =
            ENTITY_TYPES.register(
                    "chicken_carcass",
                    () -> EntityType.Builder.<ChickenCarcassEntity>of(ChickenCarcassEntity::new, MobCategory.MISC)
                            .sized(CarcassSpecies.CHICKEN.entityWidth, CarcassSpecies.CHICKEN.entityHeight)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("chicken_carcass")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<PigCarcassEntity>> PIG_CARCASS =
            ENTITY_TYPES.register(
                    "pig_carcass",
                    () -> EntityType.Builder.<PigCarcassEntity>of(PigCarcassEntity::new, MobCategory.MISC)
                            .sized(CarcassSpecies.PIG.entityWidth, CarcassSpecies.PIG.entityHeight)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("pig_carcass")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<CowCarcassEntity>> COW_CARCASS =
            ENTITY_TYPES.register(
                    "cow_carcass",
                    () -> EntityType.Builder.<CowCarcassEntity>of(CowCarcassEntity::new, MobCategory.MISC)
                            .sized(CarcassSpecies.COW.entityWidth, CarcassSpecies.COW.entityHeight)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("cow_carcass")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<SheepCarcassEntity>> SHEEP_CARCASS =
            ENTITY_TYPES.register(
                    "sheep_carcass",
                    () -> EntityType.Builder.<SheepCarcassEntity>of(SheepCarcassEntity::new, MobCategory.MISC)
                            .sized(CarcassSpecies.SHEEP.entityWidth, CarcassSpecies.SHEEP.entityHeight)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("sheep_carcass")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<UniversalCarcassEntity>> UNIVERSAL_CARCASS =
            ENTITY_TYPES.register(
                    "universal_carcass",
                    () -> EntityType.Builder.<UniversalCarcassEntity>of(UniversalCarcassEntity::new, MobCategory.MISC)
                            .sized(0.85F, 0.70F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("universal_carcass")
            );

    private ModEntities() {
    }
}
