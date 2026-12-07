package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.item.FrozenItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public class FrozenCurioRenderer implements ICurioRenderer {
    @Override public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext slotContext, PoseStack poses, SubmitNodeCollector collector, int light, S state, RenderLayerParent<S,M> parent, EntityRendererProvider.Context context, float yRotation, float xRotation) {
        ItemStack original = FrozenItemVisuals.original(stack);
        if (original.isEmpty() || FrozenItem.isFrozen(original)) return;
        ICurioRenderer.get(original).render(original,slotContext,poses,collector,light,state,parent,context,yRotation,xRotation);
    }
}
