package com.pyding.vp.client.render;

import com.pyding.vp.fabric.EntityData;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.RegistrationContext;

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

    public static void register(RegistrationContext event) throws IOException {
        event.register(new ResourceLocation("vp", "nightmare_surface"), DefaultVertexFormat.NEW_ENTITY, value -> shader = value);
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
        int type = EntityData.of(entity).getInt("VPBossType");
        if (EntityData.of(entity).getLong("VPGhost") > System.currentTimeMillis()) type = 1 + (entity.tickCount / 3 % 7);
        int color = EntityData.of(entity).getBoolean("VPWinterAstral") ? 0xA052CFFF : 0xFF000000 | COLORS[type >= 1 && type <= 7 ? type : 0];
        if (entity instanceof net.minecraft.world.entity.player.Player player && DevourerVisualState.isAstral(player)) color = 0xB8D5163C;
        model.renderToBuffer(poses, buffers.getBuffer(type(texture)), light, overlay, ((color >>> 16) & 255) / 255F, ((color >>> 8) & 255) / 255F, (color & 255) / 255F, ((color >>> 24) & 255) / 255F);
        return true;
    }
}
