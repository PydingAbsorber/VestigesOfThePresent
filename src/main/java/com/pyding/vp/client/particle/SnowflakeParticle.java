package com.pyding.vp.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

public final class SnowflakeParticle extends TextureSheetParticle {
    private final float phase;

    private SnowflakeParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        xd = vx;
        yd = vy;
        zd = vz;
        gravity = 0.025F;
        friction = 0.94F;
        hasPhysics = false;
        lifetime = 18 + random.nextInt(12);
        quadSize = 0.15F + random.nextFloat() * 0.17F;
        phase = random.nextFloat() * 6.2831855F;
        roll = phase;
        oRoll = roll;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += 0.13F;
        alpha = Math.min(1F, (lifetime - age) / 7F) * (0.68F + 0.32F * (float) Math.sin(phase + age * 0.65F));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SnowflakeParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
