package com.pyding.vp.mixin;

import com.pyding.vp.client.render.DevourerVisualState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class DevourerRendererCullingMixin {
    @Inject(method = "getBoundingBoxForCulling", at = @At("HEAD"), cancellable = true)
    private void vp$astralCulling(Entity entity, CallbackInfoReturnable<AABB> cir) {
        if (entity instanceof Player player && DevourerVisualState.isAstral(player))
            cir.setReturnValue(player.getDimensions(player.getPose()).makeBoundingBox(player.position()));
    }
}
