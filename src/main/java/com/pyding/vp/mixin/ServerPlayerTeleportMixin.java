package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The player overrides the teleports of the entity, so the Anti Teleport effect has to stop them here too. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTeleportMixin {

    @Inject(method = "teleportTo(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void vp$antiTeleport0(CallbackInfo ci) {
        if (!VPUtil.canTeleport((ServerPlayer) (Object) this)) ci.cancel();
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void vp$antiTeleport1(CallbackInfo ci) {
        if (!VPUtil.canTeleport((ServerPlayer) (Object) this)) ci.cancel();
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void vp$antiTeleport2(CallbackInfoReturnable<Boolean> cir) {
        if (!VPUtil.canTeleport((ServerPlayer) (Object) this)) cir.setReturnValue(false);
    }
}
