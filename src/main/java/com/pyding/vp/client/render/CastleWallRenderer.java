package com.pyding.vp.client.render;

import com.pyding.vp.entity.castle.CastleWallEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public final class CastleWallRenderer extends EntityRenderer<CastleWallEntity, net.minecraft.client.renderer.entity.state.EntityRenderState> {
    public CastleWallRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    @Override public boolean shouldRender(CastleWallEntity entity,Frustum frustum,double x,double y,double z) { return false; }
    @Override public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState() { return new net.minecraft.client.renderer.entity.state.EntityRenderState(); }
}
