package com.pyding.vp.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pyding.vp.client.render.BallFx;
import com.pyding.vp.client.render.FxEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The storm of the Ball Lightning darkens the fog and the sky at the horizon. */
@Mixin(FogRenderer.class)
public abstract class FxFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void vp$stormFog(Camera camera, float partial, ClientLevel level, int distance, float darken, CallbackInfo ci) {
        FxEvents.Fog fog = new FxEvents.Fog(partial, fogRed, fogGreen, fogBlue);
        BallFx.darkenFog(fog);
        if (fog.getRed() == fogRed && fog.getGreen() == fogGreen && fog.getBlue() == fogBlue) return;
        fogRed = fog.getRed();
        fogGreen = fog.getGreen();
        fogBlue = fog.getBlue();
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
    }
}
