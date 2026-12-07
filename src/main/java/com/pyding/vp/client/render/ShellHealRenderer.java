package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.ShellHealEntity;
import com.pyding.vp.entity.models.ShellhealModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class ShellHealRenderer extends EntityRenderer<ShellHealEntity, ShellHealRenderer.State> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/models/shellheal_texture.png");
    private final ShellhealModel<State> model = new ShellhealModel<>(ShellhealModel.createBodyLayer().bakeRoot());

    public static class State extends EntityRenderState {
        float scale, angle;
        int pearls;
        boolean pink;
    }
    public ShellHealRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(ShellHealEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.angle = (System.currentTimeMillis() % 36000) / 20F;
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        poses.mulPose(Axis.XP.rotationDegrees(180));
        poses.translate(0,-1.5F,0);
        poses.mulPose(Axis.YP.rotationDegrees(-state.angle));
        collector.submitModel(model, state, poses, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE, null);
        poses.popPose();
        super.submit(state, poses, collector, camera);
    }
}
