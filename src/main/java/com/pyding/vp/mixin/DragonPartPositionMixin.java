package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragon.class)
public abstract class DragonPartPositionMixin {
    @Inject(method = "tickPart(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragonPart;DDD)V", at = @At("HEAD"), cancellable = true)
    private void vp$positionNightmarePart(EnderDragonPart part, double x, double y, double z, CallbackInfo ci) {
        EnderDragon dragon = (EnderDragon) (Object) this;
        if (!VPUtil.isNightmareBoss(dragon)) return;
        var dimensions = part.getDimensions(part.getPose());
        if (Math.abs(part.getBbWidth() - dimensions.width()) > 0.001F || Math.abs(part.getBbHeight() - dimensions.height()) > 0.001F) {
            part.refreshDimensions();
        }
        part.setPos(dragon.getX() + x * 3D, dragon.getY() + y * 3D, dragon.getZ() + z * 3D);
        ci.cancel();
    }
}
