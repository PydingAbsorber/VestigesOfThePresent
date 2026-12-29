package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.item.EventHorizon;
import com.pyding.vp.item.MysteryChest;
import com.pyding.vp.item.StellarFragment;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.GradientUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import com.pyding.vp.util.VPUtil;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStack.class)
public abstract class VPItemStackMixin {


    @Inject(method = "inventoryTick", at = @At("HEAD"))
    private void vp$restoreBookCurse(Level level, Entity owner, int slot, boolean selected, CallbackInfo ci) {
        ItemStack stack = (ItemStack)(Object)this;
        if (!level.isClientSide && (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) && com.pyding.vp.util.ForgeCompat.readTag(stack).contains("VPEnchant")) {
            VPUtil.restoreBookEnchantments(stack, level.registryAccess(), System.currentTimeMillis(), EntityData.of(owner).getLong("VPEnchant"));
        }
    }

    @Inject(method = "getHoverName",at = @At("HEAD"),cancellable = true, require = 1)
    private void descMixin(CallbackInfoReturnable<Component> cir){
        ItemStack stack = (ItemStack)(Object)this;
        if(stack.getItem() instanceof Vestige && Vestige.isStellar(stack)){
            cir.setReturnValue(GradientUtil.stellarGradient(stack.getItem().getName(stack).getString().substring(2)));
        }
        if(stack.getItem() instanceof StellarFragment || stack.getItem() instanceof EventHorizon)
            cir.setReturnValue(GradientUtil.stellarGradient(stack.getItem().getName(stack).getString()));
        if(stack.getItem() instanceof MysteryChest)
            cir.setReturnValue(GradientUtil.customGradient(stack.getItem().getName(stack).getString(),GradientUtil.MYSTERY));
    }
}
