package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public abstract class NightmareSurfaceRenderer extends RenderType {
    private static final ResourceLocation PORTAL = new ResourceLocation("textures/entity/end_portal.png");
    private static final int[] COLORS = {0xFFFFFF, 0xFF2800, 0x0DEB28, 0x8B4513, 0x4CE4FA, 0x4CFADE, 0x4C93FA, 0xA235D2};
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();
    private static ShaderInstance shader;

    private NightmareSurfaceRenderer() {
        super("vp_nightmare", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, () -> {}, () -> {});
    }

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation("vp", "nightmare_surface"), DefaultVertexFormat.NEW_ENTITY), value -> shader = value);
    }

    private static RenderType type(ResourceLocation texture) {
        return TYPES.computeIfAbsent(texture, key -> RenderType.create("vp_nightmare_surface", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(MultiTextureStateShard.builder().add(key, false, false).add(key, false, false).add(key, false, false).add(PORTAL, false, false).build())
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false)));
    }

    public static boolean render(LivingEntity entity, Model model, ResourceLocation texture, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (shader == null || entity.isInvisible()) return false;
        int color = color(entity);
        model.renderToBuffer(poses, buffers.getBuffer(type(texture)), light, overlay, ((color >>> 16) & 255) / 255F, ((color >>> 8) & 255) / 255F, (color & 255) / 255F, ((color >>> 24) & 255) / 255F);
        return true;
    }

    public static VertexConsumer buffer(LivingEntity entity, ResourceLocation texture, MultiBufferSource buffers, VertexConsumer original) {
        if (shader == null || entity.isInvisible()) return original;
        int color = color(entity);
        return new VertexConsumerWrapper(buffers.getBuffer(type(texture))) {
            @Override
            public VertexConsumer color(int red, int green, int blue, int alpha) {
                return super.color(FastColor.ARGB32.red(color), FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color), FastColor.ARGB32.alpha(color));
            }
        };
    }

    private static int color(LivingEntity entity) {
        int type = entity.getPersistentData().getInt("VPBossType");
        if (entity.getPersistentData().getLong("VPGhost") > System.currentTimeMillis()) type = 1 + (entity.tickCount / 3 % 7);
        int color = entity.getPersistentData().getBoolean("VPWinterAstral") ? 0xA052CFFF : 0xFF000000 | COLORS[type >= 1 && type <= 7 ? type : 0];
        if (entity instanceof net.minecraft.world.entity.player.Player player && DevourerVisualState.isAstral(player)) color = 0xB8D5163C;
        return color;
    }
}
