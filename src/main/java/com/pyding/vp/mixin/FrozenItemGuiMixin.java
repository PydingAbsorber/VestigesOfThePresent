package com.pyding.vp.mixin;

import com.pyding.vp.client.render.FrozenItemVisuals;
import com.pyding.vp.item.FrozenItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class FrozenItemGuiMixin {
    @Unique
    private static final Identifier vp$ICE_FRAME = Identifier.fromNamespaceAndPath("vp", "textures/gui/frozen_frame.png");

    @Inject(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V", at = @At("TAIL"))
    private void vp$drawIceFrame(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, CallbackInfo ci) {
        if (!FrozenItem.isFrozen(stack)) return;
        GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) (Object) this;
        graphics.blit(RenderPipelines.GUI_TEXTURED, vp$ICE_FRAME, x, y, 0, 0, 16, 16, 16, 16);
    }

    @ModifyVariable(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack vp$renderOriginalDecorations(ItemStack stack) {
        return FrozenItemVisuals.original(stack);
    }
}
