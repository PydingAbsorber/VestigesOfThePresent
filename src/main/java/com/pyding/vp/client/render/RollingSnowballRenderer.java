package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pyding.vp.entity.RollingSnowball;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class RollingSnowballRenderer extends EntityRenderer<RollingSnowball, RollingSnowballRenderer.State> {
    private static final Identifier SNOW = Identifier.fromNamespaceAndPath("vp", "textures/entity/rolling_snowball.png");

    private static final List<IceBoxGeometry.Box> SPARKLE_BOX = List.of(new IceBoxGeometry.Box(-1, -1, -1, 1, 1, 1, 0));

    public RollingSnowballRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8F;
    }

    public static class State extends EntityRenderState { float roll, yaw; double time; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(RollingSnowball entity, State state, float partialTick) {
        super.extractRenderState(entity,state,partialTick);
        state.roll=entity.getRoll(partialTick);
        state.yaw=entity.getRollingYaw();
        state.time=entity.level().getGameTime()%24000L+partialTick;
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState cameraState) {
        float roll=state.roll;
        double radians=Math.toRadians(roll);
        double height=Math.abs(Math.cos(radians))+Math.abs(Math.sin(radians));
        int packedLight=state.lightCoords;
        poses.pushPose();
        poses.translate(0,height,0);
        poses.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        poses.mulPose(Axis.XP.rotationDegrees(roll));
        for (int face=0;face<6;face++) {
            poses.pushPose();
            rotateFace(poses,face);
            collector.submitCustomGeometry(poses,RenderTypes.entityCutout(SNOW),(pose,snow)->quad(snow,pose,-1,-1,1,1,1,0,1,255,255,255,255,packedLight));
            poses.popPose();
        }
        Vec3 camera=cameraState.pos.subtract(state.x,state.y,state.z).subtract(0,height,0).yRot((float)Math.toRadians(state.yaw)).xRot((float)radians);
        IceSurfaceRenderer.renderSnowSparkles(poses,collector,SPARKLE_BOX,camera,state.ageInTicks,state.time);
        poses.popPose();
        super.submit(state,poses,collector,cameraState);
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
