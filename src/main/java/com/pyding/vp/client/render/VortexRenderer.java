package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.VortexEntity;
import com.pyding.vp.entity.models.VortexModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class VortexRenderer extends EntityRenderer<VortexEntity, VortexRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/models/vortex.png");
    private final VortexModel<State> model = new VortexModel<>(VortexModel.createBodyLayer().bakeRoot());

    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public VortexRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(VortexEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.scale = 3 + entity.getPersistentData().getStringOr("VPVortexList", "").split(",").length;
        if (entity.tickCount < 20) state.scale /= 20 - entity.tickCount;
        state.angle = (System.currentTimeMillis() % 36000) / 16F;
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.scale(state.scale,state.scale,state.scale);
        poses.mulPose(Axis.YP.rotationDegrees(-state.angle));
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0,-2,0);
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
