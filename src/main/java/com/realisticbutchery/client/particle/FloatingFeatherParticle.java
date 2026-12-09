package com.realisticbutchery.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Gently fluttering, spinning white down-feather particle spawned when plucking tufts.
 */
public class FloatingFeatherParticle extends TextureSheetParticle {
    private final float spinSpeed;
    private final float flutterPhase;

    protected FloatingFeatherParticle(
            ClientLevel level,
            double x, double y, double z,
            double xd, double yd, double zd
    ) {
        super(level, x, y, z, xd, yd, zd);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = 0.015F;
        this.quadSize = 0.09F + this.random.nextFloat() * 0.05F;
        this.lifetime = 55 + this.random.nextInt(30);
        this.hasPhysics = true;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.spinSpeed = (this.random.nextFloat() - 0.5F) * 0.44F;
        this.flutterPhase = this.random.nextFloat() * Mth.TWO_PI;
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
            float t = this.age * 0.24F + this.flutterPhase;
            this.xd += Mth.sin(t) * 0.0022D;
            this.zd += Mth.cos(t * 0.9F) * 0.0022D;
            this.roll += this.spinSpeed;
        }

        this.yd = Math.max(this.yd - this.gravity, -0.045D);
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.94D;
        this.zd *= 0.94D;
        if (this.onGround) {
            this.xd *= 0.72D;
            this.zd *= 0.72D;
        }

        int remaining = this.lifetime - this.age;
        if (remaining < 12) {
            this.alpha = Math.max(0.0F, remaining / 12.0F);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType type,
                ClientLevel level,
                double x, double y, double z,
                double xd, double yd, double zd
        ) {
            FloatingFeatherParticle particle = new FloatingFeatherParticle(level, x, y, z, xd, yd, zd);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}
