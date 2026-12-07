package com.pyding.vp.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface VPItemRenderStateAccess {
    @Accessor("layers") ItemStackRenderState.LayerRenderState[] vp$layers();
    @Accessor("activeLayerCount") int vp$activeLayers();
}
