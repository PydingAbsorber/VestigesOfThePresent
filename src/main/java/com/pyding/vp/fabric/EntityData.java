package com.pyding.vp.fabric;

import com.pyding.vp.capability.VestigeCap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public interface EntityData {
    CompoundTag vp$data();
    VestigeCap vp$progress();
    boolean vp$wasLoaded();

    static boolean wasLoaded(Entity entity) {
        return ((EntityData) entity).vp$wasLoaded();
    }

    static CompoundTag of(Entity entity) {
        return ((EntityData) entity).vp$data();
    }
}
