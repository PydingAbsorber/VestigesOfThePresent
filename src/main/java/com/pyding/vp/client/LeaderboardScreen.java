package com.pyding.vp.client;

import org.joml.Matrix3x2fStack;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.GradientUtil;
import com.pyding.vp.util.LeaderboardUtil;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.CompletableFuture;

public class LeaderboardScreen extends Screen {
    private static final Identifier FRAME = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/leaderboard.png");
    private static final Identifier SCROLL = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/scroll.png");
    long time = 0;
    volatile String text = "";
    Button back;

    public LeaderboardScreen() {
        super(Component.empty());
    }

    ItemStack stack;

    public LeaderboardScreen(ItemStack stack) {
        super(Component.empty());
        this.stack = stack;
    }

    @Override
    protected void init() {
        super.init();
        double scale = ClientConfig.guiScaleLeaderboard.get()+0.3;
        CompletableFuture.runAsync(() -> text = VPUtil.filterString(LeaderboardUtil.getAll()));
        int buttonSize = 32;
        int padding = 5;
        int top = this.height - padding - buttonSize;
        time = System.currentTimeMillis();
        int right = this.width - padding - buttonSize;
        Button zoomInButton = new NiceButton(
                right - buttonSize - padding, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/gui/zoom-in.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleLeaderboard, Math.min(2.0, ClientConfig.guiScaleLeaderboard.get() + 0.1))
        );
        Button zoomOutButton = new NiceButton(
                right, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/gui/zoom-out.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleLeaderboard, Math.max(0.1, ClientConfig.guiScaleLeaderboard.get() - 0.1))
        );
        this.addRenderableWidget(zoomInButton);
        this.addRenderableWidget(zoomOutButton);
        buttonSize = 128;
        back = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/gui/back.png"),
                buttonSize, buttonSize,
                button -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new VestigeScreen(stack, getMinecraft().player)))
        );
        this.addRenderableWidget(back);
        back.visible = false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {

        Matrix3x2fStack pose = guiGraphics.pose();
        pose.pushMatrix();

        double scale = ClientConfig.guiScaleLeaderboard.get()+0.3;
        int infoWidth = (int) (512*scale);
        int infoHeight = (int) (512*scale);
        int x = this.width/2 - infoWidth/2;
        int y = this.height/2 - infoHeight/2;
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, FRAME, x, y, 0, 0, infoWidth, infoHeight,infoWidth,infoHeight);
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL, this.width/2 + infoWidth/2, this.height/2 - infoHeight/6 + 35, 0, 0, infoWidth/4, infoHeight/4,infoWidth/4,infoHeight/4);

        String[] names = text.split(",");
        Font font = this.font;
        float textScale = 1.5f;
        int lineHeight = (int) ((font.lineHeight + 4) * textScale);
        int visibleAreaHeight = infoHeight - infoHeight/2 - 120;
        int totalHeight = names.length * lineHeight;
        int maxScroll = Math.max(0, totalHeight - visibleAreaHeight);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        int textStartY = y + infoHeight/4 + 90;
        int textCenterX = x + infoWidth / 2;

        if(stack != null){
            back.visible = true;
            back.setX(x - back.getWidth() + (int)(58 * scale));
            back.setY(textStartY-64);
        }

        guiGraphics.enableScissor(x + 10, y, x + 10 + infoWidth - 25, y + infoHeight - infoHeight/4 - 25);
        pose.pushMatrix();
        pose.scale((float)(textScale), (float)(textScale));
        int startIndex = scrollOffset / lineHeight;
        int endIndex = Math.min(names.length, startIndex + (visibleAreaHeight / lineHeight) + 1);
        for (int i = startIndex; i < endIndex; i++) {
            String name = names[i].trim();
            int textWidth = font.width(name);
            int textX = (int) ((textCenterX - textWidth * textScale / 2) / textScale);
            int textY = (int) ((textStartY + (i * lineHeight) - scrollOffset) / textScale);
            if(i < 10)
                guiGraphics.text(font, GradientUtil.goldenGradient(name.replaceAll("^\"|\"$", "")), textX, textY, VPPortGui.legacyTextColor(0xFFFFFF), false);
            else guiGraphics.text(font, name, textX, textY, VPPortGui.legacyTextColor(0xFFFFFF), false);
        }
        pose.popMatrix();
        guiGraphics.disableScissor();
        pose.popMatrix();
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
    }

    private int scrollOffset = 0;

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        int scrollSpeed = 15;
        scrollOffset -= delta * scrollSpeed;
        return true;
    }

    

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0x80000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent vpKey) {
        int keyCode = vpKey.key(), scanCode = vpKey.scancode(), modifiers = vpKey.modifiers();
        if (keyCode == GLFW.GLFW_KEY_E ||
                keyCode == GLFW.GLFW_KEY_W ||
                keyCode == GLFW.GLFW_KEY_A ||
                keyCode == GLFW.GLFW_KEY_S ||
                keyCode == GLFW.GLFW_KEY_D ||
                keyCode == GLFW.GLFW_KEY_ESCAPE ||
                keyCode == GLFW.GLFW_KEY_SPACE) {
            this.onClose();
            return true;
        }
        return true;
    }

    @Override
    public void onClose() {
        super.onClose();
        LocalPlayer player = Minecraft.getInstance().player;
        //player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundRegistry.BOOK_CLOSE.get(), SoundSource.RECORDS, 1f, 1, false);
    }
}
