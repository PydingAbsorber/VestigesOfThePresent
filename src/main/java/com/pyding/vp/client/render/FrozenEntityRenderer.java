package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.IceBoxGeometry.Box;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class FrozenEntityRenderer {
    private record Geometry(float width, float height, List<Box> boxes) {}
    private static final Map<LivingEntity, Geometry> GEOMETRY = new WeakHashMap<>();

    private FrozenEntityRenderer() {}

    public static void render(LivingEntity entity, PoseStack poses, MultiBufferSource buffers, float partialTick) {
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        Geometry geometry = GEOMETRY.get(entity);
        if (geometry == null || geometry.width != width || geometry.height != height) {
            geometry = new Geometry(width, height, IceBoxGeometry.frozenBoxes(width, height, entity.getUUID().hashCode()));
            GEOMETRY.put(entity, geometry);
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(entity.getPosition(partialTick));
        double time = entity.level().getGameTime() % 24000L + partialTick;
        IceSurfaceRenderer.renderIce(poses.last(), buffers, geometry.boxes, camera, entity.tickCount + partialTick, time);
    }

}
