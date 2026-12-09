package com.realisticbutchery.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.realisticbutchery.butchery.TissueType;
import com.realisticbutchery.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Tissue-tinted particle options for viscous blood droplets ({@link ModParticles#BLOOD_DROPLET})
 * and fine arterial mist puffs ({@link ModParticles#BLOOD_MIST}).
 */
public record BloodParticleOptions(
        float r,
        float g,
        float b,
        float scale,
        boolean arterialJet,
        boolean mist
) implements ParticleOptions {
    public static final MapCodec<BloodParticleOptions> DROPLET_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.FLOAT.fieldOf("r").forGetter(BloodParticleOptions::r),
            Codec.FLOAT.fieldOf("g").forGetter(BloodParticleOptions::g),
            Codec.FLOAT.fieldOf("b").forGetter(BloodParticleOptions::b),
            Codec.FLOAT.fieldOf("scale").forGetter(BloodParticleOptions::scale),
            Codec.BOOL.optionalFieldOf("arterial_jet", false).forGetter(BloodParticleOptions::arterialJet)
    ).apply(inst, (r, g, b, s, jet) -> new BloodParticleOptions(r, g, b, s, jet, false)));

    public static final MapCodec<BloodParticleOptions> MIST_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.FLOAT.fieldOf("r").forGetter(BloodParticleOptions::r),
            Codec.FLOAT.fieldOf("g").forGetter(BloodParticleOptions::g),
            Codec.FLOAT.fieldOf("b").forGetter(BloodParticleOptions::b),
            Codec.FLOAT.fieldOf("scale").forGetter(BloodParticleOptions::scale)
    ).apply(inst, (r, g, b, s) -> new BloodParticleOptions(r, g, b, s, false, true)));

    public static final StreamCodec<RegistryFriendlyByteBuf, BloodParticleOptions> STREAM_CODEC = StreamCodec.of(
            (buf, opt) -> {
                buf.writeFloat(opt.r());
                buf.writeFloat(opt.g());
                buf.writeFloat(opt.b());
                buf.writeFloat(opt.scale());
                buf.writeBoolean(opt.arterialJet());
                buf.writeBoolean(opt.mist());
            },
            buf -> new BloodParticleOptions(
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    public static BloodParticleOptions forTissue(TissueType tissue, float scale, boolean arterialJet) {
        if (tissue == null) {
            return new BloodParticleOptions(0.76F, 0.05F, 0.05F, scale, arterialJet, false);
        }
        return new BloodParticleOptions(
                tissue.dropletColor.x(),
                tissue.dropletColor.y(),
                tissue.dropletColor.z(),
                scale,
                arterialJet,
                false
        );
    }

    public static BloodParticleOptions mistForTissue(TissueType tissue, float scale) {
        if (tissue == null) {
            return new BloodParticleOptions(0.76F, 0.05F, 0.05F, scale, false, true);
        }
        return new BloodParticleOptions(
                tissue.dropletColor.x(),
                tissue.dropletColor.y(),
                tissue.dropletColor.z(),
                scale,
                false,
                true
        );
    }

    @Override
    public ParticleType<?> getType() {
        return this.mist ? ModParticles.BLOOD_MIST.get() : ModParticles.BLOOD_DROPLET.get();
    }
}
