package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.EasterEggEntity;
import com.pyding.vp.entity.models.EasterEggModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class EasterEggRenderer extends EntityRenderer<EasterEggEntity, EasterEggRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/models/easter_egg_entity.png");
    private final EasterEggModel<State> model = new EasterEggModel<>(EasterEggModel.createBodyLayer().bakeRoot());

    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public EasterEggRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(EasterEggEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.scale(2,2,2);
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0,-1.5F,0);
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
