package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.entity.HunterKiller;
import com.pyding.vp.entity.models.Hunter;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class VestigeHunterKillerRenderer extends MobRenderer<HunterKiller,LivingEntityRenderState,Hunter<LivingEntityRenderState>> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("vp","textures/models/hunter.png");
    public VestigeHunterKillerRenderer(EntityRendererProvider.Context context) {
        super(context,new Hunter<>(context.bakeLayer(Hunter.LAYER_LOCATION)),2);
    }
    @Override public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
    @Override public Identifier getTextureLocation(LivingEntityRenderState state) { return TEXTURE; }
    @Override public void submit(LivingEntityRenderState state,PoseStack poses,SubmitNodeCollector collector,CameraRenderState camera) {
        poses.pushPose();
        poses.scale(4,4,4);
        super.submit(state,poses,collector,camera);
        poses.popPose();
    }
}
