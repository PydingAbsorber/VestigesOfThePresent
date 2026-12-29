package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.EventHorizonOutlineRenderer;
import com.pyding.vp.item.EventHorizon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class EventHorizonItemRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", shift = At.Shift.AFTER))
    private void vp$eventHorizonOutline(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack poses,
                                        MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (EventHorizonOutlineRenderer.ENABLED && stack.getItem() instanceof EventHorizon) {
            EventHorizonOutlineRenderer.render(stack, context, model, poses, buffers, light, overlay);
        }
    }
}
