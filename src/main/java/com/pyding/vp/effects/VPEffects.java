package com.pyding.vp.effects;

import net.minecraft.core.Registry;

import net.minecraft.core.Holder;

import net.minecraft.world.effect.MobEffect;
import java.util.function.Supplier;

public class VPEffects {
    public static final Holder<MobEffect> VIP_EFFECT =
            register("vip_effect", VipEffect::new);

    public static final Holder<MobEffect> ANTI_SHIELD = register("anti_shield", AntiShieldEffect::new);
    public static final Holder<MobEffect> ANTI_TELEPORT = register("anti_teleport", AntiTeleportEffect::new);
    public static final Holder<MobEffect> BOUND = register("bound", BoundEffect::new);
    public static final Holder<MobEffect> DISAPPOINED = register("disappointed", DisappointedEffect::new);
    public static final Holder<MobEffect> SILENCE = register("silence", SilenceEffect::new);
    public static final Holder<MobEffect> ORCHESTRA = register("orchestra", SilenceEffect::new);

    public static final Holder<MobEffect> FROST = register("frost", FrostEffect::new);

    private static Holder<MobEffect> register(String name, Supplier<? extends MobEffect> factory) {
        return Registry.registerForHolder(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("vp", name), factory.get());
    }

    public static void register() {}
}
