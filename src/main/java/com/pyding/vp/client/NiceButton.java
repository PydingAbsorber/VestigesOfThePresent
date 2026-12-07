package com.pyding.vp.client;

import org.joml.Matrix3x2fStack;
import com.pyding.vp.client.sounds.SoundRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.Identifier;

public class NiceButton extends ImageButton {

    public NiceButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex, Identifier resourceLocation, OnPress onPress) {
        super(x, y, width, height, new WidgetSprites(resourceLocation, resourceLocation), onPress);
    }

    public NiceButton(int x, int y, int width, int height, int xTexStart, int yTexStart, int yDiffTex, Identifier resourceLocation, int textureWidth, int textureHeight, OnPress onPress) {
        super(x, y, width, height, new WidgetSprites(resourceLocation, resourceLocation), onPress, CommonComponents.EMPTY);
    }

    @Override
    public void playDownSound(SoundManager handler) {
        handler.play(SimpleSoundInstance.forUI(SoundRegistry.VESTIGE_GUI_BUTTON.get(), 1.0F));
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        Identifier texture = this.sprites.enabled(); // Это твой ресурс-локейшн


        Matrix3x2fStack poseStack = guiGraphics.pose();
        poseStack.pushMatrix();

        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, this.getX(), this.getY(), 0, 0, this.width, this.height, this.width, this.height);
        poseStack.popMatrix();
    }
}
