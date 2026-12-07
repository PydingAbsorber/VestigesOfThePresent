package com.pyding.vp.mixin;

import com.pyding.vp.client.render.NightmareSurfaceRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntityRenderer.class)
public abstract class NightmareLivingRendererMixin {
    @Shadow public abstract Identifier getTextureLocation(LivingEntityRenderState state);

    @Redirect(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at=@At(value="INVOKE", target="Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void vp$submitNightmareSurface(SubmitNodeCollector nodes, Model<Object> model, Object state, PoseStack poses, net.minecraft.client.renderer.rendertype.RenderType renderType, int light, int overlay, int color, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, int outline, ModelFeatureRenderer.CrumblingOverlay crumble) {
        nodes.submitModel(model, state, poses, renderType, light, overlay, color, sprite, outline, crumble);
        if (!(state instanceof LivingEntityRenderState livingState)) return;
        Integer nightmareColor = livingState.getRenderData(NightmareSurfaceRenderer.COLOR);
        if (nightmareColor != null && renderType != null) {
            nodes.submitModel(model, state, poses, NightmareSurfaceRenderer.type(getTextureLocation(livingState)), light, overlay, nightmareColor, null, 0, null);
        }
    }
}
