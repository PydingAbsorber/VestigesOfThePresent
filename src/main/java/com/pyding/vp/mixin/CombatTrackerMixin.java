package com.pyding.vp.mixin;

import com.pyding.vp.item.vestiges.CatEars;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The place that knows how much health a hit has really taken, after all events and protection. */
@Mixin(CombatTracker.class)
public abstract class CombatTrackerMixin {
    @Shadow @Final private LivingEntity mob;

    @Inject(method = "recordDamage", at = @At("HEAD"))
    private void vp$lifesteal(DamageSource source, float damage, CallbackInfo ci) {
        if (source.getEntity() instanceof ServerPlayer player) CatEars.onDamageDealt(player, mob, damage);
    }
}
