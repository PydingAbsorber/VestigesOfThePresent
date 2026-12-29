package com.pyding.vp.mixin;

import com.pyding.vp.util.SoulGuardian;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Warden.class)
public abstract class SoulWardenMixin {
    @Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true)
    private void vp$guardTarget(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Warden warden = (Warden)(Object)this;
        if (SoulGuardian.owned(warden))
            cir.setReturnValue(target instanceof LivingEntity living && SoulGuardian.hostile(warden, living));
        else if (target instanceof LivingEntity living && com.pyding.vp.util.SoulGuardianAggro.canEngage(warden, living))
            cir.setReturnValue(true);
    }
    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/warden/Warden;applyDarknessAround(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;I)V"))
    private void vp$guardDarkness(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, Entity source, int range) {
        if (!SoulGuardian.owned((Warden)(Object)this)) Warden.applyDarknessAround(level, pos, source, range);
    }
}
