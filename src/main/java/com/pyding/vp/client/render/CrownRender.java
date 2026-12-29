package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.models.CrownModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.emi.trinkets.api.SlotReference;

public class CrownRender implements TrinketRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/item/models/crown_texture.png");
    private final CrownModel<LivingEntity> model = new CrownModel<>(CrownModel.createBodyLayer().bakeRoot());
    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void render(ItemStack stack, SlotReference slot, EntityModel<? extends LivingEntity> parentModel, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light, LivingEntity wearer, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(parentModel instanceof HeadedModel headed) || wearer == null) return;
        matrixStack.pushPose();
        try {
            headed.getHead().translateAndRotate(matrixStack);
            matrixStack.translate(0.0F, 0.0F, 0.0F);
            model.prepareMobModel(wearer, limbSwing, limbSwingAmount, partialTicks);
            model.setupAnim(wearer, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            model.renderToBuffer(matrixStack, renderTypeBuffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        } finally {
            matrixStack.popPose();
        }
    }
}
