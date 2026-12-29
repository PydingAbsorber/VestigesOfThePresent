package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pyding.vp.entity.winter.WinterColdFlake;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class WinterColdFlakeRenderer extends EntityRenderer<WinterColdFlake> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("vp", "textures/particle/snowflake_effect.png");

    public WinterColdFlakeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.12F;
    }

    @Override public ResourceLocation getTextureLocation(WinterColdFlake entity) { return TEXTURE; }

    @Override
    public void render(WinterColdFlake entity, float entityYaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float bob = 0.08F + Mth.sin((entity.tickCount + partialTick) * 0.16F) * 0.04F;
        float spin = entity.spin(partialTick);
        poses.pushPose();
        poses.translate(0, bob, 0);
        poses.mulPose(Axis.YP.rotationDegrees(spin));
        quad(consumer, poses, LightTexture.FULL_BRIGHT, 0.4F);
        poses.mulPose(Axis.YP.rotationDegrees(90));
        quad(consumer, poses, LightTexture.FULL_BRIGHT, 0.4F);
        poses.popPose();
        super.render(entity, entityYaw, partialTick, poses, buffers, light);
    }

    private static void quad(VertexConsumer consumer, PoseStack poses, int light, float size) {
        PoseStack.Pose pose = poses.last();
        consumer.addVertex(pose.pose(), -size, 0, 0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), size, 0, 0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), size, size * 2, 0).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), -size, size * 2, 0).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
