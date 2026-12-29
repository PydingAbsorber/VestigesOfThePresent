package com.pyding.vp.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public final class VPShaderPipelines {
    private static final DepthStencilState NO_DEPTH_WRITE = new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false);
    public static final RenderPipeline NIGHTMARE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("vp", "pipeline/nightmare_surface"))
            .withVertexShader(Identifier.fromNamespaceAndPath("vp", "core/nightmare_surface"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("vp", "core/nightmare_surface"))
            .withSampler("Sampler1").withSampler("Sampler3")
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
            .build();
    public static final RenderPipeline OUTLINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET,RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("vp","pipeline/event_horizon_outline"))
            .withVertexShader(Identifier.fromNamespaceAndPath("vp","core/event_horizon_outline"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("vp","core/event_horizon_outline"))
            .withSampler("Sampler0").withSampler("Sampler1").withSampler("Sampler2")
            .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR,com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
            .withCull(true).withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(),false)).build();
    /** Additive light of the Ball Lightning. */
    public static final RenderPipeline GLOW = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("vp", "pipeline/ball_glow"))
            .withVertexShader("core/rendertype_lightning").withFragmentShader("core/rendertype_lightning")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withCull(false).withDepthStencilState(NO_DEPTH_WRITE).build();
    public static final RenderPipeline STORM_CLOUD = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("vp", "pipeline/storm_cloud"))
            .withShaderDefine("ALPHA_CUTOUT", 0.1F).withSampler("Sampler1")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false).withDepthStencilState(NO_DEPTH_WRITE).build();
    /** Pictures of the Cat Ears: neon and usual ones. */
    public static final RenderPipeline CAT_GLOW = atlas("cat_glow", BlendFunction.LIGHTNING);
    public static final RenderPipeline CAT_SPRITE = atlas("cat_sprite", BlendFunction.TRANSLUCENT);
    public static final RenderPipeline CAT_OUTLINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("vp", "pipeline/cat_outline"))
            .withVertexShader("core/entity").withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0").withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withCull(true).withDepthStencilState(NO_DEPTH_WRITE).build();

    private static RenderPipeline atlas(String name, BlendFunction blend) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("vp", "pipeline/" + name))
                .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
                .withSampler("Sampler0").withColorTargetState(new ColorTargetState(blend))
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                .withCull(false).withDepthStencilState(NO_DEPTH_WRITE).build();
    }

    private VPShaderPipelines() {}
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(NIGHTMARE);
        event.registerPipeline(OUTLINE);
        event.registerPipeline(GLOW);
        event.registerPipeline(STORM_CLOUD);
        event.registerPipeline(CAT_GLOW);
        event.registerPipeline(CAT_SPRITE);
        event.registerPipeline(CAT_OUTLINE);
    }
}
