package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.ShellHealEntity;
import com.pyding.vp.entity.models.ShellhealModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class ShellHealRenderer extends EntityRenderer<ShellHealEntity> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(VestigesOfThePresent.MODID,"textures/item/models/shellheal_texture.png");
    public ShellHealRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ShellHealEntity p_114482_) {
        return TEXTURE;
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void render(ShellHealEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float scale = 1;
        poseStack.scale(scale,scale,scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        poseStack.translate(0.0, -1.5, 0.0);
        float angle = (System.currentTimeMillis() % 36000) / 20.0f;
        poseStack.mulPose(Axis.YP.rotationDegrees(-angle));
        Player player = Minecraft.getInstance().player;
        ShellhealModel<LivingEntity> model = new ShellhealModel<>(ShellhealModel.createBodyLayer().bakeRoot());
        model.setupAnim(player, 50, 50, partialTicks, 50, 50);
        model.prepareMobModel(player, 50, 50, partialTicks);
        model.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucent(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }
}
