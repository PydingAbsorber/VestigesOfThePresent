package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.item.vestiges.NightmareDevourer;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Entity.class, priority = 0)
public abstract class VPEntityMixin {

    @Inject(method = "isInBubbleColumn",at = @At("RETURN"),cancellable = true, require = 1)
    protected void isInBubbleColumn(CallbackInfoReturnable<Boolean> cir){
        if(EntityData.of((Entity) (Object) this).getLong("VPWet") > System.currentTimeMillis()){
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isInRain",at = @At("RETURN"),cancellable = true, require = 1)
    protected void isInRain(CallbackInfoReturnable<Boolean> cir){
        if(EntityData.of((Entity) (Object) this).getLong("VPWet") > System.currentTimeMillis()){
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isInWater",at = @At("RETURN"),cancellable = true, require = 1)
    protected void isInWater(CallbackInfoReturnable<Boolean> cir){
        if(EntityData.of((Entity) (Object) this).getLong("VPWet") > System.currentTimeMillis()){
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true, require = 1)
    protected void teleportMixin(CallbackInfoReturnable<Boolean> cir) {
        if (!VPUtil.canTeleport((Entity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "teleportTo(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void vp$teleportLocal(CallbackInfo ci) {
        if (!VPUtil.canTeleport((Entity) (Object) this)) ci.cancel();
    }

    @Inject(method = "isRemoved",at = @At("HEAD"),cancellable = true, require = 1)
    protected void isAlive(CallbackInfoReturnable<Boolean> cir){
        Entity entity = (Entity)(Object)this;
        if(entity instanceof Player player) {
            boolean roflan = VPUtil.isRoflanEbalo(player);
            if (VPUtil.isTracking(player)) VPUtil.printTrack("isAliveMix isRoflan: " + roflan, player);
            if (roflan) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "getBoundingBox", at = @At("HEAD"), cancellable = true)
    private void getBoundingBoxMixin(CallbackInfoReturnable<AABB> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player) {
            ItemStack stack = VPUtil.getVestigeStack(NightmareDevourer.class, player);
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof NightmareDevourer nightmareDevourer
                    && Vestige.isTripleStellar(stack) && nightmareDevourer.isUltimateActive(stack)) {
                cir.setReturnValue(new AABB(player.getX(), player.getY(), player.getZ(), player.getX(), player.getY(), player.getZ()));
            }
        }
    }
}
