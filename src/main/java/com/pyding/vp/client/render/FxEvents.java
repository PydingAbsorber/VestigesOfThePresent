package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;

/** What the effects of vestiges need from the game while it draws a frame. */
public final class FxEvents {
    /** Tilt of the camera in this frame, in degrees. */
    public static float roll;

    private FxEvents() {}

    /** Level: right after entities, then once more after translucent blocks and particles. */
    public record Render(boolean afterEntities, Camera getCamera, PoseStack getPoseStack, float getPartialTick) {}

    /** Before the HUD. */
    public record Screen(GuiGraphics getGuiGraphics, float getPartialTick) {}

    public static class Angles {
        private final Camera camera;
        private float yaw, pitch, roll;

        public Angles(Camera camera) {
            this.camera = camera;
            this.yaw = camera.getYRot();
            this.pitch = camera.getXRot();
        }

        public Camera getCamera() { return camera; }
        public float getYaw() { return yaw; }
        public float getPitch() { return pitch; }
        public float getRoll() { return roll; }
        public void setYaw(float yaw) { this.yaw = yaw; }
        public void setPitch(float pitch) { this.pitch = pitch; }
        public void setRoll(float roll) { this.roll = roll; }
    }

    public static class Fog {
        private final float partial;
        private float red, green, blue;

        public Fog(float partial, float red, float green, float blue) {
            this.partial = partial;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public float getPartialTick() { return partial; }
        public float getRed() { return red; }
        public float getGreen() { return green; }
        public float getBlue() { return blue; }
        public void setRed(float red) { this.red = red; }
        public void setGreen(float green) { this.green = green; }
        public void setBlue(float blue) { this.blue = blue; }
    }
}
