package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.client.render.FxEvents;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera of this version has no roll of its own. */
@Mixin(GameRenderer.class)
public abstract class FxCameraRollMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V", shift = At.Shift.AFTER))
    private void vp$roll(float partial, long time, PoseStack pose, CallbackInfo ci) {
        if (FxEvents.roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(FxEvents.roll));
    }
}
