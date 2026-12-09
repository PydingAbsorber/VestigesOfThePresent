package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pyding.vp.client.render.DevourerVisualState;
import com.pyding.vp.client.render.NightmareSurfaceRenderer;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntityRenderer.class)
public abstract class NightmareLivingRendererMixin {
    @ModifyVariable(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("STORE"), ordinal = 0)
    private VertexConsumer vp$nightmareBuffer(VertexConsumer original, LivingEntity entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers) {
        if (VPUtil.isNightmareBoss(entity) || entity.getPersistentData().getBoolean("VPWinterAstral")
                || entity instanceof Player player && DevourerVisualState.isAstral(player)) {
            @SuppressWarnings("unchecked") LivingEntityRenderer<LivingEntity, ?> renderer = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
            return NightmareSurfaceRenderer.buffer(entity, renderer.getTextureLocation(entity), buffers, original);
        }
        return original;
    }
}
