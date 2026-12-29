package com.pyding.vp.mixin;

import com.pyding.vp.util.HitWindow;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Damage events come when the invulnerability of the new hit is already set, so the old one is remembered here. */
@Mixin(LivingEntity.class)
public abstract class HitWindowMixin implements HitWindow {
    @Unique
    private boolean vp$protected;

    @Inject(method = "hurt", at = @At("HEAD"))
    private void vp$beforeHit(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        vp$protected = ((LivingEntity) (Object) this).invulnerableTime > 10;
    }

    @Override
    public boolean vp$wasProtected() {
        return vp$protected;
    }
}
