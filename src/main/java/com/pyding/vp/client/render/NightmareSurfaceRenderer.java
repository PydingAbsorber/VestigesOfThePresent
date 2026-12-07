package com.pyding.vp.client.render;

import com.pyding.vp.util.VPUtil;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.util.HashMap;
import java.util.Map;

public final class NightmareSurfaceRenderer {
    public static final ContextKey<Integer> COLOR = new ContextKey<>(Identifier.fromNamespaceAndPath("vp", "nightmare_color"));
    public static final ContextKey<Boolean> DRAGON_BOSS = new ContextKey<>(Identifier.fromNamespaceAndPath("vp", "dragon_boss"));
    private static final Identifier PORTAL = net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_PORTAL_LOCATION;
    private static final int[] COLORS = {0x90FFFFFF,0x90FF2800,0x900DEB28,0x908B4513,0x904CE4FA,0x904CFADE,0x904C93FA,0x90A235D2};
    private static final Map<Identifier,RenderType> TYPES = new HashMap<>();
    private NightmareSurfaceRenderer() {}
    public static RenderType type(Identifier texture) {
        return TYPES.computeIfAbsent(texture, key -> RenderType.create("vp_nightmare_surface_" + Math.abs(key.hashCode()), RenderSetup.builder(VPShaderPipelines.NIGHTMARE)
                .withTexture("Sampler0",key).withTexture("Sampler3",PORTAL).useLightmap().useOverlay().bufferSize(1536).createRenderSetup()));
    }
    public static Integer color(LivingEntity entity) {
        var data=entity.getPersistentData();
        boolean astral=entity instanceof Player player && DevourerVisualState.isAstral(player);
        boolean winter=data.getBooleanOr("VPWinterAstral",false);
        if(entity.isInvisible() || !(VPUtil.isNightmareBoss(entity)||winter||astral)) return null;
        int type=data.getIntOr("VPBossType",0);
        if(data.getLongOr("VPGhost",0)>System.currentTimeMillis()) type=1+entity.tickCount/3%7;
        return astral?0x88D5163C:winter?0x8852CFFF:COLORS[type>=1&&type<=7?type:0];
    }
}
