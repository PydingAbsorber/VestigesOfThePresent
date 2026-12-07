package com.pyding.vp.mixin;

import com.pyding.vp.client.render.FrozenItemVisuals;
import com.pyding.vp.client.render.VPOutlineLayer;
import com.pyding.vp.item.EventHorizon;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public abstract class FrozenItemRendererMixin {
    @ModifyVariable(method="appendItemLayers",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private ItemStack vp$original(ItemStack item) { return FrozenItemVisuals.original(item); }
    @Inject(method="updateForTopItem",at=@At("TAIL"))
    private void vp$mark(ItemStackRenderState output,ItemStack item,ItemDisplayContext context,Level level,ItemOwner owner,int seed,CallbackInfo ci) {
        if(!(FrozenItemVisuals.original(item).getItem() instanceof EventHorizon)) return;
        VPItemRenderStateAccess access=(VPItemRenderStateAccess)(Object)output;
        for(int i=0;i<access.vp$activeLayers();i++) ((VPOutlineLayer)(Object)access.vp$layers()[i]).vp$setOutline(true);
        output.setAnimated();
    }
}
