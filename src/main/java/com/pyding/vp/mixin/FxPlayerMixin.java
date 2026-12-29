package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.BallFx;
import com.pyding.vp.client.render.CatFx;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player who has turned into lightning or runs with the clones is drawn by the effects. */
@Mixin(PlayerRenderer.class)
public abstract class FxPlayerMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void vp$hide(AbstractClientPlayer player, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (BallFx.isFlying(player) || CatFx.isRunning(player)) ci.cancel();
    }
}
