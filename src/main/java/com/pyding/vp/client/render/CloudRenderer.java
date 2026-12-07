package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.CloudEntity;
import com.pyding.vp.entity.models.CloudEntityModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class CloudRenderer extends EntityRenderer<CloudEntity, CloudRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/models/green_cloud.png");
    private final CloudEntityModel<State> model = new CloudEntityModel<>(CloudEntityModel.createBodyLayer().bakeRoot());
    private static final int[] SEQUENCE = {8,6,4,6,8,10,12,14,12,10};
    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public CloudRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(CloudEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        int tick = entity.tickCount % 80;
        state.scale = tick < SEQUENCE.length ? SEQUENCE[tick] : 10;
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.scale(10, state.scale, state.scale);
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0, -1.9F, 0);
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
