package com.realisticbutchery.registry;

import com.mojang.serialization.MapCodec;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.particle.BloodParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, RealisticButcheryMod.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLOATING_FEATHER =
            PARTICLE_TYPES.register("floating_feather", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, ParticleType<BloodParticleOptions>> BLOOD_DROPLET =
            PARTICLE_TYPES.register("blood_droplet", () -> new ParticleType<>(false) {
                @Override
                public MapCodec<BloodParticleOptions> codec() {
                    return BloodParticleOptions.DROPLET_CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, BloodParticleOptions> streamCodec() {
                    return BloodParticleOptions.STREAM_CODEC;
                }
            });

    public static final DeferredHolder<ParticleType<?>, ParticleType<BloodParticleOptions>> BLOOD_MIST =
            PARTICLE_TYPES.register("blood_mist", () -> new ParticleType<>(false) {
                @Override
                public MapCodec<BloodParticleOptions> codec() {
                    return BloodParticleOptions.MIST_CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, BloodParticleOptions> streamCodec() {
                    return BloodParticleOptions.STREAM_CODEC;
                }
            });

    private ModParticles() {
    }
}
