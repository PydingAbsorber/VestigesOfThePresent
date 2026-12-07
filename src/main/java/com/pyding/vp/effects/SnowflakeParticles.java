package com.pyding.vp.effects;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class SnowflakeParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES, "vp");
    public static final RegistryObject<SimpleParticleType> SNOWFLAKE = TYPES.register("snowflake_effect", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}
