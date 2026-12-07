package com.pyding.vp.client;

import com.pyding.vp.util.FreezeMechanics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.minecraft.resources.Identifier;

import static com.pyding.vp.VestigesOfThePresent.MODID;

public final class FrozenHudOverlay {
    private static final Identifier FRAME = Identifier.fromNamespaceAndPath(MODID, "textures/gui/frozen_hud.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final int SIDE = 32;
    private static final int TOP = 42;
    private static final int BOTTOM = 26;

    private FrozenHudOverlay() {}

    public static final GuiLayer LAYER = (graphics, delta) -> {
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





            draw(graphics, 0, 0, side, top, 0, 0, SIDE, TOP);
            draw(graphics, side, 0, middleWidth, top, SIDE, 0, WIDTH - 2 * SIDE, TOP);
            draw(graphics, width - side, 0, side, top, WIDTH - SIDE, 0, SIDE, TOP);
            draw(graphics, 0, top, side, middleHeight, 0, TOP, SIDE, HEIGHT - TOP - BOTTOM);
            draw(graphics, width - side, top, side, middleHeight, WIDTH - SIDE, TOP, SIDE, HEIGHT - TOP - BOTTOM);
            draw(graphics, 0, height - bottom, side, bottom, 0, HEIGHT - BOTTOM, SIDE, BOTTOM);
            draw(graphics, side, height - bottom, middleWidth, bottom, SIDE, HEIGHT - BOTTOM, WIDTH - 2 * SIDE, BOTTOM);
            draw(graphics, width - side, height - bottom, side, bottom, WIDTH - SIDE, HEIGHT - BOTTOM, SIDE, BOTTOM);
        var font = Minecraft.getInstance().font;
        var message = player.getPersistentData().getBooleanOr("VPFrostThawBlocked", false)
                ? net.minecraft.network.chat.Component.translatable("vp.frost.hud.blocked")
                : net.minecraft.network.chat.Component.translatable("vp.frost.hud.remaining", Math.max(1, player.getPersistentData().getIntOr("VPFrostRemainingSeconds", 0)));
        graphics.centeredText(font, message, width / 2, Math.max(4, top + 2), VPPortGui.legacyTextColor(0x55FFFF));
    };

    private static void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int u, int v, int regionWidth, int regionHeight) {
        if (w > 0 && h > 0) graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, FRAME, x, y, (float) u, (float) v, w, h, regionWidth, regionHeight, WIDTH, HEIGHT);
    }
}
