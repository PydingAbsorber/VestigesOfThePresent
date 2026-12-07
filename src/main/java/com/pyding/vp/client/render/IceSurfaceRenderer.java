package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pyding.vp.entity.castle.CastleGeometry.Side;
import com.pyding.vp.client.render.IceBoxGeometry.Box;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class IceSurfaceRenderer {
    private static final Side[] SIDES = Side.values();
    private static final int[][] CORNERS = {
            {0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1},
            {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}
    };
    private static final RenderType ICE = RenderTypes.entityTranslucentCullItemTarget(IceCastleRenderer.ICE);
    private static final RenderType DUST = RenderTypes.entityTranslucentEmissive(IceCastleRenderer.DUST, false);
    private static final RenderType STARS = RenderTypes.entityTranslucentEmissive(IceCastleRenderer.STARS, false);

    private static final RenderType SNOW_DUST = RenderTypes.entityTranslucentEmissive(net.minecraft.resources.Identifier.fromNamespaceAndPath("vp", "textures/entity/snow_ice_dust.png"), false);
    private static final RenderType SNOW_STARS = RenderTypes.entityTranslucentEmissive(net.minecraft.resources.Identifier.fromNamespaceAndPath("vp", "textures/entity/snow_ice_stars.png"), false);

    private IceSurfaceRenderer() {}

    static void renderIce(PoseStack poses, SubmitNodeCollector collector, List<Box> boxes, Vec3 camera, double age, double time) {
        collector.submitCustomGeometry(poses, ICE, (pose,base) -> {
            for (Box box:boxes) for (Side side:SIDES) {
                face(base,pose,box,side,0.0006F,1F,0F,0F,IceCastleRenderer.ICE_RED,IceCastleRenderer.ICE_GREEN,IceCastleRenderer.ICE_BLUE,side==Side.UP?148:128);
            }
        });
        renderSparkles(poses,collector,boxes,camera,age,time);
    }

    static void renderSparkles(PoseStack poses, SubmitNodeCollector collector, List<Box> boxes, Vec3 camera, double age, double time) {
        collector.submitCustomGeometry(poses,DUST,(pose,out)->drawSparkleLayer(out,pose,boxes,camera,age,time,false,false));
        collector.submitCustomGeometry(poses,STARS,(pose,out)->drawSparkleLayer(out,pose,boxes,camera,age,time,true,false));
    }

    static void renderSnowSparkles(PoseStack poses, SubmitNodeCollector collector, List<Box> boxes, Vec3 camera, double age, double time) {
        collector.submitCustomGeometry(poses,SNOW_DUST,(pose,out)->drawSparkleLayer(out,pose,boxes,camera,age,time,false,true));
        collector.submitCustomGeometry(poses,SNOW_STARS,(pose,out)->drawSparkleLayer(out,pose,boxes,camera,age,time,true,true));
    }

    private static void drawSparkleLayer(VertexConsumer out, PoseStack.Pose pose, List<Box> boxes, Vec3 camera, double age, double time, boolean stars, boolean snow) {
        Vec3 direction = camera.normalize();
        float amount = stars ? -0.026F : 0.015F;
        float scrollU = (float) (time * (stars ? -0.0008 : 0.0017));
        float scrollV = (float) (time * (stars ? 0.0014 : -0.0009));
        for (Box box : boxes) {
            for (Side side : SIDES) {
                if (!facesCamera(box, side, camera)) continue;
                double phase = box.phase() + side.ordinal() * 7 * 0.43;
                float pulse = IceCastleRenderer.twinkle(age, stars ? phase * 1.7 + 1.2 : phase, snow ? (stars ? 0.30F : 0.45F) : (stars ? 0.025F : 0.18F));
                float u = scrollU + (float) (side.x != 0 ? direction.z : direction.x) * amount;
                float v = scrollV + (float) (side.y != 0 ? direction.z : direction.y) * amount;
                face(out, pose, box, side, snow ? (stars ? 0.025F : 0.015F) : (stars ? 0.0035F : 0.0018F), snow ? (stars ? 0.62F : 0.72F) : (stars ? 0.19F : 0.34F),
                        u, v, 255, 255, 255, (int) (pulse * 255));
            }
        }
    }

    private static boolean facesCamera(Box box, Side side, Vec3 camera) {
        return switch (side) {
            case DOWN -> camera.y <= box.y() + 0.004;
            case UP -> camera.y >= box.Y() - 0.004;
            case NORTH -> camera.z <= box.z() + 0.004;
            case SOUTH -> camera.z >= box.Z() - 0.004;
            case WEST -> camera.x <= box.x() + 0.004;
            case EAST -> camera.x >= box.X() - 0.004;
        };
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, Box box, Side side, float offset, float scale,
                             float scrollU, float scrollV, int r, int g, int b, int a) {
        float width = box.X() - box.x();
        float height = box.Y() - box.y();
        float depth = box.Z() - box.z();
        float spanU = side.x != 0 ? depth : width;
        float spanV = side.y != 0 ? depth : height;
        float startU = side.x != 0 ? box.z() : box.x();
        float startV = side.y != 0 ? box.z() : -box.Y();
        float sampleU = Math.max(0.0001F, Math.min(1F, spanU));
        float sampleV = Math.max(0.0001F, Math.min(1F, spanV));
        offset *= Math.max(0.12F, Math.min(1F, Math.min(width, Math.min(height, depth))));
        for (int corner : CORNERS[side.ordinal()]) {
            float x = (corner & 1) == 0 ? box.x() : box.X();
            float y = (corner & 2) == 0 ? box.y() : box.Y();
            float z = (corner & 4) == 0 ? box.z() : box.Z();
            float u = side.x != 0 ? z : x;
            float v = side.y != 0 ? z : -y;
            if (scale < 1F) {
                u = startU + (u - startU) / sampleU;
                v = startV + (v - startV) / sampleV;
            }
            out.addVertex(pose, x + side.x * offset, y + side.y * offset, z + side.z * offset)
                    .setColor(r, g, b, a).setUv(u * scale + scrollU, v * scale + scrollV)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, side.x, side.y, side.z);
        }
    }
}
