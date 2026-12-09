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
 * Heavy ballistic blood droplet that arcs away from blade cuts and limb severing, then flattens
 * and coagulates on blocks before fading out.
 */
public class BloodDropletParticle extends TextureSheetParticle {
    private final float baseScale;
    private final float baseR;
    private final float baseG;
    private final float baseB;
    private boolean splattered;

    protected BloodDropletParticle(
            ClientLevel level,
            double x, double y, double z,
            double xd, double yd, double zd,
            BloodParticleOptions options
    ) {
        super(level, x, y, z, xd, yd, zd);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = options.arterialJet() ? 0.036F : 0.030F;
        this.baseScale = (0.024F + this.random.nextFloat() * 0.018F) * Mth.clamp(options.scale(), 0.5F, 1.75F);
        this.quadSize = this.baseScale;
        this.lifetime = 34 + this.random.nextInt(22);
        this.hasPhysics = true;

        float shade = 0.84F + this.random.nextFloat() * 0.24F;
        this.baseR = Mth.clamp(options.r() * shade, 0.04F, 1.0F);
        this.baseG = Mth.clamp(options.g() * shade, 0.01F, 1.0F);
        this.baseB = Mth.clamp(options.b() * shade, 0.01F, 1.0F);
        this.setColor(this.baseR, this.baseG, this.baseB);
        this.alpha = 0.96F;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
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

        if (!this.onGround) {
            this.yd -= this.gravity;
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.975D;
            this.zd *= 0.975D;
            this.roll += (float) (this.xd - this.zd) * 1.4F;
        } else {
            this.xd = 0.0D;
            this.yd = 0.0D;
            this.zd = 0.0D;
            if (!this.splattered) {
                this.splattered = true;
                this.quadSize = this.baseScale * 1.18F;
                this.setColor(this.baseR * 0.68F, this.baseG * 0.55F, this.baseB * 0.55F);
            }
        }

        int remaining = this.lifetime - this.age;
        if (remaining < 14) {
            this.alpha = Math.max(0.0F, (remaining / 14.0F) * 0.95F);
        }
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
            BloodDropletParticle particle = new BloodDropletParticle(level, x, y, z, xd, yd, zd, options);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}
