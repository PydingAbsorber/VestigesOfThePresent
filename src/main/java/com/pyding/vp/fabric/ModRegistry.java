package com.pyding.vp.fabric;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

public record ModRegistry<T>(Registry<T> registry, String namespace) {
    public <I extends T> Supplier<I> register(String name, Supplier<I> factory) {
        I value = Registry.register(registry, ResourceLocation.fromNamespaceAndPath(namespace, name), factory.get());
        return () -> value;
    }
}
