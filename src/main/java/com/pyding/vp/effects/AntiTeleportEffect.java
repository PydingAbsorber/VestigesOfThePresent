package com.pyding.vp.effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class AntiTeleportEffect extends MobEffect {

    public AntiTeleportEffect() {
        super(MobEffectCategory.NEUTRAL, 0xffd700);
    }

    @Override
    public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LivingEntity entity, int amplifier) {
        return true;
    }
}
