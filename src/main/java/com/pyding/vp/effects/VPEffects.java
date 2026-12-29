package com.pyding.vp.effects;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import java.util.function.Supplier;
import com.pyding.vp.fabric.ModRegistry;

public class VPEffects {
    public static final ModRegistry<MobEffect> EFFECTS =
            new ModRegistry<>(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT, "vp");

    public static final Supplier<MobEffect> VIP_EFFECT =
            EFFECTS.register("vip_effect", VipEffect::new);

    public static final Supplier<MobEffect> ANTI_SHIELD = EFFECTS.register("anti_shield", AntiShieldEffect::new);
    public static final Supplier<MobEffect> ANTI_TELEPORT = EFFECTS.register("anti_teleport", AntiTeleportEffect::new);
    public static final Supplier<MobEffect> BOUND = EFFECTS.register("bound", BoundEffect::new);
    public static final Supplier<MobEffect> DISAPPOINED = EFFECTS.register("disappointed", DisappointedEffect::new);
    public static final Supplier<MobEffect> SILENCE = EFFECTS.register("silence", SilenceEffect::new);
    public static final Supplier<MobEffect> ORCHESTRA = EFFECTS.register("orchestra", SilenceEffect::new);

    public static final Supplier<FrostEffect> FROST = EFFECTS.register("frost", FrostEffect::new);

    public static void register() {}
}
