package com.pyding.vp.mixin;

import com.pyding.vp.client.render.BallFx;
import com.pyding.vp.client.render.CatFx;
import com.pyding.vp.client.render.FxEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Effects that cover the world but not the HUD. */
@Mixin(Gui.class)
public abstract class FxScreenMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void vp$behindHud(GuiGraphics graphics, DeltaTracker partial, CallbackInfo ci) {
        FxEvents.Screen screen = new FxEvents.Screen(graphics, partial.getGameTimeDeltaPartialTick(false));
        BallFx.darkenScreen(screen);
        CatFx.screen(screen);
    }
}
