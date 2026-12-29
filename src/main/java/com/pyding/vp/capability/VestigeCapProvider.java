package com.pyding.vp.capability;

import com.pyding.vp.fabric.EntityData;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class VestigeCapProvider {
    private VestigeCapProvider() {}

    public static Optional<VestigeCap> get(Entity entity) {
        return entity instanceof Player ? Optional.of(((EntityData) entity).vp$progress()) : Optional.empty();
    }
}
