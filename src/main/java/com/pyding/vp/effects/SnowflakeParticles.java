package com.pyding.vp.effects;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import java.util.function.Supplier;
import com.pyding.vp.fabric.ModRegistry;

public final class SnowflakeParticles {
    private static final ModRegistry<ParticleType<?>> TYPES = new ModRegistry<>(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE, "vp");
    public static final Supplier<SimpleParticleType> SNOWFLAKE = TYPES.register("snowflake_effect", () -> net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple());

    public static void register() {}
}
