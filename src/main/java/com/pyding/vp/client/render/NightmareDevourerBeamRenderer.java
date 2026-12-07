package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.List;

public final class NightmareDevourerBeamRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/entity/devourer_beam.png");
    private static final RenderType CORE = RenderTypes.entityCutout(TEXTURE);
    private static final RenderType HALO = RenderTypes.entityTranslucentEmissive(TEXTURE, false);
    private static final double EYE_SPACING = 0.125;
    private static final double MAX_RENDER_LENGTH = 128;
    private static final double CORE_WIDTH = 0.055;
    private static final double HALO_WIDTH = 0.115;

    private record Beam(Vec3 start, Vec3 end, Vec3 right, Vec3 up, double scale, float time, int side) {}

    private NightmareDevourerBeamRenderer() {}

    private static final ContextKey<List<Beam>> BEAMS = new ContextKey<>(Identifier.fromNamespaceAndPath("vp","devourer_beams"));
    public static void extract(ExtractLevelRenderStateEvent event) {
        event.getRenderState().setRenderData(BEAMS,null);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 camera = event.getCamera().position();
        List<Beam> beams = null;
        for (Player player : mc.level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.position().distanceToSqr(camera) > 192 * 192) continue;
            float range = DevourerVisualState.range(player);
            if (!(range > 0) || !Float.isFinite(range)) continue;
            boolean firstPerson = event.getCamera().entity() == player && !event.getCamera().isDetached();
            Vec3 direction = player.getViewVector(partial).normalize();
            Vec3 right = Vec3.directionFromRotation(0, player.getViewYRot(partial) - 90F).normalize();
            Vec3 up = direction.cross(right).normalize();
            if (firstPerson) {
                var look = event.getCamera().forwardVector();
                var left = event.getCamera().leftVector();
                var vertical = event.getCamera().upVector();
                direction = new Vec3(look.x(), look.y(), look.z()).normalize();
                right = new Vec3(left.x(), left.y(), left.z()).normalize();
                up = new Vec3(vertical.x(), vertical.y(), vertical.z()).normalize();
            }
            double scale = player.getScale();
            Vec3 eye = firstPerson ? camera.add(direction.scale(0.45)).subtract(up.scale(0.19))
                    : player.getEyePosition(partial).add(direction.scale(0.28 * scale));
            double length = Math.min(MAX_RENDER_LENGTH, range);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 start = eye.add(right.scale(side * EYE_SPACING * scale));
                Vec3 end = start.add(direction.scale(length));
                Vec3 clipStart = firstPerson ? camera : player.getEyePosition(partial);
                Vec3 hit = player.level().clip(new ClipContext(clipStart, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                double visible = Math.min(length, hit.subtract(start).dot(direction));
                if (visible < 0.04) continue;
                if (beams == null) beams = new ArrayList<>();
                beams.add(new Beam(start.subtract(camera), start.add(direction.scale(visible)).subtract(camera), right, up, scale, player.tickCount + partial, side));
            }
        }
        if(beams!=null) event.getRenderState().setRenderData(BEAMS,List.copyOf(beams));
    }
    public static void render(SubmitCustomGeometryEvent event) {
        List<Beam> beams=event.getLevelRenderState().getRenderData(BEAMS);
        if(beams==null || beams.isEmpty()) return;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(),CORE,(pose,solid)->{
        for (Beam beam : beams) {
            double width = CORE_WIDTH * beam.scale();
            Vec3 r = beam.right().scale(width), u = beam.up().scale(width);
            Vec3[] corners = {r.add(u), r.subtract(u), r.scale(-1).subtract(u), u.subtract(r)};
            float scroll = -(beam.time() * 0.15F % 1F);
            float v = scroll + (float)beam.start().distanceTo(beam.end()) * 2.5F;
            for (int i = 0; i < 4; i++) {
                Vec3 a = corners[i], b = corners[(i + 1) & 3];
                vertex(solid, pose, beam.start().add(a), 0F, scroll, 255, 45, 72, 255);
                vertex(solid, pose, beam.start().add(b), 1F, scroll, 255, 45, 72, 255);
                vertex(solid, pose, beam.end().add(b), 1F, v, 255, 45, 72, 255);
                vertex(solid, pose, beam.end().add(a), 0F, v, 255, 45, 72, 255);
            }
            for (int i = 0; i < 4; i++) vertex(solid, pose, beam.end().add(corners[i]), (i == 1 || i == 2) ? 1F : 0F, i < 2 ? 0F : 1F, 255, 110, 135, 255);
        }
        });
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(),HALO,(pose,halo)->{
        for (Beam beam : beams) {
            double angle = beam.time() * 0.16 + beam.side() * 0.35;
            double pulse = 0.9 + 0.1 * Math.sin(beam.time() * 0.6);
            Vec3 r = beam.right().scale(Math.cos(angle)).add(beam.up().scale(Math.sin(angle)));
            Vec3 u = beam.up().scale(Math.cos(angle)).subtract(beam.right().scale(Math.sin(angle)));
            float scroll = -(beam.time() * 0.15F % 1F);
            double width = HALO_WIDTH * pulse * beam.scale();
            quad(halo, pose, beam.start(), beam.end(), r.scale(width), scroll, 125, 5, 35, 115);
            quad(halo, pose, beam.start(), beam.end(), u.scale(width), scroll, 125, 5, 35, 115);
        }
        });
    }

    private static void quad(VertexConsumer c, PoseStack.Pose p, Vec3 start, Vec3 end, Vec3 width, float scroll, int r, int g, int b, int a) {
        float v = scroll + (float)start.distanceTo(end) * 2.5F;
        vertex(c, p, start.subtract(width), 0F, scroll, r, g, b, a);
        vertex(c, p, start.add(width), 1F, scroll, r, g, b, a);
        vertex(c, p, end.add(width), 1F, v, r, g, b, a);
        vertex(c, p, end.subtract(width), 0F, v, r, g, b, a);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose p, Vec3 v, float u, float t, int r, int g, int b, int a) {
        c.addVertex(p.pose(), (float)v.x, (float)v.y, (float)v.z).setColor(r, g, b, a)
                .setUv(u, t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }
}
