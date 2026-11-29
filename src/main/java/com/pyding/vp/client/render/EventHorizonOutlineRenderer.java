package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.List;

public abstract class EventHorizonOutlineRenderer extends RenderType {
    public static final boolean ENABLED = true;
    private static final int[][] OFFSETS = {{0,128},{255,128},{128,0},{128,255},{37,37},{218,37},{37,218},{218,218}};
    private static final Direction[] DIRECTIONS = Direction.values();
    private static ShaderInstance shader;
    private static final RenderType TYPE = RenderType.create("vp_event_horizon_outline", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 32768, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shader))
                    .setTextureState(MultiTextureStateShard.builder()
                            .add(TextureAtlas.LOCATION_BLOCKS, false, false)
                            .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                            .add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false).build())
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private EventHorizonOutlineRenderer() {
        super("vp_event_horizon_outline", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 32768, false, false, () -> {}, () -> {});
    }

    public static void register(RegisterShadersEvent event) throws IOException {
        if (ENABLED) event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("vp", "event_horizon_outline"), DefaultVertexFormat.NEW_ENTITY), value -> shader = value);
    }

    public static void render(ItemStack stack, ItemDisplayContext context, BakedModel model, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (!ENABLED || shader == null || model.isCustomRenderer() || !(buffers instanceof MultiBufferSource.BufferSource source)) return;
        int quality = context == ItemDisplayContext.GUI ? 255 : 0;
        VertexConsumer vertices = source.getBuffer(TYPE);
        RandomSource random = RandomSource.create(42L);
        PoseStack.Pose pose = poses.last();
        for (BakedModel pass : model.getRenderPasses(stack, true)) {
            for (Direction side : DIRECTIONS) {
                random.setSeed(42L);
                emit(pass.getQuads(null, side, random), vertices, pose, light, overlay, quality);
            }
            random.setSeed(42L);
            emit(pass.getQuads(null, null, random), vertices, pose, light, overlay, quality);
        }
        source.endBatch(TYPE);
    }

    private static void emit(List<BakedQuad> quads, VertexConsumer vertices, PoseStack.Pose pose, int light, int overlay, int quality) {
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertices();
            if (data.length != 32) continue;
            for (int[] offset : OFFSETS) {
                for (int i = 0; i < 32; i += 8) {
                    vertices.addVertex(pose, Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]), Float.intBitsToFloat(data[i + 2]))
                            .setColor(offset[0], offset[1], quality, 255)
                            .setUv(Float.intBitsToFloat(data[i + 4]), Float.intBitsToFloat(data[i + 5]))
                            .setOverlay(overlay).setLight(light).setNormal(0, 1, 0);
                }
            }
        }
    }
}
