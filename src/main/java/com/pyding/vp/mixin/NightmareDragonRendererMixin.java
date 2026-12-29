package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pyding.vp.client.render.NightmareSurfaceRenderer;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonRenderer.class)
public abstract class NightmareDragonRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void vp$scaleDragon(EnderDragon entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (VPUtil.isNightmareBoss(entity)) poses.scale(3F, 3F, 3F);
    }

    @Redirect(method = "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EnderDragonRenderer$DragonModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V", ordinal = 1))
    private void vp$dragonSurface(EnderDragonRenderer.DragonModel model, PoseStack modelPoses, VertexConsumer original, int packedLight, int overlay, float red, float green, float blue, float alpha,
                                  EnderDragon entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        if (VPUtil.isNightmareBoss(entity) && entity.dragonDeathTime == 0 && NightmareSurfaceRenderer.render(entity, model, ((EnderDragonRenderer) (Object) this).getTextureLocation(entity), modelPoses, buffers, packedLight, overlay)) return;
        model.renderToBuffer(modelPoses, original, packedLight, overlay, red, green, blue, alpha);
    }
}
