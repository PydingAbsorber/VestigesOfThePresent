package com.pyding.vp.client;

import com.pyding.vp.fabric.EntityData;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pyding.vp.util.FreezeMechanics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.resources.ResourceLocation;

import static com.pyding.vp.VestigesOfThePresent.MODID;

public final class FrozenHudOverlay {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/frozen_hud.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final int SIDE = 32;
    private static final int TOP = 42;
    private static final int BOTTOM = 26;

    private FrozenHudOverlay() {}

    public static final HudRenderCallback LAYER = (graphics, delta) -> {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isSpectator() || !FreezeMechanics.isFullyFrozen(player)) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (width <= 0 || height <= 0) return;
        float scale = Math.min((float) width / WIDTH, (float) height / HEIGHT);
        int side = Math.max(1, Math.round(SIDE * scale));
        int top = Math.max(1, Math.round(TOP * scale));
        int bottom = Math.max(1, Math.round(BOTTOM * scale));
        int middleWidth = width - 2 * side;
        int middleHeight = height - top - bottom;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1F, 1F, 1F, 1F);
        try {
            draw(graphics, 0, 0, side, top, 0, 0, SIDE, TOP);
            draw(graphics, side, 0, middleWidth, top, SIDE, 0, WIDTH - 2 * SIDE, TOP);
            draw(graphics, width - side, 0, side, top, WIDTH - SIDE, 0, SIDE, TOP);
            draw(graphics, 0, top, side, middleHeight, 0, TOP, SIDE, HEIGHT - TOP - BOTTOM);
            draw(graphics, width - side, top, side, middleHeight, WIDTH - SIDE, TOP, SIDE, HEIGHT - TOP - BOTTOM);
            draw(graphics, 0, height - bottom, side, bottom, 0, HEIGHT - BOTTOM, SIDE, BOTTOM);
            draw(graphics, side, height - bottom, middleWidth, bottom, SIDE, HEIGHT - BOTTOM, WIDTH - 2 * SIDE, BOTTOM);
            draw(graphics, width - side, height - bottom, side, bottom, WIDTH - SIDE, HEIGHT - BOTTOM, SIDE, BOTTOM);
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            graphics.setColor(1F, 1F, 1F, 1F);
        }
        var font = Minecraft.getInstance().font;
        var message = EntityData.of(player).getBoolean("VPFrostThawBlocked")
                ? net.minecraft.network.chat.Component.translatable("vp.frost.hud.blocked")
                : net.minecraft.network.chat.Component.translatable("vp.frost.hud.remaining", Math.max(1, EntityData.of(player).getInt("VPFrostRemainingSeconds")));
        graphics.drawCenteredString(font, message, width / 2, Math.max(4, top + 2), 0x55FFFF);
    };

    private static void draw(GuiGraphics graphics, int x, int y, int w, int h, int u, int v, int regionWidth, int regionHeight) {
        if (w > 0 && h > 0) graphics.blit(FRAME, x, y, w, h, (float) u, (float) v, regionWidth, regionHeight, WIDTH, HEIGHT);
    }
}
