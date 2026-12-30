package com.pyding.vp.client;

import com.pyding.vp.client.sounds.SoundRegistry;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;

public class NiceButton extends Button {
    private boolean front;

    /** Drawn over the frame and the pictures of a screen, a small window puts them on the same place. */
    public static net.minecraft.client.gui.components.Button front(net.minecraft.client.gui.components.Button button) {
        if (button instanceof NiceButton nice) nice.front = true;
        return button;
    }

    private final ResourceLocation texture;
    private final int u, v, hoverOffset, textureWidth, textureHeight, regionWidth, regionHeight;

    public NiceButton(int x, int y, int width, int height, int u, int v, ResourceLocation texture, OnPress onPress) {
        this(x, y, width, height, u, v, height, texture, 256, 256, onPress);
    }

    public NiceButton(int x, int y, int width, int height, int u, int v, int hoverOffset, ResourceLocation texture, OnPress onPress) {
        this(x, y, width, height, u, v, hoverOffset, texture, 256, 256, onPress);
    }

    public NiceButton(int x, int y, int width, int height, int u, int v, int hoverOffset, ResourceLocation texture,
                      int textureWidth, int textureHeight, OnPress onPress) {
        super(x, y, width, height, CommonComponents.EMPTY, onPress, DEFAULT_NARRATION);
        this.texture = texture;
        this.u = u;
        this.v = v;
        this.hoverOffset = hoverOffset;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.regionWidth = width;
        this.regionHeight = height;
    }

    @Override
    public void renderWidget(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int offset = !isActive() ? hoverOffset * 2 : isHoveredOrFocused() ? hoverOffset : 0;
        // A resized button must shrink its picture, not cut it.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, front ? 60 : 0);
        graphics.blit(texture, getX(), getY(), width, height, u, v + offset, regionWidth, regionHeight, textureWidth, textureHeight);
        graphics.pose().popPose();
    }

    @Override
    public void playDownSound(net.minecraft.client.sounds.SoundManager handler) {
        handler.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundRegistry.VESTIGE_GUI_BUTTON.get(), 1.0F));
    }
}
