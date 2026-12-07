package com.pyding.vp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.NightmareSurfaceRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonRenderer.class)
public abstract class NightmareDragonRendererMixin {
    @Unique private static final Identifier VP_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",ordinal=0,shift=At.Shift.AFTER))
    private void vp$scale(EnderDragonRenderState state,PoseStack poses,SubmitNodeCollector nodes,CameraRenderState camera,CallbackInfo ci) {
        if(Boolean.TRUE.equals(state.getRenderData(NightmareSurfaceRenderer.DRAGON_BOSS))) poses.scale(3F,3F,3F);
    }
    @Redirect(method="submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/Identifier;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private <S> void vp$surface(SubmitNodeCollector nodes,Model<? super S> model,S state,PoseStack poses,Identifier texture,int light,int overlay,int outline,ModelFeatureRenderer.CrumblingOverlay crumble) {
        nodes.submitModel(model,state,poses,texture,light,overlay,outline,crumble);
        if(state instanceof EnderDragonRenderState dragon && dragon.deathTime==0 && VP_TEXTURE.equals(texture)) {
            Integer color=dragon.getRenderData(NightmareSurfaceRenderer.COLOR);
            if(color!=null) nodes.submitModel(model,state,poses,NightmareSurfaceRenderer.type(texture),light,overlay,color,null,0,null);
        }
    }
}
