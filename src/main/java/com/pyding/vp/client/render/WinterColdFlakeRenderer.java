package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pyding.vp.entity.winter.WinterColdFlake;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class WinterColdFlakeRenderer extends EntityRenderer<WinterColdFlake, WinterColdFlakeRenderer.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/particle/snowflake_effect.png");

    public WinterColdFlakeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.12F;
    }

    public static class State extends EntityRenderState { float bob, spin; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(WinterColdFlake entity, State state, float partialTick) {
        super.extractRenderState(entity,state,partialTick);
        state.bob = 0.08F + Mth.sin((entity.tickCount + partialTick) * 0.16F) * 0.04F;
        state.spin = entity.spin(partialTick);
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.translate(0,state.bob,0);
        poses.mulPose(Axis.YP.rotationDegrees(state.spin));
        collector.submitCustomGeometry(poses, RenderTypes.entityCutout(TEXTURE), (pose,consumer) -> quad(consumer,pose,LightCoordsUtil.FULL_BRIGHT,0.4F));
        poses.mulPose(Axis.YP.rotationDegrees(90));
        collector.submitCustomGeometry(poses, RenderTypes.entityCutout(TEXTURE), (pose,consumer) -> quad(consumer,pose,LightCoordsUtil.FULL_BRIGHT,0.4F));
        poses.popPose();
        super.submit(state,poses,collector,camera);
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int light, float size) {
        consumer.addVertex(pose.pose(), -size, 0, 0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), size, 0, 0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), size, size * 2, 0).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose.pose(), -size, size * 2, 0).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
