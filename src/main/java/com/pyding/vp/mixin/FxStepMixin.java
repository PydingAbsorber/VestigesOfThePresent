package com.pyding.vp.mixin;

import com.pyding.vp.client.render.CatFx;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** During the Ultimate of the Cat Ears the player runs up whole blocks. */
@Mixin(LivingEntity.class)
public abstract class FxStepMixin {
    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void vp$highStep(CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof LocalPlayer player && CatFx.hasHighStep(player)) cir.setReturnValue(cir.getReturnValue() + 1);
    }
}
