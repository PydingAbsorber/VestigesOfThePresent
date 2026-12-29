package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pyding.vp.entity.RollingSnowball;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class RollingSnowballRenderer extends EntityRenderer<RollingSnowball> {
    private static final ResourceLocation SNOW = ResourceLocation.fromNamespaceAndPath("vp", "textures/entity/rolling_snowball.png");

    private static final List<IceBoxGeometry.Box> SPARKLE_BOX = List.of(new IceBoxGeometry.Box(-1, -1, -1, 1, 1, 1, 0));

    public RollingSnowballRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8F;
    }

    @Override
    public ResourceLocation getTextureLocation(RollingSnowball entity) {
        return SNOW;
    }

    @Override
    public void render(RollingSnowball entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        float roll = entity.getRoll(partialTick);
        double radians = Math.toRadians(roll);
        poseStack.pushPose();
        double height = Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians));
        poseStack.translate(0, height, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getRollingYaw()));
        poseStack.mulPose(Axis.XP.rotationDegrees(roll));
        VertexConsumer snow = buffers.getBuffer(RenderType.entityCutoutNoCull(SNOW));
        for (int face = 0; face < 6; face++) {
            poseStack.pushPose();
            rotateFace(poseStack, face);
            quad(snow, poseStack.last(), -1, -1, 1, 1, 1, 0, 1, 255, 255, 255, 255, packedLight);
            poseStack.popPose();
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(partialTick)).subtract(0, height, 0)
                .yRot((float) Math.toRadians(entity.getRollingYaw())).xRot((float) radians);
        double time = entity.level().getGameTime() % 24000L + partialTick;
        IceSurfaceRenderer.renderSnowSparkles(poseStack.last(), buffers, SPARKLE_BOX, camera, entity.tickCount + partialTick, time);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, packedLight);
    }

    private static void rotateFace(PoseStack poses, int face) {
        if (face < 4) {
            if (face != 0) poses.mulPose(Axis.YP.rotationDegrees(face * 90));
        } else poses.mulPose(Axis.XP.rotationDegrees(face == 4 ? 90 : -90));
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, float minX, float minY, float maxX, float maxY, float z, float minU, float maxU, int r, int g, int b, int a, int light) {
        vertex(consumer, pose, minX, minY, z, minU, 1, r, g, b, a, light);
        vertex(consumer, pose, maxX, minY, z, maxU, 1, r, g, b, a, light);
        vertex(consumer, pose, maxX, maxY, z, maxU, 0, r, g, b, a, light);
        vertex(consumer, pose, minX, maxY, z, minU, 0, r, g, b, a, light);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int r, int g, int b, int a, int light) {
        consumer.addVertex(pose.pose(), x, y, z).setColor(r, g, b, a).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
