package com.pyding.vp.mixin;

import com.pyding.vp.client.render.FrozenItemVisuals;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({CustomHeadLayer.class, ElytraLayer.class})
public abstract class FrozenEquipmentRendererMixin {
    @ModifyVariable(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At(value = "STORE"), ordinal = 0)
    private ItemStack vp$originalEquipment(ItemStack stack) {
        return FrozenItemVisuals.original(stack);
    }
}
