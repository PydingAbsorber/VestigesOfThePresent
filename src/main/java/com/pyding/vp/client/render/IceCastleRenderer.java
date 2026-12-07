package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.castle.CastleGeometry;
import com.pyding.vp.entity.castle.IceCastleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class IceCastleRenderer extends EntityRenderer<IceCastleEntity, IceCastleRenderer.State> {
    
    public static final float SPARKLE_BLINK_SPEED = 1.5f;
    static final int ICE_RED = 45;
    static final int ICE_GREEN = 115;
    static final int ICE_BLUE = 255;
    static final Identifier ICE=texture("ice_base");
    static final Identifier DUST=texture("ice_dust");
    static final Identifier STARS=texture("ice_stars");
    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"textures/entity/"+name+".png");
    }
    public IceCastleRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    public static class State extends EntityRenderState {
        List<CastleGeometry.Face> faces = List.of();
        double age, time;
        float opacity;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(IceCastleEntity entity, State state, float partialTick) {
        super.extractRenderState(entity,state,partialTick);
        double age = entity.getAgeInTicks()+partialTick;
        state.age = age;
        state.faces = entity.getExpiresAt()==0 || age<0 || age>=entity.getLifetimeTicks() ? List.of() : visibleFaces(entity.getBlueprint(),age);
        state.time = entity.level().getGameTime()%24000L+partialTick;
        state.opacity = Math.min(1F,Math.max(0F,(entity.getExpiresAt()-entity.level().getGameTime()-partialTick)/14F));
    }
    @Override public boolean shouldRender(IceCastleEntity entity,Frustum frustum,double cameraX,double cameraY,double cameraZ) {
        if (entity.distanceToSqr(cameraX,cameraY,cameraZ)>128*128) return false;
        double r=CastleGeometry.RADIUS+0.6;
        return frustum.isVisible(new AABB(entity.getX()-r,entity.getY()-entity.getBlueprint().depth(),entity.getZ()-r,
            entity.getX()+r,entity.getY()+CastleGeometry.HEIGHT+CastleGeometry.FALL_HEIGHT+0.1,entity.getZ()+r));
    }
    @Override public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.faces.isEmpty()) return;
        List<CastleGeometry.Face> faces = state.faces;
        double age = state.age, time = state.time;
        float opacity = state.opacity;
        Vec3 camera = cameraState.pos.subtract(state.x,state.y,state.z);
        stack.pushPose();
        stack.translate(-0.5,0,-0.5);
        collector.submitCustomGeometry(stack, RenderTypes.entityTranslucentCullItemTarget(ICE), (pose,base) -> {
            for (CastleGeometry.Face f:faces) {
                int a=(int)(opacity*(f.side()==CastleGeometry.Side.UP?148:128));
                face(base,pose,f,(float)CastleGeometry.fallOffset(f.cell(),age),0.0006f,1f,0f,0f,ICE_RED,ICE_GREEN,ICE_BLUE,a,LightCoordsUtil.FULL_BRIGHT);
            }
        });
        collector.submitCustomGeometry(stack, RenderTypes.entityTranslucentEmissive(DUST,false), (pose,dust) -> {
            for (CastleGeometry.Face f:faces) {
                if (!facesCamera(f,camera,CastleGeometry.fallOffset(f.cell(),age))) continue;
                float pulse=twinkle(age,phase(f),0.18f);
                float[] parallax=parallax(f.side(),camera,0.015f);
                face(dust,pose,f,(float)CastleGeometry.fallOffset(f.cell(),age),0.0018f,0.34f,(float)(time*0.0017)+parallax[0],(float)(-time*0.0009)+parallax[1],255,255,255,(int)(opacity*pulse*255),LightCoordsUtil.FULL_BRIGHT);
            }
        });
        collector.submitCustomGeometry(stack, RenderTypes.entityTranslucentEmissive(STARS,false), (pose,stars) -> {
            for (CastleGeometry.Face f:faces) {
                if (!facesCamera(f,camera,CastleGeometry.fallOffset(f.cell(),age))) continue;
                float pulse=twinkle(age,phase(f)*1.7+1.2,0.025f);
                float[] parallax=parallax(f.side(),camera,-0.026f);
                face(stars,pose,f,(float)CastleGeometry.fallOffset(f.cell(),age),0.0035f,0.19f,(float)(-time*0.0008)+parallax[0],(float)(time*0.0014)+parallax[1],255,255,255,(int)(opacity*pulse*255),LightCoordsUtil.FULL_BRIGHT);
            }
        });
        stack.popPose();
    }
    private static List<CastleGeometry.Face> visibleFaces(CastleGeometry.Blueprint blueprint,double age) {
        if(age>=CastleGeometry.BUILD_TICKS) return blueprint.faces();
        List<CastleGeometry.Face> faces=new ArrayList<>();
        for(var c:blueprint.cells()) {
            if(!CastleGeometry.visible(c,age)) continue;
            for(var side:CastleGeometry.Side.values()) {
                var neighbor=c.add(side.x,side.y,side.z);
                if(CastleGeometry.landed(c,age) && blueprint.cells().contains(neighbor)
                    && CastleGeometry.landed(neighbor,age)) continue;
                faces.add(new CastleGeometry.Face(c,side));
            }
        }
        return faces;
    }

    static float twinkle(double ageTicks,double phase,float minimum) {
        double angle=ageTicks/20.0*Math.max(0f,SPARKLE_BLINK_SPEED)*2.0*Math.PI+phase;
        double wave=0.5+0.5*Math.cos(angle);
        return minimum+(1f-minimum)*(float)(wave*wave);
    }
    private static double phase(CastleGeometry.Face f) {
        var c=f.cell(); return (c.x()*31+c.y()*19+c.z()*13+f.side().ordinal()*7)*0.43;
    }
    private static float[] parallax(CastleGeometry.Side side,Vec3 camera,float amount) {
        Vec3 d=camera.normalize();
        return switch(side) {
            case NORTH,SOUTH -> new float[]{(float)d.x*amount,(float)d.y*amount};
            case WEST,EAST -> new float[]{(float)d.z*amount,(float)d.y*amount};
            default -> new float[]{(float)d.x*amount,(float)d.z*amount};
        };
    }
    private static boolean facesCamera(CastleGeometry.Face f,Vec3 camera,double fall) {
        var c=f.cell();var s=f.side();
        return (camera.x-c.x()-s.x*0.5)*s.x + (camera.y-c.y()-fall-0.5-s.y*0.5)*s.y + (camera.z-c.z()-s.z*0.5)*s.z > -0.004;
    }
    private static void face(VertexConsumer out,PoseStack.Pose pose,CastleGeometry.Face face,float fall,float offset,float scale,
                             float scrollU,float scrollV,int r,int g,int b,int a,int light) {
        var c=face.cell();var s=face.side();
        float x=c.x(),y=c.y(),z=c.z(),X=x+1,Y=y+1,Z=z+1;

        float[][] vertices=switch(s) {
            case DOWN -> new float[][]{{x,y,z},{X,y,z},{X,y,Z},{x,y,Z}};
            case UP -> new float[][]{{x,Y,z},{x,Y,Z},{X,Y,Z},{X,Y,z}};
            case NORTH -> new float[][]{{x,y,z},{x,Y,z},{X,Y,z},{X,y,z}};
            case SOUTH -> new float[][]{{x,y,Z},{X,y,Z},{X,Y,Z},{x,Y,Z}};
            case WEST -> new float[][]{{x,y,z},{x,y,Z},{x,Y,Z},{x,Y,z}};
            case EAST -> new float[][]{{X,y,z},{X,Y,z},{X,Y,Z},{X,y,Z}};
        };
        for(float[] v:vertices) {
            float u,w;
            switch(s) {
                case NORTH,SOUTH -> {u=v[0];w=-v[1];}
                case EAST,WEST -> {u=v[2];w=-v[1];}
                default -> {u=v[0];w=v[2];}
            }
            out.addVertex(pose,v[0]+s.x*offset,v[1]+fall+s.y*offset,v[2]+s.z*offset)
                .setColor(r,g,b,a).setUv(u*scale+scrollU,w*scale+scrollV)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,s.x,s.y,s.z);
        }
    }
}
