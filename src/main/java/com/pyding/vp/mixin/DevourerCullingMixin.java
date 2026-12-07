package com.pyding.vp.mixin;

import com.pyding.vp.client.render.DevourerVisualState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class DevourerCullingMixin {
    @Redirect(method = "shouldRenderAtSqrDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB vp$renderDistanceBounds(Entity entity) {
        if (entity instanceof Player player && DevourerVisualState.isAstral(player)) return vp$visualBounds(player);
        return entity.getBoundingBox();
    }

    @Unique
    private AABB vp$visualBounds(Player player) {
        return player.getDimensions(player.getPose()).makeBoundingBox(player.position());
    }
}
