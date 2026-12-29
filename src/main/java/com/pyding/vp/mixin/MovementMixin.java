package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.NightmareFlight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Entity.class)
public abstract class MovementMixin {

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void vp$freezeMovement(net.minecraft.world.entity.MoverType type, Vec3 movement, CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.world.entity.LivingEntity living &&
                (com.pyding.vp.util.FreezeMechanics.isFullyFrozen(living) || com.pyding.vp.item.vestiges.CatEars.isStunned(living) || NightmareFlight.controlsMovement(living))) {
            living.setDeltaMovement(Vec3.ZERO);
            ci.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V",at = @At("HEAD"),cancellable = true, require = 1)
    private void setDeltaMovement(Vec3 p_20257_, CallbackInfo info){
        if(VPUtil.isNpc(((EntityVzlom)this).getTypeMix())) {
            info.cancel();
        }
    }

    @Inject(method = "moveTo(Lnet/minecraft/world/phys/Vec3;)V",at = @At("HEAD"),cancellable = true, require = 1)
    private void moveTo(Vec3 p_20257_, CallbackInfo info){
        if(VPUtil.isNpc(((EntityVzlom)this).getTypeMix())) {
            info.cancel();
        }
    }

    @Inject(method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",at = @At("HEAD"), require = 1, cancellable = true)
    private void changeDimension(net.minecraft.world.level.portal.DimensionTransition transition, CallbackInfoReturnable<Entity> cir){
        if(VPUtil.isNpc(((EntityVzlom)this).getTypeMix())) {
            cir.setReturnValue(null);
        }
    }
}
