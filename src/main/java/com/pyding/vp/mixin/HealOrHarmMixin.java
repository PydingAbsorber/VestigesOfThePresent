package com.pyding.vp.mixin;

import com.pyding.vp.capability.VestigeCapProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Instant Health and Instant Damage override the method of the common effect without calling it. */
@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
public abstract class HealOrHarmMixin {

    @Inject(method = "applyInstantenousEffect", at = @At("HEAD"), require = 1)
    private void vp$countEffect(Entity source, Entity owner, LivingEntity entity, int amplifier, double scale, CallbackInfo ci) {
        if (entity instanceof Player player) {
            String id = ((MobEffect) (Object) this).getDescriptionId();
            VestigeCapProvider.get(player).ifPresent(cap -> cap.addEffect(id, player));
        }
    }
}
