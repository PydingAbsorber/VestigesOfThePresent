package com.pyding.vp.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public final class VPShaderPipelines {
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
    private VPShaderPipelines() {}
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(NIGHTMARE);
        event.registerPipeline(OUTLINE);
    }
}
