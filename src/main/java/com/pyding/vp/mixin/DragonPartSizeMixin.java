package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.EnderDragonPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderDragonPart.class)
public abstract class DragonPartSizeMixin {
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void vp$nightmarePartSize(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EnderDragonPart part = (EnderDragonPart) (Object) this;
        if (part.parentMob != null && VPUtil.isNightmareBoss(part.parentMob)) {
            EntityDimensions size = cir.getReturnValue();
            cir.setReturnValue(size.fixed() ? EntityDimensions.fixed(size.width() * 3F, size.height() * 3F) : size.scale(3F));
        }
    }
}
