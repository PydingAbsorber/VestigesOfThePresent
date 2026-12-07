package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.item.models.CrownModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public class CrownRender implements ICurioRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/models/crown_texture.png");
    private final CrownModel<LivingEntityRenderState> model = new CrownModel<>(CrownModel.createBodyLayer().bakeRoot());
    @Override public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext slotContext, PoseStack poses, SubmitNodeCollector collector, int light, S state, RenderLayerParent<S, M> parent, EntityRendererProvider.Context context, float yRotation, float xRotation) {
        if (!(parent.getModel() instanceof HeadedModel headed)) return;
        poses.pushPose();
        try {
            headed.getHead().translateAndRotate(poses);
            poses.translate(0,0.0F,0);
            collector.order(1).submitModel(model,state,poses,RenderTypes.entityTranslucent(TEXTURE),light,OverlayTexture.NO_OVERLAY,-1,null,state.outlineColor,null);
        } finally { poses.popPose(); }
    }
}
