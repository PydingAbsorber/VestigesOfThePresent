package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import org.joml.Vector3f;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;

public final class EventHorizonOutlineRenderer {
    public static final boolean ENABLED=true;
    private static final int[][] OFFSETS={{0,128},{255,128},{128,0},{128,255},{37,37},{218,37},{37,218},{218,218}};
    private static final Map<Identifier, RenderType> TYPES = new HashMap<>();
    private static RenderType type(Identifier atlas) {
        return TYPES.computeIfAbsent(atlas, key -> RenderType.create("vp_event_horizon_outline_" + key, RenderSetup.builder(VPShaderPipelines.OUTLINE)
                .withTexture("Sampler0", key)
                .withTexture("Sampler1", AbstractEndPortalRenderer.END_SKY_LOCATION)
                .withTexture("Sampler2", AbstractEndPortalRenderer.END_PORTAL_LOCATION)
                .bufferSize(32768).createRenderSetup()));
    }
    private EventHorizonOutlineRenderer() {}
    public static void submit(PoseStack poses,SubmitNodeCollector nodes,ItemDisplayContext context,List<BakedQuad> quads,int light,int overlay) {
        if(!ENABLED || quads.isEmpty()) return;
        int quality=context==ItemDisplayContext.GUI?255:0;
        Identifier atlas = quads.getFirst().materialInfo().sprite().atlasLocation();
        boolean sameAtlas = true;
        for (BakedQuad quad : quads) {
            if (!atlas.equals(quad.materialInfo().sprite().atlasLocation())) { sameAtlas = false; break; }
        }
        if (sameAtlas) {
            List<BakedQuad> snapshot = List.copyOf(quads);
            nodes.submitCustomGeometry(poses,type(atlas),(pose,vertices)->emit(snapshot,vertices,pose,quality));
        } else {
            Map<Identifier,List<BakedQuad>> groups = new HashMap<>();
            for (BakedQuad quad : quads) groups.computeIfAbsent(quad.materialInfo().sprite().atlasLocation(), key -> new ArrayList<>()).add(quad);
            groups.forEach((key, group) -> nodes.submitCustomGeometry(poses,type(key),(pose,vertices)->emit(group,vertices,pose,quality)));
        }
    }
    private static boolean hasArea(BakedQuad quad) {
        var a=quad.position(0);
        var b=quad.position(1);
        var c=quad.position(2);
        var d=quad.position(3);
        return triangleArea(a,b,c)>1.0E-14F || triangleArea(a,c,d)>1.0E-14F;
    }
    private static float triangleArea(org.joml.Vector3fc a,org.joml.Vector3fc b,org.joml.Vector3fc c) {
        float x=b.x()-a.x(), y=b.y()-a.y(), z=b.z()-a.z();
        float u=c.x()-a.x(), v=c.y()-a.y(), w=c.z()-a.z();
        float cx=y*w-z*v, cy=z*u-x*w, cz=x*v-y*u;
        return cx*cx+cy*cy+cz*cz;
    }
    private static void emit(List<BakedQuad> quads,VertexConsumer vertices,PoseStack.Pose pose,int quality) {
        float[] positions=new float[12];
        float[] uvs=new float[8];
        Vector3f scratch=new Vector3f();
        for(BakedQuad quad:quads) {
            if(!hasArea(quad)) continue;
            for(int i=0;i<4;i++) {
                var p=quad.position(i);
                pose.pose().transformPosition(p.x(),p.y(),p.z(),scratch);
                int index=i*3;
                positions[index]=scratch.x(); positions[index+1]=scratch.y(); positions[index+2]=scratch.z();
                long uv=quad.packedUV(i);
                uvs[i*2]=UVPair.unpackU(uv); uvs[i*2+1]=UVPair.unpackV(uv);
            }
            for(int[] offset:OFFSETS) for(int i=0;i<4;i++) {
                int index=i*3;
                vertices.addVertex(positions[index],positions[index+1],positions[index+2])
                        .setUv(uvs[i*2],uvs[i*2+1]).setColor(offset[0],offset[1],quality,255);
            }
        }
    }
}
