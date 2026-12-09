package com.realisticbutchery.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Second-order spring-damper kinematic integrator providing organic anticipation,
 * overshoot, and smooth settle across first-person hands, weapons, camera lenses,
 * and ragdoll carcass reaction waves.
 */
public final class AnimationSpring {
    private AnimationSpring() {
    }

    public static final class SpringFloat {
        private float value;
        private float prevValue;
        private float velocity;

        public SpringFloat(float initialValue) {
            this.value = initialValue;
            this.prevValue = initialValue;
        }

        public void step(float target, float stiffness, float damping, float dtSeconds) {
            this.prevValue = this.value;
            int subSteps = 4;
            float h = dtSeconds / (float) subSteps;
            for (int i = 0; i < subSteps; i++) {
                float force = (target - this.value) * stiffness - this.velocity * damping;
                this.velocity += force * h;
                this.value += this.velocity * h;
            }
            if (Math.abs(target - this.value) < 1.0E-4F && Math.abs(this.velocity) < 1.0E-4F) {
                this.value = target;
                this.velocity = 0.0F;
            }
        }

        public void addImpulse(float impulseVel) {
            this.velocity += impulseVel;
        }

        public void snap(float v) {
            this.value = v;
            this.prevValue = v;
            this.velocity = 0.0F;
        }

        public float get(float partialTick) {
            return Mth.lerp(partialTick, this.prevValue, this.value);
        }

        public float current() {
            return this.value;
        }
    }

    public static final class SpringVec3 {
        private final SpringFloat x;
        private final SpringFloat y;
        private final SpringFloat z;

        public SpringVec3(Vec3 initial) {
            this.x = new SpringFloat((float) initial.x);
            this.y = new SpringFloat((float) initial.y);
            this.z = new SpringFloat((float) initial.z);
        }

        public void step(Vec3 target, float stiffness, float damping, float dtSeconds) {
            this.x.step((float) target.x, stiffness, damping, dtSeconds);
            this.y.step((float) target.y, stiffness, damping, dtSeconds);
            this.z.step((float) target.z, stiffness, damping, dtSeconds);
        }

        public void addImpulse(double vx, double vy, double vz) {
            this.x.addImpulse((float) vx);
            this.y.addImpulse((float) vy);
            this.z.addImpulse((float) vz);
        }

        public void snap(Vec3 v) {
            this.x.snap((float) v.x);
            this.y.snap((float) v.y);
            this.z.snap((float) v.z);
        }

        public Vec3 get(float partialTick) {
            return new Vec3(this.x.get(partialTick), this.y.get(partialTick), this.z.get(partialTick));
        }

        public Vec3 current() {
            return new Vec3(this.x.current(), this.y.current(), this.z.current());
        }
    }
}
