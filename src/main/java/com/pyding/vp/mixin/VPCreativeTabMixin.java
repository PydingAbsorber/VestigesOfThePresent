package com.pyding.vp.mixin;

import com.pyding.vp.item.ModCreativeModTab;
import com.pyding.vp.util.GradientUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CreativeModeTab.class)
public abstract class VPCreativeTabMixin {



    @Inject(method = "getDisplayName",at = @At("HEAD"),cancellable = true, require = 1)
    private void descMixin(CallbackInfoReturnable<Component> cir){
        if (ModCreativeModTab.VP_TAB.isPresent() && (Object)this == ModCreativeModTab.VP_TAB.get()) {
            cir.setReturnValue(GradientUtil.customGradient(Component.translatable("itemGroup.vptab").getString().replaceFirst("^§.", ""),GradientUtil.PURPLE_DARK_PURPLE));
        }
    }
}
