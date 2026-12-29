package com.pyding.vp.fabric;

import dev.emi.trinkets.api.SlotReference;
import net.minecraft.world.entity.LivingEntity;

public record SlotContext(LivingEntity entity, SlotReference slot) {}
