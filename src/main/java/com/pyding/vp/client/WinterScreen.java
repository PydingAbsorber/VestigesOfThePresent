package com.pyding.vp.client;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.capability.VestigeCapProvider;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class WinterScreen extends Screen {
    private static final ResourceLocation BACK = ResourceLocation.fromNamespaceAndPath("vp", "textures/gui/winter_book.png");
    private int page, left, top, panelWidth, panelHeight;
    private float panelScale;
    private Button prev, next;
    private final ItemStack[] icons = {new ItemStack(Items.CARROT), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BOW), new ItemStack(Items.SNOWBALL), new ItemStack(ModItems.STELLAR.get())};

    public WinterScreen() { super(Component.translatable("item.vp.winter_book")); }

    @Override protected void init() {
        panelScale = Math.min(1F, Math.min(Math.max(1, width - 12) / 360F, Math.max(1, height - 12) / 224F));
        panelWidth = Math.round(360 * panelScale);
        panelHeight = Math.round(224 * panelScale);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int arrowsY = top + Math.round(190 * panelScale);
        int buttonSize = Math.max(1, Math.round(32 * panelScale));
        prev = addRenderableWidget(new WinterArrow(left + Math.round(108 * panelScale), arrowsY, buttonSize,
                ResourceLocation.fromNamespaceAndPath("vp", "textures/gui/winter_point_l.png"), b -> page = Math.max(0, page - 1)));
        next = addRenderableWidget(new WinterArrow(left + Math.round(220 * panelScale), arrowsY, buttonSize,
                ResourceLocation.fromNamespaceAndPath("vp", "textures/gui/winter_point_r.png"), b -> page = Math.min(4, page + 1)));
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        prev.active = page > 0;
        next.active = page < 4;
        renderBackground(g, mouseX, mouseY, partial);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(panelScale, panelScale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(BACK, 0, 0, 360, 224, 0, 0, 360, 224, 360, 224);
        RenderSystem.disableBlend();
        drawFitted(g, title, 22, 16, 270, 0x304F43, true);
        Component dates = Component.translatable("vp.winter.book.dates");
        drawFitted(g, dates, 22, 29, 270, 0x64786D, true);
        g.renderItem(icons[page], 23, 44);
        drawFitted(g, Component.translatable("vp.winter.book.title" + page), 45, 48, 247, 0x355F50, false);
        List<FormattedCharSequence> lines = font.split(Component.translatable("vp.winter.book.page" + page), 266);
        float scale = Math.min(1F, 100F / Math.max(1, lines.size() * 12));
        g.pose().pushPose();
        g.pose().translate(24, 66, 0);
        g.pose().scale(scale, scale, 1);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), 0, i * 12, 0x374A49, false);
        g.pose().popPose();
        Component footer;
        if (page == 4 && minecraft != null && minecraft.player != null) {
            int max = EntityData.of(minecraft.player).getInt("VPMaxChallenge27");
            int progress = VestigeCapProvider.get(minecraft.player).map(cap -> cap.getChallenge(27)).orElse(0);
            footer = Component.translatable("vp.winter.book.progress", progress, max);
        } else footer = Component.literal((page + 1) + " / 5");
        drawFitted(g, footer, 22, 170, 270, 0x526F61, true);
        g.pose().popPose();
        for (var widget : renderables) widget.render(g, mouseX, mouseY, partial);
    }

    private void drawFitted(GuiGraphics g, Component text, int x, int y, int maxWidth, int color, boolean centered) {
        int textWidth = font.width(text);
        float scale = Math.min(1F, (float) maxWidth / Math.max(1, textWidth));
        g.pose().pushPose();
        g.pose().translate(x + (centered ? (maxWidth - textWidth * scale) / 2F : 0F), y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static final class WinterArrow extends NiceButton {
        private final ResourceLocation texture;

        private WinterArrow(int x, int y, int size, ResourceLocation texture, Button.OnPress onPress) {
            super(x, y, size, size, 0, 0, 0, texture, 16, 16, onPress);
            this.texture = texture;
        }

        @Override public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 10);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.blit(texture, getX(), getY(), getWidth(), getHeight(), 0, 0, 16, 16, 16, 16);
            RenderSystem.disableBlend();
            g.pose().popPose();
        }
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_W || keyCode == GLFW.GLFW_KEY_A
                || keyCode == GLFW.GLFW_KEY_S || keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_E) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean isPauseScreen() { return false; }
}
