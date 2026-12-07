package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.models.CrownModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public class CrownRender implements ICurioRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(VestigesOfThePresent.MODID, "textures/item/models/crown_texture.png");
    private final CrownModel<LivingEntity> model = new CrownModel<>(CrownModel.createBodyLayer().bakeRoot());
    @OnlyIn(Dist.CLIENT)
    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext, PoseStack matrixStack, RenderLayerParent<T, M> renderLayerParent, MultiBufferSource renderTypeBuffer, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        LivingEntity wearer = slotContext.entity();
        if (!(renderLayerParent.getModel() instanceof HeadedModel headed) || wearer == null) return;
        matrixStack.pushPose();
        try {
            headed.getHead().translateAndRotate(matrixStack);
            matrixStack.translate(0.0F, 0.0F, 0.0F);
            model.prepareMobModel(wearer, limbSwing, limbSwingAmount, partialTicks);
            model.setupAnim(wearer, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            model.renderToBuffer(matrixStack, renderTypeBuffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        } finally {
            matrixStack.popPose();
        }
    }
}
