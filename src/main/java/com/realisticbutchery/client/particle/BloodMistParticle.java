package com.realisticbutchery.client.particle;

import com.realisticbutchery.particle.BloodParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

/**
 * Rapidly expanding translucent blood-mist spray emitted when cutting into flesh or severing limbs.
 */
public class BloodMistParticle extends TextureSheetParticle {
    private final float startSize;
    private final float spinRate;

    protected BloodMistParticle(
            ClientLevel level,
            double x, double y, double z,
            double xd, double yd, double zd,
            BloodParticleOptions options
    ) {
        super(level, x, y, z, xd, yd, zd);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = 0.012F;
        this.startSize = (0.048F + this.random.nextFloat() * 0.034F) * Mth.clamp(options.scale(), 0.5F, 1.55F);
        this.quadSize = this.startSize;
        this.lifetime = 10 + this.random.nextInt(7);
        this.hasPhysics = true;

        float shade = 0.80F + this.random.nextFloat() * 0.25F;
        this.setColor(
                Mth.clamp(options.r() * shade, 0.04F, 1.0F),
                Mth.clamp(options.g() * shade, 0.01F, 1.0F),
                Mth.clamp(options.b() * shade, 0.01F, 1.0F)
        );
        this.alpha = 0.45F;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.spinRate = (this.random.nextFloat() - 0.5F) * 0.22F;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        float u = (float) this.age / (float) this.lifetime;
        this.quadSize = this.startSize * (1.0F + 0.85F * u);
        this.alpha = 0.45F * (1.0F - u * u);
        this.roll += this.spinRate;

        this.yd -= this.gravity;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.82D;
        this.yd *= 0.84D;
        this.zd *= 0.82D;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<BloodParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                BloodParticleOptions options,
                ClientLevel level,
                double x, double y, double z,
                double xd, double yd, double zd
        ) {
            BloodMistParticle particle = new BloodMistParticle(level, x, y, z, xd, yd, zd, options);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}
