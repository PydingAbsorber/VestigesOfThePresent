package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.SillySeashell;
import com.pyding.vp.entity.models.SeashellModel;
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

public class SeashellRenderer extends EntityRenderer<SillySeashell, SeashellRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/models/silly_seashell.png");
    private final SeashellModel<State> model = new SeashellModel<>(SeashellModel.createBodyLayer().bakeRoot());
    private static final Identifier PEARL = Identifier.fromNamespaceAndPath("vp", "textures/models/common_pearl.png");
    private final PearlModel<State> pearl = new PearlModel<>(PearlModel.createBodyLayer().bakeRoot());

    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public SeashellRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(SillySeashell entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.pearls = Math.max(0,entity.getPersistentData().getIntOr("VPPeals",0));
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.scale(3,3,3);
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0,-1.5F,0);
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        for (int i=0;i<state.pearls;i++) {
            collector.submitModel(pearl, state, poses, RenderTypes.entityTranslucent(PEARL), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
            poses.translate(0,2+i,0);
        }
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
