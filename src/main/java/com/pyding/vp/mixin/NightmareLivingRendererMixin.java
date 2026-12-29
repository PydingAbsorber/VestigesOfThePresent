package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pyding.vp.client.render.NightmareSurfaceRenderer;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntityRenderer.class)
public abstract class NightmareLivingRendererMixin {
    @Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void vp$nightmareSurface(EntityModel<?> model, PoseStack poses, VertexConsumer original, int light, int overlay, float red, float green, float blue, float alpha,
                                     LivingEntity entity, float yaw, float partialTick, PoseStack outer, MultiBufferSource buffers, int packedLight) {
        if (VPUtil.isNightmareBoss(entity) || EntityData.of(entity).getBoolean("VPWinterAstral")
                || entity instanceof net.minecraft.world.entity.player.Player player && com.pyding.vp.client.render.DevourerVisualState.isAstral(player)) {
            @SuppressWarnings("unchecked") LivingEntityRenderer<LivingEntity, ?> renderer = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
            if (NightmareSurfaceRenderer.render(entity, model, renderer.getTextureLocation(entity), poses, buffers, light, overlay)) return;
        }
        model.renderToBuffer(poses, original, light, overlay, red, green, blue, alpha);
    }
}
