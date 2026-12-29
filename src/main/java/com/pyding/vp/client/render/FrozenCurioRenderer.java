package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.item.FrozenItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.emi.trinkets.api.SlotReference;

public class FrozenCurioRenderer implements TrinketRenderer {
    @Override
    public void render(ItemStack stack, SlotReference slot, EntityModel<? extends LivingEntity> parentModel, PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity wearer, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack original = FrozenItemVisuals.original(stack);
        if (original.isEmpty() || FrozenItem.isFrozen(original)) return;
        TrinketRendererRegistry.getRenderer(original.getItem()).ifPresent(renderer -> renderer.render(original, slot, parentModel, poseStack, buffers, light, wearer, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch));
    }
}
