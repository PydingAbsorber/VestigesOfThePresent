package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.FrozenEntityRenderer;
import com.pyding.vp.fabric.EntityData;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.TropicalFish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class RenderLivingEventsMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void vp$scale(LivingEntity entity, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (VPUtil.isNightmareBoss(entity)) poses.scale(3, 3, 3);
        if (entity instanceof TropicalFish && EntityData.of(entity).getLong("VPEating") > 0) {
            float scale = Math.min(10, (System.currentTimeMillis() - EntityData.of(entity).getLong("VPEating")) / 10000f);
            poses.scale(scale, scale, scale);
        }
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("TAIL"))
    private void vp$frozen(LivingEntity entity, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (FreezeMechanics.isFullyFrozen(entity)) FrozenEntityRenderer.render(entity, poses, buffers, partial);
    }
}
