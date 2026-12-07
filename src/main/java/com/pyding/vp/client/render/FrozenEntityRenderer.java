package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pyding.vp.client.render.IceBoxGeometry.Box;
import com.pyding.vp.util.FreezeMechanics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class FrozenEntityRenderer {
    private record Geometry(float width,float height,List<Box> boxes) {}
    private record FrozenState(List<Box> boxes,Vec3 camera,double age,double time) {}
    private static final Map<LivingEntity,Geometry> GEOMETRY=new WeakHashMap<>();
    private static final ContextKey<FrozenState> ICE=new ContextKey<>(Identifier.fromNamespaceAndPath("vp","frozen_geometry"));
    private static final ContextKey<Float> FISH_SCALE=new ContextKey<>(Identifier.fromNamespaceAndPath("vp","fish_scale"));
    private FrozenEntityRenderer() {}
    public static void extract(LivingEntity entity,LivingEntityRenderState state,float partialTick) {
        state.setRenderData(ICE,null);
        state.setRenderData(FISH_SCALE,null);
        if(entity.getType()==EntityType.TROPICAL_FISH) {
            long eating=entity.getPersistentData().getLongOr("VPEating",0L);
            if(eating>0) state.setRenderData(FISH_SCALE,Math.min(10,(System.currentTimeMillis()-eating)/10000F));
        }
        if(!FreezeMechanics.isFullyFrozen(entity)) return;
        float width=entity.getBbWidth(),height=entity.getBbHeight();
        Geometry geometry=GEOMETRY.get(entity);
        if(geometry==null || geometry.width!=width || geometry.height!=height) {
            geometry=new Geometry(width,height,List.copyOf(IceBoxGeometry.frozenBoxes(width,height,entity.getUUID().hashCode())));
            GEOMETRY.put(entity,geometry);
        }
        Vec3 camera=Minecraft.getInstance().gameRenderer.getMainCamera().position().subtract(state.x,state.y,state.z);
        state.setRenderData(ICE,new FrozenState(geometry.boxes,camera,entity.tickCount+partialTick,entity.level().getGameTime()%24000L+partialTick));
    }
    public static void scaleFish(LivingEntityRenderState state,PoseStack poses) {
        Float scale=state.getRenderData(FISH_SCALE);
        if(scale!=null) poses.scale(scale,scale,scale);
    }
    public static void render(LivingEntityRenderState state,PoseStack poses,SubmitNodeCollector collector) {
        FrozenState ice=state.getRenderData(ICE);
        if(ice!=null) IceSurfaceRenderer.renderIce(poses,collector,ice.boxes,ice.camera,ice.age,ice.time);
    }
}
