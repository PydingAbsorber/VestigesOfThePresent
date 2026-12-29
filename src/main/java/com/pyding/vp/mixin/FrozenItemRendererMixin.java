package com.pyding.vp.mixin;

import com.pyding.vp.client.render.FrozenItemVisuals;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
public abstract class FrozenItemRendererMixin {
    @ModifyVariable(method = "getModel(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)Lnet/minecraft/client/resources/model/BakedModel;", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack vp$originalModel(ItemStack stack) {
        return FrozenItemVisuals.original(stack);
    }

    @ModifyVariable(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack vp$originalRenderStack(ItemStack stack) {
        return FrozenItemVisuals.original(stack);
    }
}
