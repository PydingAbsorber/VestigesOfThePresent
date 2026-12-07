package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.entity.models.OysterModel;
import com.pyding.vp.entity.models.PearlModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class OysterRenderer extends EntityRenderer<HungryOyster, OysterRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/models/oyster_texture.png");
    private final OysterModel<State> model = new OysterModel<>(OysterModel.createBodyLayer().bakeRoot());
    private static final Identifier PEARL = Identifier.fromNamespaceAndPath("vp", "textures/models/common_pearl.png");
    private final PearlModel<State> pearl = new PearlModel<>(PearlModel.createBodyLayer().bakeRoot());
    private static final Identifier PINK = Identifier.fromNamespaceAndPath("vp", "textures/models/pearl.png");

    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public OysterRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(HungryOyster entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.pink = entity.getPersistentData().getBooleanOr("VPCool", false);
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.scale(3,3,3);
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0,-1.5F,0);
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), state.lightCoords, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        collector.submitModel(pearl, state, poses, RenderTypes.entityTranslucent(state.pink ? PINK : PEARL), state.lightCoords, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
