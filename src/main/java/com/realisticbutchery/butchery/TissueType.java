package com.realisticbutchery.butchery;

import com.realisticbutchery.RealisticButcheryMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Vector3f;

/**
 * Defines internal anatomical tissue palettes, blood/ichor pool behavior,
 * droplet particle tints, and cutting/thud acoustic profiles across all 82 Minecraft mobs.
 */
public enum TissueType {
    RED_MEAT("red_meat", true, 0xFFFFFFFF, new Vector3f(0.90F, 0.04F, 0.05F), false,
            SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.MUD_FALL),
    POULTRY("poultry", true, 0xFFFFFFFF, new Vector3f(0.90F, 0.04F, 0.05F), false,
            SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.WOOL_FALL),
    ROTTEN_UNDEAD("rotten_undead", true, 0xFF4F6B36, new Vector3f(0.32F, 0.44F, 0.21F), false,
            SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.MUD_FALL),
    SKELETAL_BONE("skeletal_bone", false, 0x00000000, new Vector3f(0.86F, 0.84F, 0.78F), false,
            SoundEvents.BONE_BLOCK_BREAK, SoundEvents.BONE_BLOCK_FALL),
    CREEPER_GUNPOWDER("creeper_gunpowder", true, 0xFF4C4E52, new Vector3f(0.34F, 0.35F, 0.37F), false,
            SoundEvents.SAND_BREAK, SoundEvents.GRASS_FALL),
    ENDER_VOID("ender_void", true, 0xFF7A28B8, new Vector3f(0.58F, 0.18F, 0.85F), true,
            SoundEvents.AMETHYST_BLOCK_BREAK, SoundEvents.SOUL_SAND_FALL),
    ARTHROPOD_CHITIN("arthropod_chitin", true, 0xFF7CA83A, new Vector3f(0.49F, 0.66F, 0.23F), false,
            SoundEvents.HONEY_BLOCK_BREAK, SoundEvents.WOOD_FALL),
    SEA_FISH("sea_fish", true, 0xFFCC4A52, new Vector3f(0.80F, 0.28F, 0.32F), false,
            SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.WOOL_FALL),
    IRON_CONSTRUCT("iron_construct", false, 0x00000000, new Vector3f(0.75F, 0.77F, 0.80F), false,
            SoundEvents.IRON_GOLEM_HURT, SoundEvents.ANVIL_LAND),
    SNOW_CONSTRUCT("snow_construct", false, 0x00000000, new Vector3f(0.92F, 0.96F, 1.00F), false,
            SoundEvents.SNOW_BREAK, SoundEvents.SNOW_FALL),
    ELEMENTAL_FIRE("elemental_fire", true, 0xFFD9581A, new Vector3f(0.95F, 0.42F, 0.10F), true,
            SoundEvents.NETHERRACK_BREAK, SoundEvents.BASALT_FALL),
    SLIME_GEL("slime_gel", true, 0xFF5CE65C, new Vector3f(0.38F, 0.88F, 0.36F), false,
            SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.SLIME_BLOCK_FALL),
    SCULK_SOUL("sculk_soul", true, 0xFF15C8C8, new Vector3f(0.08F, 0.78F, 0.78F), true,
            SoundEvents.SCULK_BLOCK_BREAK, SoundEvents.SCULK_CATALYST_BREAK),
    WIND_SPIRIT("wind_spirit", false, 0x00000000, new Vector3f(0.76F, 0.88F, 0.96F), true,
            SoundEvents.AMETHYST_CLUSTER_BREAK, SoundEvents.POWDER_SNOW_FALL);

    public final String id;
    public final ResourceLocation tissueTexture;
    public final boolean hasBloodPool;
    public final int poolTintArgb;
    public final Vector3f dropletColor;
    public final boolean emissiveInterior;
    public final SoundEvent cutFleshSound;
    public final SoundEvent thudSound;

    TissueType(
            String id,
            boolean hasBloodPool,
            int poolTintArgb,
            Vector3f dropletColor,
            boolean emissiveInterior,
            SoundEvent cutFleshSound,
            SoundEvent thudSound
    ) {
        this.id = id;
        this.tissueTexture = ResourceLocation.fromNamespaceAndPath(
                RealisticButcheryMod.MOD_ID,
                "textures/entity/tissue/tissue_" + id + ".png"
        );
        this.hasBloodPool = hasBloodPool;
        this.poolTintArgb = poolTintArgb;
        this.dropletColor = dropletColor;
        this.emissiveInterior = emissiveInterior;
        this.cutFleshSound = cutFleshSound;
        this.thudSound = thudSound;
    }
}
