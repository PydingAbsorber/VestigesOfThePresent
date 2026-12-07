package com.pyding.vp.effects;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SnowflakeParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, "vp");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SNOWFLAKE = TYPES.register("snowflake_effect", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}
