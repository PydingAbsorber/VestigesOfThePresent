package com.pyding.vp.client;

import com.mojang.blaze3d.platform.Window;
import org.joml.Matrix3x2fStack;
import com.mojang.math.Axis;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ChallengeScreen extends Screen {

    private static final Identifier FRAME = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/frame.png");
    private static final Identifier SCROLL = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/scroll.png");
    private List<ItemStack> list = new ArrayList<>();
    private float time;
    private static final Identifier COMMON_TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/common.png");
    int startY = 0;
    private Button zoomInButton;
    private Button zoomOutButton;
    private int challenge;
    Object[] data;
    Button back;
    private double scrollAmount = 0;
    private int totalContentHeight = 0;

    public ChallengeScreen(int challenge, List<ItemStack> list, Object[] data) {
        super(Component.empty());
        this.challenge = challenge;
        this.list = list;
        this.data = data;
    }

    ItemStack stack;

    public ChallengeScreen(int challenge, List<ItemStack> list, Object[] data, ItemStack stack) {
        super(Component.empty());
        this.challenge = challenge;
        this.list = list;
        this.data = data;
        this.stack = stack;
    }

    @Override
    protected void init() {
        super.init();
        int buttonSize = 32;
        int padding = 5;
        int right = this.width - padding - buttonSize;
        int top = this.height - padding - buttonSize;
        zoomInButton = new NiceButton(
                right - buttonSize - padding, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-in.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleChallenge, Math.min(2.0, ClientConfig.guiScaleChallenge.get() + 0.1))
        );
        zoomOutButton = new NiceButton(
                right, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-out.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleChallenge, Math.max(0.1, ClientConfig.guiScaleChallenge.get() - 0.1))
        );
        this.addRenderableWidget(zoomInButton);
        this.addRenderableWidget(zoomOutButton);
        buttonSize = 128;
        back = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/back.png"),
                buttonSize, buttonSize,
                button -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new VestigeScreen(stack, getMinecraft().player)))
        );
        this.addRenderableWidget(back);
        back.visible = false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {

        guiGraphics.pose().pushMatrix();

        Component titleComponent;
        if(challenge == 13)
            titleComponent = Component.translatable("vp.get." + challenge, ServerConfig.rareItemChance.get()*100+"%").append(Component.literal((String)data[1])).withStyle(ChatFormatting.GRAY);
        else if(challenge == 12)
            titleComponent = Component.translatable("vp.get." + challenge, Minecraft.getInstance().player.getPersistentData().getIntOr("VPMaxChallenge" + challenge, 0)).append(Component.literal((String)data[1])).withStyle(ChatFormatting.GRAY);
        else titleComponent = Component.translatable("vp.get."+challenge).append(Component.literal((String)data[1])).withStyle(ChatFormatting.GRAY);
        float scale = (float) (1.5f * ClientConfig.guiScaleChallenge.get());
        int size = (int) (420*scale);
        int x = this.width/2 - size/2;
        int y = this.height/2 - size/2;
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, FRAME, x, y, 0, 0, size, size,size,size);
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL, this.width/2 + size/2, this.height/2 - size/6 + 35, 0, 0, size/6, size/6,size/6,size/6);

        // later draws are on top here, so the title goes after the frame
        if(challenge != 9) {
            List<FormattedCharSequence> lines = font.split(titleComponent, this.width / 2);
            for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                int lineWidth = font.width(lines.get(lineIndex));
                int textX = (this.width / 2) - (lineWidth / 2);
                int textY = (int) (10 + lineIndex * font.lineHeight);
                guiGraphics.text(font, lines.get(lineIndex), textX, textY, VPPortGui.legacyTextColor(ChatFormatting.GOLD.getColor()));
            }
        }
        int scissorTop = (int) (y+size/5.3);
        int scissorBottom = (int) (scissorTop+size/1.5); //this.height - 70;
        guiGraphics.enableScissor(0, scissorTop, this.width, scissorBottom);

        int scaledItemSize = Math.max(1, (int)(16 * scale));
        int itemSpacing = (int)((scaledItemSize + 2) * scale);
        int lineSpacing = (int)((scaledItemSize * 2 + 2) * scale);
        int textOffsetY = (int)(20 * scale);
        int startX = (int) (this.width/2 - (int) (160*scale));
        int currentStartY = (int) (this.height/1.85-size/2.95);
        int screenWidth = (int) (this.width/2-size*1.25);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float)(0), (float)(-scrollAmount));
        time += partialTicks * 0.008f;

        if(data[2] instanceof String && list.isEmpty()){
            List<FormattedCharSequence> lines = font.split(VPUtil.filterAndTranslate((String) data[2]), (int) (this.width/9.4+size/1.6));
            for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                int textX = startX;
                int textY = (int) (scissorTop + font.lineHeight * 3 + lineIndex * font.lineHeight * 2);
                guiGraphics.text(font, lines.get(lineIndex), textX, textY, VPPortGui.legacyTextColor(ChatFormatting.GRAY.getColor()));
            }
        }

        /*List<Component> componentList = new ArrayList<>();
        componentList.add(VPUtil.filterAndTranslate((String) data[2]));
        renderDescription(guiGraphics,font,componentList,startX,scissorTop + font.lineHeight*3,screenWidth,scissorTop*2,ChatFormatting.GRAY.getColor());*/

        if(challenge == 9) {
            Component goldenComp = Component.translatable("vp.golden").withStyle(ChatFormatting.GRAY).append(Component.literal(data[0] + "%").append(Component.literal((String) data[1])).withStyle(ChatFormatting.GRAY));
            renderCategory(guiGraphics, goldenComp.getString(), ChatFormatting.GRAY, list, startX, currentStartY, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY, scale);
        } else {
            renderCategory(guiGraphics, Component.translatable("vp.left").getString(), ChatFormatting.GRAY, list, startX, currentStartY, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY, scale);
        }
        this.totalContentHeight = this.startY + 50;
        if (challenge == 24){
            int extraY = this.startY + this.width/12;
            guiGraphics.text(font, Component.translatable("vp.tropic").getString(), startX, extraY, VPPortGui.legacyTextColor(ChatFormatting.BLUE.getColor()));
            extraY += this.width/30;
            guiGraphics.text(font, (String) data[2], startX, extraY, VPPortGui.legacyTextColor(ChatFormatting.GRAY.getColor()));
            extraY += this.width/12;
            guiGraphics.text(font, Component.translatable("vp.axolotl").getString(), startX, extraY, VPPortGui.legacyTextColor(ChatFormatting.BLUE.getColor()));
            extraY += this.width/30;
            guiGraphics.text(font, (String) data[0], startX, extraY, VPPortGui.legacyTextColor(ChatFormatting.GRAY.getColor()));
            this.totalContentHeight = extraY + 40;
        }

        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
        if(stack != null){
            back.visible = true;
            back.setX(x - back.getWidth() + (int)(52 * scale));
            back.setY((int)(y+size/5.1));
        }
        guiGraphics.pose().popMatrix();
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
    }

    private void renderDescription(GuiGraphicsExtractor guiGraphics, Font font, List<Component> components, int x, int y, int maxWidth, int maxHeight, int color) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        int scale = (int) window.getGuiScale();
        guiGraphics.enableScissor(x, y, x + maxWidth, y + maxHeight);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component component : components) {
            lines.addAll(font.split(component, maxWidth));
        }
        int drawY = (int) (y - scrollAmount);
        for (FormattedCharSequence line : lines) {
            if (drawY + font.lineHeight >= y && drawY <= y + maxHeight) {
                guiGraphics.text(font, line, x, drawY, VPPortGui.legacyTextColor(color));
            }
            drawY += font.lineHeight;
        }
        guiGraphics.disableScissor();
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL, (int) (x + maxWidth*0.95), (int) (y+maxHeight/3 - 20), 0, 0, 64, 64,64,64);
    }

    private void renderCategory(GuiGraphicsExtractor guiGraphics, String title, ChatFormatting color,
                                List<ItemStack> items, int startX, int startY, int screenWidth,
                                int itemSize, int itemSpacing, int lineSpacing, int textOffsetY, float scale) {

        Font font = Minecraft.getInstance().font;
        int currentX = startX;
        int currentY = startY + (int)(10 * scale);
        // the available width comes out negative, only its size matters
        int maxInRow = Math.max(1, Math.abs((screenWidth - startX - itemSize) / Math.max(1, itemSize + itemSpacing)));
        guiGraphics.text(font, title, startX, startY, VPPortGui.legacyTextColor(color.getColor()));
        for(int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if(i > 0 && i % maxInRow == 0) {
                currentX = startX;
                currentY += lineSpacing;
            }
            renderBack(guiGraphics,currentX+ (float) itemSize /2,currentY+ (float) itemSize /2,0,time,scale/2,itemSize);
            Matrix3x2fStack poseStack = guiGraphics.pose();
            poseStack.pushMatrix();
            poseStack.translate((float)(currentX), (float)(currentY));
            poseStack.scale((float)(scale), (float)(scale));
            guiGraphics.item(stack, 0, 0);
            poseStack.popMatrix();

            if(ClientConfig.guiScaleChallenge.get() >= 0.8) {
                Component name = VPUtil.filterAndTranslate(stack.getItem().getDescriptionId(), color);
                if(!VPUtil.getNbtS(stack,"EggName").isEmpty())
                    name = VPUtil.filterAndTranslate(VPUtil.getNbtS(stack,"EggName"), color);
                if (stack.getItem() instanceof SmithingTemplateItem templateItem)
                    {
                    name = VPUtil.getSmithingDescription(templateItem);
                    // the game has dropped the name of the Netherite Upgrade, the item itself is called so now
                    if (name.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text && !net.minecraft.client.resources.language.I18n.exists(text.getKey()))
                        name = stack.getHoverName();
                }
                else if (stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
                    name = VPUtil.filterAndTranslate(VPUtil.getSong(stack,Minecraft.getInstance().level));
                }

                int maxWidth = (int) ((itemSpacing - 8) * scale);
                List<FormattedCharSequence> lines = font.split(name, maxWidth);
                int textY = currentY + textOffsetY;
                for (FormattedCharSequence line : lines) {
                    int textX = currentX + (itemSize / 2) - (font.width(line) / 2);
                    guiGraphics.text(font, line, textX, textY, VPPortGui.legacyTextColor(color.getColor()));
                    textY += font.lineHeight + 2;
                }
            }
            currentX += itemSize + itemSpacing;
        }
        this.startY = currentY;
    }

    public static void renderBack(GuiGraphicsExtractor guiGraphics, float centerX, float centerY, float zOffset, float time, float baseScale, int size) {
        Matrix3x2fStack poseStack = guiGraphics.pose();
        float scale = Math.max(0.01f, baseScale + Mth.sin(time * Mth.PI * 3) * 0.2f);
        float alpha = 1.0f + Mth.sin(time * Mth.PI * 3) * 0.3f;


        
        poseStack.pushMatrix();
        poseStack.translate((float)(centerX), (float)(centerY));
        poseStack.scale((float)(scale), (float)(scale));
        poseStack.rotate((float)Math.toRadians(time * 240));
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, COMMON_TEXTURE, -size/2, -size/2, 0, 0, size, size, size, size, VPPortGui.alphaWhite(alpha));
        poseStack.popMatrix();

    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0x80000000);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        scrollAmount -= delta * 20;
        scrollAmount = Mth.clamp(scrollAmount, 0, Math.max(0, totalContentHeight - (this.height - 60)));
        return true;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent vpKey) {
        int keyCode = vpKey.key(), scanCode = vpKey.scancode(), modifiers = vpKey.modifiers();
        if ((keyCode == GLFW.GLFW_KEY_E ||
                keyCode == GLFW.GLFW_KEY_W ||
                keyCode == GLFW.GLFW_KEY_A ||
                keyCode == GLFW.GLFW_KEY_S ||
                keyCode == GLFW.GLFW_KEY_D ||
                keyCode == GLFW.GLFW_KEY_ESCAPE ||
                keyCode == GLFW.GLFW_KEY_SPACE)) {
            this.onClose();
            return true;
        }
        return true;
    }
}
