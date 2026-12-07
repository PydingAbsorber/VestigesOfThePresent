package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pyding.vp.entity.winter.WinterGift;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class WinterGiftRenderer extends EntityRenderer<WinterGift, WinterGiftRenderer.State> {
    private static final Identifier RED = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift.png");
    private static final Identifier GREEN = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift_green.png");
    private static final Identifier PURPLE = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift_purple.png");
    private static final Identifier ORANGE = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift_orange.png");
    private static final Identifier BLUE = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift_blue.png");
    private static final Identifier CYAN = Identifier.fromNamespaceAndPath("vp", "textures/entity/winter_gift_cyan.png");
    private static final float PIXEL = 0.05625F;

    public WinterGiftRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4F;
    }

    private static Identifier getTextureLocation(WinterGift entity) {
        return switch (entity.color()) {
            case 0x2EB036 -> GREEN;
            case 0x8C52CC -> PURPLE;
            case 0xED9121 -> ORANGE;
            case 0x4F8CFF -> BLUE;
            case 0x3BC8C8 -> CYAN;
            default -> RED;
        };
    }

    public static class State extends EntityRenderState { Identifier texture; float rotation, eased; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(WinterGift entity, State state, float partial) {
        super.extractRenderState(entity,state,partial);
        state.texture=getTextureLocation(entity);
        state.rotation=(entity.getUUID().hashCode() & 15)*22.5F;
        float open=entity.opening(partial);
        state.eased=1-(1-open)*(1-open);
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        int light=state.lightCoords;
        RenderType type=RenderTypes.entityCutout(state.texture);
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(state.rotation));
        poses.scale(PIXEL,PIXEL,PIXEL);
        collector.submitCustomGeometry(poses,type,(p,consumer)-> {
        sides(consumer, p, light, -7, 0, -7, 7, 10, 7, 0, 0, 14, 10);
        face(consumer,p,light,0,-1,0,32,0,14,14,-7,0,-7,7,0,-7,7,0,7,-7,0,7);
        face(consumer,p,light,0,1,0,48,0,14,1,-6,1,6,6,1,6,6,1,-6,-6,1,-6);
        face(consumer,p,light,0,0,-1,48,16,12,9,6,1,6,-6,1,6,-6,10,6,6,10,6);
        face(consumer,p,light,0,0,1,48,16,12,9,-6,1,-6,6,1,-6,6,10,-6,-6,10,-6);
        face(consumer,p,light,-1,0,0,48,16,12,9,6,1,-6,6,1,6,6,10,6,6,10,-6);
        face(consumer,p,light,1,0,0,48,16,12,9,-6,1,6,-6,1,-6,-6,10,-6,-6,10,6);
        face(consumer,p,light,0,1,0,32,16,14,1,-7,10,7,7,10,7,7,10,6,-7,10,6);
        face(consumer,p,light,0,1,0,32,16,14,1,-7,10,-6,7,10,-6,7,10,-7,-7,10,-7);
        face(consumer,p,light,0,1,0,32,16,14,1,-7,10,6,-6,10,6,-6,10,-6,-7,10,-6);
        face(consumer,p,light,0,1,0,32,16,14,1,6,10,6,7,10,6,7,10,-6,6,10,-6);
        });
        poses.translate(0,10,-7);
        poses.mulPose(Axis.XP.rotationDegrees(-105F*state.eased));
        collector.submitCustomGeometry(poses,type,(p,consumer)-> {
        sides(consumer,p,light,-8,0,-1,8,6,15,0,16,16,6);
        face(consumer,p,light,0,1,0,0,32,16,16,-8,6,15,8,6,15,8,6,-1,-8,6,-1);
        face(consumer,p,light,0,-1,0,16,32,16,16,-8,0,-1,8,0,-1,8,0,15,-8,0,15);
        });
        poses.popPose();
        super.submit(state,poses,collector,camera);
    }

    private static void sides(VertexConsumer c, PoseStack.Pose p, int light, float x, float y, float z, float X, float Y, float Z, int u, int v, int w, int h) {
        face(c,p,light,0,0,1,u,v,w,h,x,y,Z,X,y,Z,X,Y,Z,x,Y,Z);
        face(c,p,light,0,0,-1,u,v,w,h,X,y,z,x,y,z,x,Y,z,X,Y,z);
        face(c,p,light,1,0,0,u,v,w,h,X,y,Z,X,y,z,X,Y,z,X,Y,Z);
        face(c,p,light,-1,0,0,u,v,w,h,x,y,z,x,y,Z,x,Y,Z,x,Y,z);
    }

    private static void face(VertexConsumer c, PoseStack.Pose p, int light, float nx, float ny, float nz, int u, int v, int w, int h, float... vertices) {
        for (int i = 0; i < 4; i++) {
            c.addVertex(p.pose(), vertices[i * 3], vertices[i * 3 + 1], vertices[i * 3 + 2])
                    .setColor(255, 255, 255, 255)
                    .setUv((u + (i == 1 || i == 2 ? w : 0)) / 64F, (v + (i < 2 ? h : 0)) / 64F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }
}
