package com.pyding.vp.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pyding.vp.client.render.FrozenItemVisuals;
import com.pyding.vp.item.FrozenItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class FrozenItemGuiMixin {
    @Unique
    private static final ResourceLocation vp$ICE_FRAME = ResourceLocation.fromNamespaceAndPath("vp", "textures/gui/frozen_frame.png");

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V", at = @At("TAIL"))
    private void vp$drawIceFrame(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, int guiOffset, CallbackInfo ci) {
        if (!FrozenItem.isFrozen(stack)) return;
        GuiGraphics graphics = (GuiGraphics) (Object) this;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 190 + guiOffset);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(vp$ICE_FRAME, x, y, 0, 0, 16, 16, 16, 16);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    @ModifyVariable(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack vp$renderOriginalDecorations(ItemStack stack) {
        return FrozenItemVisuals.original(stack);
    }
}
