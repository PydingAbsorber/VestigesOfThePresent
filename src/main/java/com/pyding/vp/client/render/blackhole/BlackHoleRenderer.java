package com.pyding.vp.client.render.blackhole;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pyding.vp.entity.BlackHole;
import com.pyding.vp.item.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class BlackHoleRenderer extends EntityRenderer<BlackHole, BlackHoleRenderer.State> {
    private final ItemModelResolver resolver;
    private ItemStack modelStack = ItemStack.EMPTY;
    private DataComponentMap modelComponents;
    public static class State extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float scale, angle;
    }
    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
        resolver = context.getItemModelResolver();
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(BlackHole entity, State state, float partialTick) {
        super.extractRenderState(entity,state,partialTick);
        float gravity=entity.getPersistentData().getFloatOr("VPGravity",0F);
        state.scale=6+gravity/4;
        if(entity.tickCount<20) state.scale/=20-entity.tickCount;
        else if(entity.tickCount>20*(gravity/4)) state.scale/=entity.tickCount-20*(gravity/4);
        state.angle=(System.currentTimeMillis()%36000)/2F;
        var holder = ModItems.BLACKHOLE_ITEM.get().builtInRegistryHolder();
        if (!holder.areComponentsBound()) {
            state.item.clear();
            return;
        }
        var components = holder.components();
        if (modelStack.isEmpty() || modelComponents != components) {
            modelStack = new ItemStack(holder);
            modelComponents = components;
        }
        resolver.updateForNonLiving(state.item,modelStack,ItemDisplayContext.FIXED,entity);
    }
    @Override public void submit(State state,PoseStack poses,SubmitNodeCollector collector,CameraRenderState camera) {
        poses.pushPose();
        poses.translate(0,2.5F,0);
        poses.scale(state.scale,state.scale,state.scale);
        poses.mulPose(Axis.YP.rotationDegrees(-state.angle));
        poses.scale(0.5F,0.5F,0.5F);
        state.item.submit(poses,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,EntityRenderState.NO_OUTLINE);
        poses.popPose();
        super.submit(state,poses,collector,camera);
    }
}
