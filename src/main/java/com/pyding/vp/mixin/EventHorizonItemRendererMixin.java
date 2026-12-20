package com.pyding.vp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.EventHorizonOutlineRenderer;
import com.pyding.vp.client.render.VPOutlineLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public abstract class EventHorizonItemRendererMixin implements VPOutlineLayer {
    @Unique private boolean vp$outline;
    @Override public void vp$setOutline(boolean enabled) { vp$outline=enabled; }
    @Inject(method="clear",at=@At("HEAD"))
    private void vp$clear(CallbackInfo ci) { vp$outline=false; }
    @WrapOperation(method="submit",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"))
    private void vp$submit(SubmitNodeCollector nodes,PoseStack poses,ItemDisplayContext context,int light,int overlay,int outline,int[] tints,List<BakedQuad> quads,ItemStackRenderState.FoilType foil,Operation<Void> original) {
        original.call(nodes,poses,context,light,overlay,outline,tints,quads,foil);
        if(vp$outline) EventHorizonOutlineRenderer.submit(poses,nodes,context,quads,light,overlay);
    }
}
