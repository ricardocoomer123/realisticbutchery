package com.realisticbutchery.butchery;

import com.realisticbutchery.butchery.CarcassSpecies.PrepType;
import com.realisticbutchery.butchery.CarcassSpecies.RigType;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import com.realisticbutchery.item.AnimalHeadItem;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete catalog mapping every living mob EntityType in Minecraft 1.21.1 (82 total:
 * 4 legacy farm animals + 78 universal mobs) to its CarcassSpecies, vanilla variant
 * texture resolver, preparation rules, and anatomical loot distribution.
 */
public final class MobCarcassCatalog {
    private static final Map<EntityType<?>, CarcassSpecies> BY_ENTITY_TYPE = new HashMap<>();
    private static final Map<String, CarcassSpecies> BY_ID = new HashMap<>();

    public static final CarcassSpecies DEFAULT_SPECIES;

    static {
        // Core 4 legacy farm animals (handled by dedicated entity classes)
        register(EntityType.CHICKEN, CarcassSpecies.CHICKEN);
        register(EntityType.PIG, CarcassSpecies.PIG);
        register(EntityType.COW, CarcassSpecies.COW);
        register(EntityType.SHEEP, CarcassSpecies.SHEEP);

        // --- 78 Universal Mobs (1:1 vanilla LayerDefinition geos + vanilla Renderer scales) ---
        // Humanoids (Undead, Piglins, Giant)
        CarcassSpecies zombie = registerUniversal(EntityType.ZOMBIE, "zombie", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "humanoid_carcass", "entity/zombie/zombie.png", 1.0F, 1.05F, SoundEvents.ZOMBIE_STEP, PrepType.NONE);
        DEFAULT_SPECIES = zombie;
        registerUniversal(EntityType.HUSK, "husk", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "humanoid_carcass", "entity/zombie/husk.png", 1.0625F, 1.12F, SoundEvents.HUSK_STEP, PrepType.NONE);
        registerUniversal(EntityType.DROWNED, "drowned", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "drowned_carcass", "entity/zombie/drowned.png", 1.0F, 1.05F, SoundEvents.DROWNED_STEP, PrepType.NONE);
        registerUniversal(EntityType.PIGLIN, "piglin", RigType.HUMANOID, TissueType.RED_MEAT,
                "piglin_carcass", "entity/piglin/piglin.png", 1.0F, 1.08F, SoundEvents.PIGLIN_STEP, PrepType.NONE);
        registerUniversal(EntityType.PIGLIN_BRUTE, "piglin_brute", RigType.HUMANOID, TissueType.RED_MEAT,
                "piglin_carcass", "entity/piglin/piglin_brute.png", 1.0F, 1.25F, SoundEvents.PIGLIN_BRUTE_STEP, PrepType.NONE);
        registerUniversal(EntityType.ZOMBIFIED_PIGLIN, "zombified_piglin", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "piglin_carcass", "entity/piglin/zombified_piglin.png", 1.0F, 1.10F, SoundEvents.ZOMBIE_STEP, PrepType.NONE);
        registerUniversal(EntityType.GIANT, "giant", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "humanoid_carcass", "entity/zombie/zombie.png", 6.0F, 2.80F, SoundEvents.ZOMBIE_STEP, PrepType.NONE);

        // Skeletons
        registerUniversal(EntityType.SKELETON, "skeleton", RigType.HUMANOID, TissueType.SKELETAL_BONE,
                "skeleton_carcass", "entity/skeleton/skeleton.png", 1.0F, 0.90F, SoundEvents.SKELETON_STEP, PrepType.NONE);
        registerUniversal(EntityType.STRAY, "stray", RigType.HUMANOID, TissueType.SKELETAL_BONE,
                "skeleton_carcass", "entity/skeleton/stray.png", 1.0F, 0.90F, SoundEvents.STRAY_STEP, PrepType.NONE);
        registerUniversal(EntityType.BOGGED, "bogged", RigType.HUMANOID, TissueType.SKELETAL_BONE,
                "bogged_carcass", "entity/skeleton/bogged.png", 1.0F, 0.92F, SoundEvents.BOGGED_STEP, PrepType.MUSHROOMS);
        registerUniversal(EntityType.WITHER_SKELETON, "wither_skeleton", RigType.HUMANOID, TissueType.SKELETAL_BONE,
                "skeleton_carcass", "entity/skeleton/wither_skeleton.png", 1.2F, 1.22F, SoundEvents.WITHER_SKELETON_STEP, PrepType.NONE);

        // Villagers & Illagers (0.9375F vanilla LivingEntityRenderer scale)
        registerUniversal(EntityType.VILLAGER, "villager", RigType.HUMANOID, TissueType.RED_MEAT,
                "villager_carcass", "entity/villager/villager.png", 0.9375F, 1.05F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.WANDERING_TRADER, "wandering_trader", RigType.HUMANOID, TissueType.RED_MEAT,
                "villager_carcass", "entity/wandering_trader.png", 0.9375F, 1.05F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.PILLAGER, "pillager", RigType.HUMANOID, TissueType.RED_MEAT,
                "illager_carcass", "entity/illager/pillager.png", 0.9375F, 1.08F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.VINDICATOR, "vindicator", RigType.HUMANOID, TissueType.RED_MEAT,
                "illager_carcass", "entity/illager/vindicator.png", 0.9375F, 1.12F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.EVOKER, "evoker", RigType.HUMANOID, TissueType.RED_MEAT,
                "illager_carcass", "entity/illager/evoker.png", 0.9375F, 1.05F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.ILLUSIONER, "illusioner", RigType.HUMANOID, TissueType.RED_MEAT,
                "illager_carcass", "entity/illager/illusioner.png", 0.9375F, 1.05F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.WITCH, "witch", RigType.HUMANOID, TissueType.RED_MEAT,
                "witch_carcass", "entity/witch.png", 0.9375F, 1.02F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.ZOMBIE_VILLAGER, "zombie_villager", RigType.HUMANOID, TissueType.ROTTEN_UNDEAD,
                "zombie_villager_carcass", "entity/zombie_villager/zombie_villager.png", 1.0F, 1.05F, SoundEvents.ZOMBIE_VILLAGER_STEP, PrepType.NONE);

        // Special Bipeds
        registerUniversal(EntityType.ENDERMAN, "enderman", RigType.HUMANOID, TissueType.ENDER_VOID,
                "enderman_carcass", "entity/enderman/enderman.png", 1.0F, 1.15F, SoundEvents.AMETHYST_BLOCK_STEP, PrepType.NONE);
        registerUniversal(EntityType.IRON_GOLEM, "iron_golem", RigType.HUMANOID, TissueType.IRON_CONSTRUCT,
                "iron_golem_carcass", "entity/iron_golem/iron_golem.png", 1.0F, 2.15F, SoundEvents.IRON_GOLEM_STEP, PrepType.NONE);
        registerUniversal(EntityType.SNOW_GOLEM, "snow_golem", RigType.HUMANOID, TissueType.SNOW_CONSTRUCT,
                "snow_golem_carcass", "entity/snow_golem.png", 1.0F, 0.90F, SoundEvents.SNOW_STEP, PrepType.NONE);
        registerUniversal(EntityType.WARDEN, "warden", RigType.HUMANOID, TissueType.SCULK_SOUL,
                "warden_carcass", "entity/warden/warden.png", 1.0F, 2.25F, SoundEvents.WARDEN_STEP, PrepType.NONE);

        // Creeper
        registerUniversal(EntityType.CREEPER, "creeper", RigType.CREEPER, TissueType.CREEPER_GUNPOWDER,
                "creeper_carcass", "entity/creeper/creeper.png", 1.0F, 1.00F, SoundEvents.GRASS_STEP, PrepType.NONE);

        // Mooshroom & Quadrupeds
        registerUniversal(EntityType.MOOSHROOM, "mooshroom", RigType.QUADRUPED, TissueType.RED_MEAT,
                "mooshroom_carcass", "entity/cow/red_mooshroom.png", 1.0F, 1.60F, SoundEvents.COW_STEP, PrepType.MUSHROOMS);
        registerUniversal(EntityType.HORSE, "horse", RigType.QUADRUPED, TissueType.RED_MEAT,
                "horse_carcass", "entity/horse/horse_brown.png", 1.1F, 1.85F, SoundEvents.HORSE_STEP, PrepType.HIDE);
        registerUniversal(EntityType.DONKEY, "donkey", RigType.QUADRUPED, TissueType.RED_MEAT,
                "donkey_carcass", "entity/horse/donkey.png", 0.87F, 1.60F, SoundEvents.HORSE_STEP, PrepType.HIDE);
        registerUniversal(EntityType.MULE, "mule", RigType.QUADRUPED, TissueType.RED_MEAT,
                "donkey_carcass", "entity/horse/mule.png", 0.92F, 1.72F, SoundEvents.HORSE_STEP, PrepType.HIDE);
        registerUniversal(EntityType.SKELETON_HORSE, "skeleton_horse", RigType.QUADRUPED, TissueType.SKELETAL_BONE,
                "horse_carcass", "entity/horse/horse_skeleton.png", 1.0F, 1.45F, SoundEvents.SKELETON_STEP, PrepType.NONE);
        registerUniversal(EntityType.ZOMBIE_HORSE, "zombie_horse", RigType.QUADRUPED, TissueType.ROTTEN_UNDEAD,
                "horse_carcass", "entity/horse/horse_zombie.png", 1.0F, 1.75F, SoundEvents.ZOMBIE_STEP, PrepType.NONE);
        registerUniversal(EntityType.LLAMA, "llama", RigType.QUADRUPED, TissueType.RED_MEAT,
                "llama_carcass", "entity/llama/creamy.png", 1.0F, 1.55F, SoundEvents.LLAMA_STEP, PrepType.HIDE);
        registerUniversal(EntityType.TRADER_LLAMA, "trader_llama", RigType.QUADRUPED, TissueType.RED_MEAT,
                "llama_carcass", "entity/llama/brown.png", 1.0F, 1.55F, SoundEvents.LLAMA_STEP, PrepType.HIDE);
        registerUniversal(EntityType.CAMEL, "camel", RigType.QUADRUPED, TissueType.RED_MEAT,
                "camel_carcass", "entity/camel/camel.png", 1.0F, 1.95F, SoundEvents.CAMEL_STEP, PrepType.HIDE);
        registerUniversal(EntityType.WOLF, "wolf", RigType.QUADRUPED, TissueType.RED_MEAT,
                "wolf_carcass", "entity/wolf/wolf.png", 1.0F, 1.00F, SoundEvents.WOLF_STEP, PrepType.HIDE);
        registerUniversal(EntityType.FOX, "fox", RigType.QUADRUPED, TissueType.RED_MEAT,
                "fox_carcass", "entity/fox/fox.png", 1.0F, 0.85F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.CAT, "cat", RigType.QUADRUPED, TissueType.RED_MEAT,
                "cat_carcass", "entity/cat/tabby.png", 0.8F, 0.78F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.OCELOT, "ocelot", RigType.QUADRUPED, TissueType.RED_MEAT,
                "cat_carcass", "entity/cat/ocelot.png", 1.0F, 0.82F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.RABBIT, "rabbit", RigType.QUADRUPED, TissueType.RED_MEAT,
                "rabbit_carcass", "entity/rabbit/brown.png", 0.6F, 0.72F, SoundEvents.GRASS_STEP, PrepType.HIDE);
        registerUniversal(EntityType.ARMADILLO, "armadillo", RigType.QUADRUPED, TissueType.RED_MEAT,
                "armadillo_carcass", "entity/armadillo.png", 1.0F, 0.90F, SoundEvents.ARMADILLO_STEP, PrepType.SHELL);
        registerUniversal(EntityType.TURTLE, "turtle", RigType.QUADRUPED, TissueType.SEA_FISH,
                "turtle_carcass", "entity/turtle/big_sea_turtle.png", 1.0F, 1.35F, SoundEvents.TURTLE_SHAMBLE, PrepType.SHELL);
        registerUniversal(EntityType.FROG, "frog", RigType.QUADRUPED, TissueType.SEA_FISH,
                "frog_carcass", "entity/frog/temperate_frog.png", 1.0F, 0.75F, SoundEvents.FROG_STEP, PrepType.NONE);
        registerUniversal(EntityType.AXOLOTL, "axolotl", RigType.QUADRUPED, TissueType.SEA_FISH,
                "axolotl_carcass", "entity/axolotl/axolotl_lucy.png", 1.0F, 0.78F, SoundEvents.AXOLOTL_SWIM, PrepType.NONE);
        registerUniversal(EntityType.POLAR_BEAR, "polar_bear", RigType.QUADRUPED, TissueType.RED_MEAT,
                "polar_bear_carcass", "entity/bear/polarbear.png", 1.2F, 1.85F, SoundEvents.POLAR_BEAR_STEP, PrepType.HIDE);
        registerUniversal(EntityType.PANDA, "panda", RigType.QUADRUPED, TissueType.RED_MEAT,
                "panda_carcass", "entity/panda/panda.png", 1.0F, 1.75F, SoundEvents.PANDA_STEP, PrepType.HIDE);
        registerUniversal(EntityType.GOAT, "goat", RigType.QUADRUPED, TissueType.RED_MEAT,
                "goat_carcass", "entity/goat/goat.png", 1.0F, 1.25F, SoundEvents.GOAT_STEP, PrepType.HIDE);
        registerUniversal(EntityType.HOGLIN, "hoglin", RigType.QUADRUPED, TissueType.RED_MEAT,
                "hoglin_carcass", "entity/hoglin/hoglin.png", 1.0F, 1.85F, SoundEvents.HOGLIN_STEP, PrepType.HIDE);
        registerUniversal(EntityType.ZOGLIN, "zoglin", RigType.QUADRUPED, TissueType.ROTTEN_UNDEAD,
                "hoglin_carcass", "entity/hoglin/zoglin.png", 1.0F, 1.85F, SoundEvents.ZOGLIN_STEP, PrepType.NONE);
        registerUniversal(EntityType.RAVAGER, "ravager", RigType.QUADRUPED, TissueType.RED_MEAT,
                "ravager_carcass", "entity/illager/ravager.png", 1.0F, 2.35F, SoundEvents.RAVAGER_STEP, PrepType.HIDE);
        registerUniversal(EntityType.SNIFFER, "sniffer", RigType.QUADRUPED, TissueType.RED_MEAT,
                "sniffer_carcass", "entity/sniffer/sniffer.png", 1.0F, 2.20F, SoundEvents.SNIFFER_STEP, PrepType.HIDE);
        registerUniversal(EntityType.STRIDER, "strider", RigType.HUMANOID, TissueType.ELEMENTAL_FIRE,
                "strider_carcass", "entity/strider/strider.png", 1.0F, 1.25F, SoundEvents.STRIDER_STEP, PrepType.NONE);

        // Arthropods & Worms
        registerUniversal(EntityType.SPIDER, "spider", RigType.SPIDER, TissueType.ARTHROPOD_CHITIN,
                "spider_carcass", "entity/spider/spider.png", 1.0F, 1.25F, SoundEvents.SPIDER_STEP, PrepType.NONE);
        registerUniversal(EntityType.CAVE_SPIDER, "cave_spider", RigType.SPIDER, TissueType.ARTHROPOD_CHITIN,
                "spider_carcass", "entity/spider/cave_spider.png", 0.7F, 0.90F, SoundEvents.SPIDER_STEP, PrepType.NONE);
        registerUniversal(EntityType.SILVERFISH, "silverfish", RigType.FISH, TissueType.ARTHROPOD_CHITIN,
                "silverfish_carcass", "entity/silverfish.png", 1.0F, 0.72F, SoundEvents.SILVERFISH_STEP, PrepType.NONE);
        registerUniversal(EntityType.ENDERMITE, "endermite", RigType.FISH, TissueType.ENDER_VOID,
                "endermite_carcass", "entity/endermite.png", 1.0F, 0.70F, SoundEvents.ENDERMITE_STEP, PrepType.NONE);

        // Avian, Flying, Floating, Elemental & Wither
        registerUniversal(EntityType.PARROT, "parrot", RigType.AVIAN, TissueType.POULTRY,
                "parrot_carcass", "entity/parrot/parrot_red_blue.png", 1.0F, 0.75F, SoundEvents.PARROT_STEP, PrepType.FEATHERS);
        registerUniversal(EntityType.BEE, "bee", RigType.FLYING, TissueType.ARTHROPOD_CHITIN,
                "bee_carcass", "entity/bee/bee.png", 1.0F, 0.80F, SoundEvents.HONEY_BLOCK_STEP, PrepType.NONE);
        registerUniversal(EntityType.BAT, "bat", RigType.FLYING, TissueType.RED_MEAT,
                "bat_carcass", "entity/bat.png", 1.0F, 0.70F, SoundEvents.GRASS_STEP, PrepType.NONE);
        registerUniversal(EntityType.ALLAY, "allay", RigType.FLYING, TissueType.WIND_SPIRIT,
                "allay_carcass", "entity/allay/allay.png", 1.0F, 0.78F, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, PrepType.NONE);
        registerUniversal(EntityType.VEX, "vex", RigType.FLYING, TissueType.WIND_SPIRIT,
                "vex_carcass", "entity/illager/vex.png", 1.0F, 0.82F, SoundEvents.AMETHYST_CLUSTER_STEP, PrepType.NONE);
        registerUniversal(EntityType.PHANTOM, "phantom", RigType.FLYING, TissueType.ROTTEN_UNDEAD,
                "phantom_carcass", "entity/phantom.png", 1.0F, 1.05F, SoundEvents.PHANTOM_FLAP, PrepType.NONE);
        registerUniversal(EntityType.BLAZE, "blaze", RigType.FLYING, TissueType.ELEMENTAL_FIRE,
                "blaze_carcass", "entity/blaze.png", 1.0F, 1.15F, SoundEvents.BLAZE_AMBIENT, PrepType.NONE);
        registerUniversal(EntityType.BREEZE, "breeze", RigType.FLYING, TissueType.WIND_SPIRIT,
                "breeze_carcass", "entity/breeze/breeze.png", 1.0F, 1.10F, SoundEvents.BREEZE_SLIDE, PrepType.NONE);
        registerUniversal(EntityType.GHAST, "ghast", RigType.SQUID, TissueType.ELEMENTAL_FIRE,
                "ghast_carcass", "entity/ghast/ghast.png", 4.5F, 2.20F, SoundEvents.SOUL_SAND_STEP, PrepType.NONE);
        registerUniversal(EntityType.WITHER, "wither", RigType.FLYING, TissueType.SKELETAL_BONE,
                "wither_carcass", "entity/wither/wither.png", 2.0F, 2.10F, SoundEvents.WITHER_SKELETON_STEP, PrepType.NONE);

        // Aquatic & Fish
        registerUniversal(EntityType.COD, "cod", RigType.FISH, TissueType.SEA_FISH,
                "cod_carcass", "entity/fish/cod.png", 1.0F, 0.75F, SoundEvents.COD_FLOP, PrepType.NONE);
        registerUniversal(EntityType.TROPICAL_FISH, "tropical_fish", RigType.FISH, TissueType.SEA_FISH,
                "tropical_fish_a_carcass", "entity/fish/tropical_a.png", 1.0F, 0.70F, SoundEvents.TROPICAL_FISH_FLOP, PrepType.NONE);
        registerUniversal(EntityType.SALMON, "salmon", RigType.FISH, TissueType.SEA_FISH,
                "salmon_carcass", "entity/fish/salmon.png", 1.0F, 0.85F, SoundEvents.SALMON_FLOP, PrepType.NONE);
        registerUniversal(EntityType.PUFFERFISH, "pufferfish", RigType.FISH, TissueType.SEA_FISH,
                "pufferfish_carcass", "entity/fish/pufferfish.png", 1.0F, 0.80F, SoundEvents.PUFFER_FISH_FLOP, PrepType.NONE);
        registerUniversal(EntityType.TADPOLE, "tadpole", RigType.FISH, TissueType.SEA_FISH,
                "tadpole_carcass", "entity/tadpole/tadpole.png", 1.0F, 0.65F, SoundEvents.TADPOLE_FLOP, PrepType.NONE);
        registerUniversal(EntityType.DOLPHIN, "dolphin", RigType.FISH, TissueType.RED_MEAT,
                "dolphin_carcass", "entity/dolphin.png", 1.0F, 1.40F, SoundEvents.DOLPHIN_SWIM, PrepType.NONE);
        registerUniversal(EntityType.GUARDIAN, "guardian", RigType.FISH, TissueType.SEA_FISH,
                "guardian_carcass", "entity/guardian.png", 1.0F, 1.35F, SoundEvents.GUARDIAN_FLOP, PrepType.NONE);
        registerUniversal(EntityType.ELDER_GUARDIAN, "elder_guardian", RigType.FISH, TissueType.SEA_FISH,
                "guardian_carcass", "entity/guardian_elder.png", 2.35F, 2.35F, SoundEvents.ELDER_GUARDIAN_AMBIENT, PrepType.NONE);
        registerUniversal(EntityType.SQUID, "squid", RigType.SQUID, TissueType.SEA_FISH,
                "squid_carcass", "entity/squid/squid.png", 1.0F, 1.15F, SoundEvents.SQUID_AMBIENT, PrepType.NONE);
        registerUniversal(EntityType.GLOW_SQUID, "glow_squid", RigType.SQUID, TissueType.SCULK_SOUL,
                "squid_carcass", "entity/squid/glow_squid.png", 1.0F, 1.15F, SoundEvents.GLOW_SQUID_AMBIENT, PrepType.NONE);

        // Cubic & Boss Dragon
        registerUniversal(EntityType.SLIME, "slime", RigType.CUBIC, TissueType.SLIME_GEL,
                "slime_carcass", "entity/slime/slime.png", 0.999F, 0.75F, SoundEvents.SLIME_SQUISH, PrepType.NONE);
        registerUniversal(EntityType.MAGMA_CUBE, "magma_cube", RigType.CUBIC, TissueType.ELEMENTAL_FIRE,
                "magma_cube_carcass", "entity/slime/magmacube.png", 0.999F, 0.85F, SoundEvents.MAGMA_CUBE_SQUISH, PrepType.NONE);
        registerUniversal(EntityType.SHULKER, "shulker", RigType.CUBIC, TissueType.ENDER_VOID,
                "shulker_carcass", "entity/shulker/shulker.png", 1.0F, 1.35F, SoundEvents.SHULKER_CLOSE, PrepType.SHELL);
        registerUniversal(EntityType.ENDER_DRAGON, "ender_dragon", RigType.DRAGON, TissueType.ENDER_VOID,
                "ender_dragon_carcass", "entity/enderdragon/dragon.png", 1.0F, 3.00F, SoundEvents.ENDER_DRAGON_FLAP, PrepType.NONE);
    }

    private MobCarcassCatalog() {
    }

    private static void register(EntityType<?> type, CarcassSpecies species) {
        BY_ENTITY_TYPE.put(type, species);
        BY_ID.put(species.id, species);
    }

    private static CarcassSpecies registerUniversal(
            EntityType<?> entityType,
            String id,
            RigType rigType,
            TissueType tissueType,
            String geoModelId,
            String vanillaTexPath,
            float visualScale,
            float massScale,
            SoundEvent stepSound,
            PrepType prepType
    ) {
        UniversalModelMetrics.Metric m = UniversalModelMetrics.get(geoModelId);
        float sepRadius = m.separationRadius() * visualScale;
        float capHalfLen = m.capsuleHalfLength() * visualScale;
        float cutStroke = Mth.clamp(140.0F + 24.0F * massScale, 125.0F, 250.0F);
        float prepStroke = 105.0F;
        List<PartSpec> parts = m.parts();
        List<PrepZoneSpec> zones = m.prepZones();
        AABB hull = parts.get(parts.size() - 1).getCarcassLocalAABB(0.06F);

        CarcassSpecies spec = new CarcassSpecies(
                id, false, rigType, tissueType,
                geoModelId, rigType.animationId, -10.0F,
                ResourceLocation.withDefaultNamespace("textures/" + vanillaTexPath),
                visualScale, sepRadius, capHalfLen, stepSound,
                prepType,
                88.0F, m.pivotYPx(), 0.0F, m.restShiftYPx(),
                5.0F, 4.0F, 7.0F,
                m.entityWidth(), m.entityHeight(), m.shadowRadius(),
                Mth.clamp(m.entityHeight() + 0.08D, 0.30D, 1.65D),
                Math.max(0.55F, m.entityWidth()), massScale,
                12, 24, cutStroke, prepStroke, prepStroke * 0.55F,
                0.28F, Mth.clamp(0.95F + 0.25F * massScale, 0.85F, 1.85F),
                hull, parts, zones
        );
        register(entityType, spec);
        return spec;
    }

    public static boolean isSupported(LivingEntity entity) {
        return entity != null && BY_ENTITY_TYPE.containsKey(entity.getType());
    }

    public static CarcassSpecies getForEntity(LivingEntity entity) {
        return entity == null ? null : BY_ENTITY_TYPE.get(entity.getType());
    }

    public static CarcassSpecies getById(String id) {
        if (id == null || id.isEmpty()) {
            return DEFAULT_SPECIES;
        }
        return BY_ID.getOrDefault(id, DEFAULT_SPECIES);
    }

    public static Map<EntityType<?>, CarcassSpecies> allEntityMappings() {
        return Collections.unmodifiableMap(BY_ENTITY_TYPE);
    }

    public static Map<String, CarcassSpecies> allById() {
        return Collections.unmodifiableMap(BY_ID);
    }

    // -------------------------------------------------------------------------
    // Variant texture & tint capture from live 1.21.1 LivingEntity instances
    // -------------------------------------------------------------------------

    public static ResourceLocation resolveVariantTexture(LivingEntity entity, CarcassSpecies species) {
        ResourceLocation raw = species.defaultTexture;
        if (entity instanceof MushroomCow mooshroom) {
            raw = ResourceLocation.withDefaultNamespace(
                    mooshroom.getVariant() == MushroomCow.MushroomType.BROWN
                            ? "textures/entity/cow/brown_mooshroom.png"
                            : "textures/entity/cow/red_mooshroom.png");
        } else if (entity instanceof Horse horse) {
            String coat = switch (horse.getVariant()) {
                case WHITE -> "horse_white";
                case CREAMY -> "horse_creamy";
                case CHESTNUT -> "horse_chestnut";
                case BROWN -> "horse_brown";
                case BLACK -> "horse_black";
                case GRAY -> "horse_gray";
                case DARK_BROWN -> "horse_darkbrown";
            };
            raw = ResourceLocation.withDefaultNamespace("textures/entity/horse/" + coat + ".png");
        } else if (entity instanceof Llama llama) {
            String coat = switch (llama.getVariant()) {
                case CREAMY -> "creamy";
                case WHITE -> "white";
                case BROWN -> "brown";
                case GRAY -> "gray";
            };
            raw = ResourceLocation.withDefaultNamespace("textures/entity/llama/" + coat + ".png");
        } else if (entity instanceof Wolf wolf) {
            raw = wolf.getTexture();
        } else if (entity instanceof Cat cat) {
            raw = cat.getTextureId();
        } else if (entity instanceof Fox fox) {
            raw = ResourceLocation.withDefaultNamespace(
                    fox.getVariant() == Fox.Type.SNOW
                            ? "textures/entity/fox/snow_fox.png"
                            : "textures/entity/fox/fox.png");
        } else if (entity instanceof Frog frog) {
            raw = frog.getVariant().value().texture();
        } else if (entity instanceof Axolotl axolotl) {
            raw = ResourceLocation.withDefaultNamespace("textures/entity/axolotl/axolotl_" + axolotl.getVariant().getName() + ".png");
        } else if (entity instanceof Rabbit rabbit) {
            String coat = switch (rabbit.getVariant()) {
                case BROWN -> "brown";
                case WHITE -> "white";
                case BLACK -> "black";
                case WHITE_SPLOTCHED -> "white_splotched";
                case GOLD -> "gold";
                case SALT -> "salt";
                case EVIL -> "caerbannog";
            };
            raw = ResourceLocation.withDefaultNamespace("textures/entity/rabbit/" + coat + ".png");
        } else if (entity instanceof Parrot parrot) {
            String coat = switch (parrot.getVariant()) {
                case RED_BLUE -> "parrot_red_blue";
                case BLUE -> "parrot_blue";
                case GREEN -> "parrot_green";
                case YELLOW_BLUE -> "parrot_yellow_blue";
                case GRAY -> "parrot_grey";
            };
            raw = ResourceLocation.withDefaultNamespace("textures/entity/parrot/" + coat + ".png");
        } else if (entity instanceof Panda panda) {
            Panda.Gene gene = panda.getMainGene();
            String coat = switch (gene) {
                case LAZY -> "lazy_panda";
                case WORRIED -> "worried_panda";
                case PLAYFUL -> "playful_panda";
                case BROWN -> "brown_panda";
                case WEAK -> "weak_panda";
                case AGGRESSIVE -> "aggressive_panda";
                case NORMAL -> "panda";
            };
            raw = ResourceLocation.withDefaultNamespace("textures/entity/panda/" + coat + ".png");
        } else if (entity instanceof Strider strider) {
            raw = ResourceLocation.withDefaultNamespace(
                    strider.isSuffocating() ? "textures/entity/strider/strider_cold.png" : "textures/entity/strider/strider.png");
        } else if (entity instanceof Shulker shulker) {
            DyeColor color = shulker.getColor();
            raw = ResourceLocation.withDefaultNamespace(
                    color == null ? "textures/entity/shulker/shulker.png" : "textures/entity/shulker/shulker_" + color.getName() + ".png");
        } else if (entity instanceof TropicalFish fish) {
            raw = ResourceLocation.withDefaultNamespace(
                    fish.getVariant().base() == TropicalFish.Base.LARGE
                            ? "textures/entity/fish/tropical_b.png"
                            : "textures/entity/fish/tropical_a.png");
        }

        String path = raw.getPath();
        if (!path.endsWith(".png")) {
            raw = raw.withPath(path + ".png");
        }
        return raw;
    }

    public static String resolveVariantGeoOverride(LivingEntity entity) {
        if (entity instanceof TropicalFish fish && fish.getVariant().base() == TropicalFish.Base.LARGE) {
            return "tropical_fish_b_carcass";
        }
        return "";
    }

    public static int resolveTintColor(LivingEntity entity) {
        if (entity instanceof TropicalFish fish) {
            return fish.getBaseColor().getTextureDiffuseColor();
        }
        return 0xFFFFFFFF;
    }

    // -------------------------------------------------------------------------
    // Preparation zone removal handler (for all non-legacy prep types)
    // -------------------------------------------------------------------------

    public static void onUniversalPrepZoneRemoved(
            UniversalCarcassEntity carcass,
            ServerLevel serverLevel,
            PrepZoneSpec zone,
            int remainingCount
    ) {
        onUniversalPrepZoneRemoved(carcass, serverLevel, zone, remainingCount, 0.75F);
    }

    public static void onUniversalPrepZoneRemoved(
            UniversalCarcassEntity carcass,
            ServerLevel serverLevel,
            PrepZoneSpec zone,
            int remainingCount,
            float precisionScore
    ) {
        CarcassSpecies species = carcass.getSpecies();
        if (species.prepType == PrepType.HIDE) {
            carcass.addBlood(0.055F);
        }
        onSpeciesPrepZoneRemoved(
                species,
                serverLevel,
                zone.getWorldCenter(carcass),
                carcass.getVariantTextureString(),
                carcass.getWoolColor(),
                zone,
                remainingCount,
                precisionScore
        );
    }

    public static void onSpeciesPrepZoneRemoved(
            CarcassSpecies species,
            ServerLevel serverLevel,
            Vec3 pos,
            String variantTex,
            DyeColor woolColor,
            PrepZoneSpec zone,
            int remainingCount,
            float precisionScore
    ) {
        String varTex = variantTex != null ? variantTex : "";
        switch (species.prepType) {
            case PUMPKIN -> {
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WOOD_BREAK,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.85F, 1.0F);
                dropStack(serverLevel, pos, new ItemStack(Items.CARVED_PUMPKIN));
            }
            case MUSHROOMS -> {
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.MOOSHROOM_SHEAR,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.90F, 1.0F);
                Item mush = varTex.contains("brown_mooshroom") || "bogged".equals(species.id)
                        ? Items.BROWN_MUSHROOM : Items.RED_MUSHROOM;
                dropStack(serverLevel, pos, new ItemStack(mush, 1 + (remainingCount == 0 ? 1 : 0)));
            }
            case SHELL -> {
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ARMADILLO_BRUSH,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.90F, 0.95F);
                Item scute = switch (species.id) {
                    case "armadillo" -> Items.ARMADILLO_SCUTE;
                    case "turtle" -> Items.TURTLE_SCUTE;
                    case "shulker" -> Items.SHULKER_SHELL;
                    default -> Items.TURTLE_SCUTE;
                };
                if (remainingCount == 0 || "armadillo".equals(species.id)) {
                    dropStack(serverLevel, pos, new ItemStack(scute));
                }
            }
            case WOOL -> {
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SHEEP_SHEAR,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.92F, 0.95F + serverLevel.random.nextFloat() * 0.14F);
                if (remainingCount == 2 || remainingCount == 0) {
                    dropStack(serverLevel, pos, new ItemStack(AbstractCarcassEntity.getWoolBlockForColor(woolColor)));
                }
            }
            case FEATHERS -> {
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WOOL_BREAK,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.75F, 1.25F);
                if (remainingCount % 2 == 0) {
                    dropStack(serverLevel, pos, new ItemStack(Items.FEATHER));
                }
            }
            case HIDE -> {
                boolean isVillager = "villager".equals(species.id) || "wandering_trader".equals(species.id);
                if (isVillager) {
                    serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WOOL_BREAK,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.78F, 1.02F);
                }
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AXE_STRIP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.72F, 1.08F);
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.85F, 0.90F);
                serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SLIME_BLOCK_STEP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.50F, 0.76F);
                if (remainingCount == 0 && precisionScore >= 0.78F) {
                    serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.EXPERIENCE_ORB_PICKUP,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.18F, 1.55F);
                }
                boolean cleanBonus = (precisionScore >= 0.78F);
                if (isVillager) {
                    if (remainingCount == 2) {
                        dropStack(serverLevel, pos, new ItemStack(Items.STRING, cleanBonus ? 2 : 1));
                    } else if (remainingCount == 0) {
                        dropStack(serverLevel, pos, new ItemStack(Items.LEATHER, cleanBonus ? 2 : 1));
                    }
                } else if (species == CarcassSpecies.COW || species == CarcassSpecies.PIG) {
                    if (remainingCount == 2 || remainingCount == 0) {
                        int count = (remainingCount == 0 && cleanBonus) ? 2 : 1;
                        dropStack(serverLevel, pos, new ItemStack(Items.LEATHER, count));
                    }
                } else {
                    Item hide = "rabbit".equals(species.id) ? Items.RABBIT_HIDE : Items.LEATHER;
                    if (remainingCount == 2 && ("horse".equals(species.id) || "camel".equals(species.id)
                            || "ravager".equals(species.id) || "polar_bear".equals(species.id) || "sniffer".equals(species.id))) {
                        dropStack(serverLevel, pos, new ItemStack(hide));
                    } else if (remainingCount == 0) {
                        int baseCount = ("ravager".equals(species.id) || "horse".equals(species.id)
                                || "camel".equals(species.id) || "hoglin".equals(species.id)
                                || "polar_bear".equals(species.id) || "sniffer".equals(species.id)
                                || "panda".equals(species.id)) ? 2 : 1;
                        dropStack(serverLevel, pos, new ItemStack(hide, baseCount + (cleanBonus ? 1 : 0)));
                    }
                }
            }
            default -> {
            }
        }
    }

    // -------------------------------------------------------------------------
    // Complete vanilla-faithful anatomical loot distribution across all 82 mobs
    // -------------------------------------------------------------------------

    public static void ejectUniversalPartDrops(UniversalCarcassEntity carcass, ServerLevel level, PartSpec part) {
        Vec3 anchor = part.getWorldCenter(carcass);
        List<ItemStack> drops = resolvePartDrops(
                carcass.getSpecies(),
                level,
                part,
                carcass.isSinged(),
                carcass.isBabyCarcass(),
                carcass.getWoolColor(),
                carcass.getLootingLevel()
        );
        for (ItemStack stack : drops) {
            dropStack(level, anchor, stack);
        }
    }

    public static List<ItemStack> resolveExtraLimbDrops(CarcassSpecies species, boolean cooked, boolean baby) {
        List<ItemStack> out = new ArrayList<>();
        if (species == null) {
            return out;
        }
        String id = species.id;
        if ("villager".equals(id) || "wandering_trader".equals(id)) {
            if (!baby) {
                out.add(new ItemStack(cooked ? ModItems.COOKED_VILLAGER_MEAT.get() : ModItems.RAW_VILLAGER_MEAT.get()));
            }
        } else if ("witch".equals(id)) {
            out.add(new ItemStack(Items.STICK));
        } else if (species.tissueType == TissueType.SKELETAL_BONE) {
            out.add(new ItemStack(Items.BONE));
        }
        return out;
    }

    public static List<ItemStack> resolvePartDrops(
            CarcassSpecies species,
            ServerLevel level,
            PartSpec part,
            boolean cooked,
            DyeColor woolColor,
            int looting
    ) {
        return resolvePartDrops(species, level, part, cooked, false, woolColor, looting);
    }

    public static List<ItemStack> resolvePartDrops(
            CarcassSpecies species,
            ServerLevel level,
            PartSpec part,
            boolean cooked,
            boolean baby,
            DyeColor woolColor,
            int looting
    ) {
        List<ItemStack> out = new ArrayList<>();
        if (species == CarcassSpecies.COW) {
            switch (part.index) {
                case 0 -> out.add(new ItemStack(ModItems.COW_HEAD.get()));
                case 1, 2 -> out.add(new ItemStack(cooked ? ModItems.COOKED_BEEF_CHUCK.get() : ModItems.RAW_BEEF_CHUCK.get()));
                case 3, 4 -> out.add(new ItemStack(cooked ? ModItems.COOKED_BEEF_SHANK.get() : ModItems.RAW_BEEF_SHANK.get()));
                case 5, 6 -> out.add(new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBS.get() : ModItems.RAW_BEEF_RIBS.get()));
                case 7 -> out.add(new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBEYE.get() : ModItems.RAW_BEEF_RIBEYE.get()));
                case 8 -> {
                    out.add(new ItemStack(Items.BONE, 2));
                    out.add(new ItemStack(cooked ? ModItems.COOKED_BEEF_RIBEYE.get() : ModItems.RAW_BEEF_RIBEYE.get()));
                }
                default -> {
                }
            }
            return out;
        }
        if (species == CarcassSpecies.PIG) {
            switch (part.index) {
                case 0 -> out.add(new ItemStack(ModItems.PIG_HEAD.get()));
                case 1, 2 -> out.add(new ItemStack(cooked ? ModItems.COOKED_PORK_SHOULDER.get() : ModItems.RAW_PORK_SHOULDER.get()));
                case 3, 4 -> out.add(new ItemStack(cooked ? ModItems.COOKED_PORK_HAM.get() : ModItems.RAW_PORK_HAM.get()));
                case 5, 6 -> out.add(new ItemStack(cooked ? ModItems.COOKED_PORK_RIBS.get() : ModItems.RAW_PORK_RIBS.get()));
                case 7 -> out.add(new ItemStack(cooked ? ModItems.COOKED_PORK_LOIN.get() : ModItems.RAW_PORK_LOIN.get()));
                case 8 -> {
                    out.add(new ItemStack(Items.BONE, 2));
                    out.add(new ItemStack(cooked ? ModItems.COOKED_PORK_LOIN.get() : ModItems.RAW_PORK_LOIN.get()));
                }
                default -> {
                }
            }
            return out;
        }
        if (species == CarcassSpecies.SHEEP) {
            switch (part.index) {
                case 0 -> out.add(AnimalHeadItem.createSheepHead(woolColor != null ? woolColor : DyeColor.WHITE));
                case 1, 2 -> out.add(new ItemStack(cooked ? ModItems.COOKED_LAMB_SHOULDER.get() : ModItems.RAW_LAMB_SHOULDER.get()));
                case 3, 4 -> out.add(new ItemStack(cooked ? ModItems.COOKED_LAMB_LEG.get() : ModItems.RAW_LAMB_LEG.get()));
                case 5, 6, 7 -> out.add(new ItemStack(cooked ? ModItems.COOKED_LAMB_RACK.get() : ModItems.RAW_LAMB_RACK.get()));
                case 8 -> out.add(new ItemStack(Items.BONE, 2));
                default -> {
                }
            }
            return out;
        }
        if (species == CarcassSpecies.CHICKEN) {
            switch (part.index) {
                case 0 -> out.add(new ItemStack(ModItems.CHICKEN_HEAD.get()));
                case 1, 2 -> out.add(new ItemStack(cooked ? ModItems.COOKED_CHICKEN_WING.get() : ModItems.RAW_CHICKEN_WING.get()));
                case 3, 4 -> out.add(new ItemStack(cooked ? ModItems.COOKED_CHICKEN_LEG.get() : ModItems.RAW_CHICKEN_LEG.get()));
                case 5, 6 -> out.add(new ItemStack(cooked ? ModItems.COOKED_CHICKEN_BREAST.get() : ModItems.RAW_CHICKEN_BREAST.get()));
                case 7 -> {
                    out.add(new ItemStack(Items.BONE));
                    out.add(new ItemStack(cooked ? ModItems.COOKED_CHICKEN_BREAST.get() : ModItems.RAW_CHICKEN_BREAST.get()));
                }
                default -> {
                }
            }
            return out;
        }

        RandomSource rng = level.random;
        String bone = part.boneName;
        String id = species.id;

        if ("head".equals(bone) || "head_left".equals(bone) || "head_right".equals(bone)) {
            collectHeadDrop(out, id, rng, looting);
            return out;
        }

        switch (id) {
            case "zombie", "husk", "zombie_villager", "giant" -> {
                if (bone.contains("ribs")) {
                    addWithLooting(out, Items.ROTTEN_FLESH, 1, looting, rng);
                } else if ("body".equals(bone)) {
                    addWithLooting(out, Items.ROTTEN_FLESH, 1, looting, rng);
                    if (rng.nextFloat() < 0.025F + 0.01F * looting) {
                        Item rare = switch (rng.nextInt(3)) {
                            case 0 -> Items.IRON_INGOT;
                            case 1 -> Items.CARROT;
                            default -> Items.POTATO;
                        };
                        out.add(new ItemStack(rare));
                    }
                } else {
                    out.add(new ItemStack(rng.nextBoolean() ? Items.ROTTEN_FLESH : Items.BONE));
                }
            }
            case "drowned" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.ROTTEN_FLESH, 1, looting, rng);
                    if (rng.nextFloat() < 0.11F + 0.02F * looting) {
                        out.add(new ItemStack(Items.COPPER_INGOT));
                    }
                } else if (rng.nextFloat() < 0.65F) {
                    out.add(new ItemStack(Items.ROTTEN_FLESH));
                }
            }
            case "skeleton", "stray" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.BONE, 1, looting, rng);
                    addWithLooting(out, Items.ARROW, 1, looting, rng);
                } else if (bone.contains("ribs")) {
                    out.add(new ItemStack(Items.BONE));
                } else if (rng.nextFloat() < 0.65F) {
                    out.add(new ItemStack("stray".equals(id) && "arm_right".equals(bone) ? Items.ARROW : Items.BONE));
                }
            }
            case "bogged" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.BONE, 1, looting, rng);
                    out.add(new ItemStack(Items.ARROW));
                } else if (bone.contains("ribs") || "leg_left".equals(bone)) {
                    out.add(new ItemStack(Items.BONE));
                }
            }
            case "wither_skeleton" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.COAL, 1, looting, rng);
                    out.add(new ItemStack(Items.BONE));
                } else if (bone.contains("ribs")) {
                    out.add(new ItemStack(Items.BONE));
                } else if ("arm_right".equals(bone) && rng.nextFloat() < 0.45F) {
                    out.add(new ItemStack(Items.COAL));
                }
            }
            case "creeper" -> {
                if (bone.contains("gunpowder")) {
                    addWithLooting(out, Items.GUNPOWDER, 1, looting, rng);
                } else if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.GUNPOWDER, 1 + rng.nextInt(2)));
                }
            }
            case "enderman" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.ENDER_PEARL, 1, looting, rng);
                } else if (bone.contains("ribs") && rng.nextFloat() < 0.35F + 0.10F * looting) {
                    out.add(new ItemStack(Items.ENDER_PEARL));
                }
            }
            case "spider", "cave_spider" -> {
                if ("abdomen".equals(bone)) {
                    addWithLooting(out, Items.STRING, 1, looting, rng);
                } else if ("body".equals(bone)) {
                    if (rng.nextFloat() < 0.55F + 0.12F * looting) {
                        out.add(new ItemStack(Items.SPIDER_EYE));
                    }
                    out.add(new ItemStack(Items.STRING));
                }
            }
            case "blaze" -> {
                if (bone.startsWith("rods_") && rng.nextFloat() < 0.65F) {
                    out.add(new ItemStack(Items.BLAZE_ROD));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, Items.BLAZE_ROD, 1, looting, rng);
                }
            }
            case "breeze" -> {
                if (bone.startsWith("rods_")) {
                    out.add(new ItemStack(Items.BREEZE_ROD));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, Items.BREEZE_ROD, 1, looting, rng);
                }
            }
            case "ghast" -> {
                if (bone.startsWith("tentacles_")) {
                    out.add(new ItemStack(Items.GUNPOWDER));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, Items.GHAST_TEAR, 1, looting, rng);
                }
            }
            case "phantom" -> {
                if (bone.startsWith("wing_")) {
                    out.add(new ItemStack(Items.PHANTOM_MEMBRANE));
                } else if ("body".equals(bone) && looting > 0) {
                    addWithLooting(out, Items.PHANTOM_MEMBRANE, 1, looting, rng);
                }
            }
            case "iron_golem" -> {
                if (bone.startsWith("arm_") || bone.startsWith("ribs_")) {
                    out.add(new ItemStack(Items.IRON_INGOT));
                } else if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.IRON_INGOT, 1 + rng.nextInt(2)));
                    out.add(new ItemStack(Items.POPPY, 1 + rng.nextInt(2)));
                }
            }
            case "snow_golem" -> out.add(new ItemStack(Items.SNOWBALL, 3));
            case "warden" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.SCULK_CATALYST));
                } else if (bone.startsWith("ribs_")) {
                    out.add(new ItemStack(Items.SCULK_VEIN, 2));
                }
            }
            case "wither" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.NETHER_STAR));
                } else if (bone.startsWith("ribs_")) {
                    out.add(new ItemStack(Items.BONE, 2));
                }
            }
            case "ender_dragon" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.DRAGON_BREATH, 4));
                } else if (bone.startsWith("wing_")) {
                    out.add(new ItemStack(Items.PHANTOM_MEMBRANE, 4));
                } else if (bone.startsWith("ribs_")) {
                    out.add(new ItemStack(Items.BONE, 3));
                }
            }
            case "evoker" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.TOTEM_OF_UNDYING));
                    out.add(new ItemStack(Items.EMERALD, 1 + rng.nextInt(2 + looting)));
                }
            }
            case "vindicator" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.EMERALD, 1, looting, rng);
                }
            }
            case "villager", "wandering_trader" -> {
                if (bone.contains("ribs")) {
                    Item ribItem = cooked ? ModItems.COOKED_VILLAGER_RIBS.get() : ModItems.RAW_VILLAGER_RIBS.get();
                    if (baby) {
                        out.add(new ItemStack(ribItem));
                    } else {
                        addWithLooting(out, ribItem, 1, looting, rng);
                    }
                } else if ("body".equals(bone)) {
                    Item meatItem = cooked ? ModItems.COOKED_VILLAGER_MEAT.get() : ModItems.RAW_VILLAGER_MEAT.get();
                    addWithLooting(out, meatItem, baby ? 1 : 2, looting, rng);
                    if (!baby) {
                        out.add(new ItemStack(Items.BONE));
                    }
                } else {
                    Item meatItem = cooked ? ModItems.COOKED_VILLAGER_MEAT.get() : ModItems.RAW_VILLAGER_MEAT.get();
                    if (!baby || bone.startsWith("leg_") || rng.nextBoolean()) {
                        out.add(new ItemStack(meatItem));
                    }
                }
            }
            case "witch" -> {
                if ("body".equals(bone)) {
                    Item[] witchLoot = {Items.GLOWSTONE_DUST, Items.SUGAR, Items.REDSTONE, Items.SPIDER_EYE, Items.GLASS_BOTTLE, Items.GUNPOWDER};
                    out.add(new ItemStack(witchLoot[rng.nextInt(witchLoot.length)], 1 + rng.nextInt(2)));
                } else if ("arm_right".equals(bone)) {
                    out.add(new ItemStack(Items.STICK));
                }
            }
            case "guardian", "elder_guardian" -> {
                if ("tail".equals(bone) || bone.startsWith("fin_")) {
                    out.add(new ItemStack(Items.PRISMARINE_SHARD));
                } else if ("body".equals(bone)) {
                    if ("elder_guardian".equals(id)) {
                        out.add(new ItemStack(Items.WET_SPONGE));
                    }
                    addWithLooting(out, Items.PRISMARINE_CRYSTALS, 1, looting, rng);
                    if (rng.nextFloat() < 0.45F) {
                        out.add(new ItemStack(cooked ? Items.COOKED_COD : Items.COD));
                    }
                }
            }
            case "cod", "tropical_fish" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(
                            "tropical_fish".equals(id) ? Items.TROPICAL_FISH : (cooked ? Items.COOKED_COD : Items.COD)));
                    if (rng.nextFloat() < 0.08F) {
                        out.add(new ItemStack(Items.BONE_MEAL));
                    }
                }
            }
            case "salmon" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(cooked ? Items.COOKED_SALMON : Items.SALMON));
                    if (rng.nextFloat() < 0.08F) {
                        out.add(new ItemStack(Items.BONE_MEAL));
                    }
                }
            }
            case "pufferfish" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.PUFFERFISH));
                    if (rng.nextFloat() < 0.08F) {
                        out.add(new ItemStack(Items.BONE_MEAL));
                    }
                }
            }
            case "dolphin" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, cooked ? Items.COOKED_COD : Items.COD, 1, looting, rng);
                }
            }
            case "squid", "glow_squid" -> {
                if (bone.startsWith("tentacles_")) {
                    out.add(new ItemStack("glow_squid".equals(id) ? Items.GLOW_INK_SAC : Items.INK_SAC));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, "glow_squid".equals(id) ? Items.GLOW_INK_SAC : Items.INK_SAC, 1, looting, rng);
                }
            }
            case "slime" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.SLIME_BALL, 1, looting, rng);
                }
            }
            case "magma_cube" -> {
                if ("body".equals(bone) && rng.nextFloat() < 0.65F + 0.15F * looting) {
                    out.add(new ItemStack(Items.MAGMA_CREAM));
                }
            }
            case "shulker" -> {
                if ("body".equals(bone) && rng.nextFloat() < 0.55F + 0.12F * looting) {
                    out.add(new ItemStack(Items.SHULKER_SHELL));
                }
            }
            case "strider" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.STRING, 2, looting, rng);
                }
            }
            case "mooshroom" -> {
                if (bone.contains("ribs")) {
                    out.add(new ItemStack(cooked ? Items.COOKED_BEEF : Items.BEEF));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, cooked ? Items.COOKED_BEEF : Items.BEEF, 1, looting, rng);
                } else if (bone.startsWith("leg_back_") && rng.nextBoolean()) {
                    out.add(new ItemStack(Items.BONE));
                }
            }
            case "rabbit" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(cooked ? Items.COOKED_RABBIT : Items.RABBIT));
                    if (rng.nextFloat() < 0.12F + 0.04F * looting) {
                        out.add(new ItemStack(Items.RABBIT_FOOT));
                    }
                }
            }
            case "hoglin" -> {
                if (bone.contains("ribs")) {
                    out.add(new ItemStack(cooked ? Items.COOKED_PORKCHOP : Items.PORKCHOP));
                } else if ("body".equals(bone)) {
                    addWithLooting(out, cooked ? Items.COOKED_PORKCHOP : Items.PORKCHOP, 2, looting, rng);
                }
            }
            case "zoglin" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.ROTTEN_FLESH, 2, looting, rng);
                }
            }
            case "polar_bear" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, cooked ? Items.COOKED_COD : Items.COD, 1, looting, rng);
                } else if (bone.contains("ribs") && rng.nextBoolean()) {
                    out.add(new ItemStack(cooked ? Items.COOKED_SALMON : Items.SALMON));
                }
            }
            case "ravager" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.SADDLE));
                } else if (bone.contains("ribs")) {
                    out.add(new ItemStack(Items.BONE, 2));
                }
            }
            case "turtle" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.SEAGRASS, 1 + rng.nextInt(2)));
                }
            }
            case "parrot" -> {
                if (bone.startsWith("wing_") || "body".equals(bone)) {
                    out.add(new ItemStack(Items.FEATHER));
                }
            }
            case "cat" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, Items.STRING, 1, looting, rng);
                }
            }
            case "panda" -> {
                if ("body".equals(bone)) {
                    out.add(new ItemStack(Items.BAMBOO));
                }
            }
            case "piglin", "piglin_brute", "zombified_piglin" -> {
                if ("zombified_piglin".equals(id)) {
                    if (bone.contains("ribs")) {
                        out.add(new ItemStack(Items.ROTTEN_FLESH));
                    } else if ("body".equals(bone)) {
                        out.add(new ItemStack(Items.GOLD_NUGGET, 1 + rng.nextInt(2 + looting)));
                        if (rng.nextFloat() < 0.04F + 0.02F * looting) {
                            out.add(new ItemStack(Items.GOLD_INGOT));
                        }
                    }
                } else if ("body".equals(bone) && rng.nextFloat() < 0.25F) {
                    out.add(new ItemStack(Items.GOLD_NUGGET, 2));
                }
            }
            case "skeleton_horse", "zombie_horse" -> {
                if ("body".equals(bone)) {
                    addWithLooting(out, "skeleton_horse".equals(id) ? Items.BONE : Items.ROTTEN_FLESH, 2, looting, rng);
                }
            }
            case "horse", "donkey", "mule", "llama", "trader_llama", "camel", "goat" -> {
                if ("body".equals(bone) && !species.hasPrepStage()) {
                    out.add(new ItemStack(Items.LEATHER));
                } else if (bone.contains("ribs")) {
                    out.add(new ItemStack(Items.BONE));
                }
            }
            default -> {
                if ("body".equals(bone) && (species.tissueType == TissueType.RED_MEAT || species.tissueType == TissueType.ROTTEN_UNDEAD)) {
                    if (rng.nextFloat() < 0.45F) {
                        out.add(new ItemStack(Items.BONE));
                    }
                }
            }
        }
        return out;
    }

    private static void collectHeadDrop(List<ItemStack> out, String id, RandomSource rng, int looting) {
        Item skull = switch (id) {
            case "zombie" -> Items.ZOMBIE_HEAD;
            case "skeleton" -> Items.SKELETON_SKULL;
            case "creeper" -> Items.CREEPER_HEAD;
            case "piglin" -> Items.PIGLIN_HEAD;
            case "ender_dragon" -> Items.DRAGON_HEAD;
            default -> null;
        };
        if ("wither_skeleton".equals(id)) {
            if (rng.nextFloat() < 0.08F + 0.02F * looting) {
                out.add(new ItemStack(Items.WITHER_SKELETON_SKULL));
            }
        } else if ("ender_dragon".equals(id)) {
            out.add(new ItemStack(Items.DRAGON_HEAD));
        } else if (skull != null && rng.nextFloat() < 0.12F + 0.04F * looting) {
            out.add(new ItemStack(skull));
        } else if ("skeleton".equals(id) || "stray".equals(id) || "bogged".equals(id)) {
            out.add(new ItemStack(Items.BONE));
        }
    }

    private static void addWithLooting(List<ItemStack> out, Item item, int baseCount, int looting, RandomSource rng) {
        int count = baseCount + (looting > 0 ? rng.nextInt(looting + 1) : 0);
        if (count > 0) {
            out.add(new ItemStack(item, count));
        }
    }

    public static void dropStack(ServerLevel level, Vec3 pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(level, pos.x, pos.y + 0.08D, pos.z, stack);
        item.setDeltaMovement(
                (level.random.nextDouble() - 0.5D) * 0.08D,
                0.20D + level.random.nextDouble() * 0.06D,
                (level.random.nextDouble() - 0.5D) * 0.08D
        );
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }
}
