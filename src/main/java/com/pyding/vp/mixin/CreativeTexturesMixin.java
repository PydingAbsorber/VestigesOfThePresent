package com.pyding.vp.mixin;

import com.pyding.vp.item.ModCreativeModTab;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeTexturesMixin {
    @Shadow private static CreativeModeTab selectedTab;
    @Unique private static final ResourceLocation VP_BACKGROUND = ResourceLocation.fromNamespaceAndPath("vp", "textures/gui/background.png");

    @ModifyArg(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V", ordinal = 0), index = 0)
    private ResourceLocation vp$background(ResourceLocation vanilla) {
        return selectedTab == ModCreativeModTab.VP_TAB.get() ? VP_BACKGROUND : vanilla;
    }
}
