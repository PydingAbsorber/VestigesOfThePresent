package com.pyding.vp.util;

import net.minecraft.world.entity.LivingEntity;

/** Tells whether the current hit came while the target was still protected by the previous one. */
public interface HitWindow {
    boolean vp$wasProtected();

    static boolean isProtected(LivingEntity entity) {
        return ((HitWindow) entity).vp$wasProtected();
    }
}
