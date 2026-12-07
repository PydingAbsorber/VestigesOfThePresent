package com.pyding.vp.client;

import org.joml.Matrix3x2fStack;
import com.mojang.math.Axis;
import com.pyding.vp.item.MysteryChest;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ButtonPressPacket;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MysteryDropScreen extends Screen {

    public static List<ItemStack> list = new ArrayList<>();
    private float time;
    private static final Identifier COMMON_TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/common.png");
    private static final Identifier RARE_TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/rare.png");
    private static final Identifier MYTHIC_TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/mythic.png");
    private static final Identifier LEGENDARY_TEXTURE = Identifier.fromNamespaceAndPath("vp", "textures/item/legendary.png");
    int startY = 0;
    private Button zoomInButton;
    private Button zoomOutButton;
    private Button resetButton;

    public MysteryDropScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        super.init();
        int buttonSize = 32;
        int padding = 5;
        int right = this.width - padding - buttonSize;
        int top = this.height - padding - buttonSize;
        resetButton = new NiceButton(
                right - buttonSize*2 - padding*2, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/reset.png"),
                buttonSize, buttonSize,
                button -> PacketHandler.sendToServer(new ButtonPressPacket(42))
        );
        zoomInButton = new NiceButton(
                right - buttonSize - padding, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-in.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleLoot, Math.min(2.0, ClientConfig.guiScaleLoot.get() + 0.1))
        );
        zoomOutButton = new NiceButton(
                right, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-out.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleLoot, Math.max(0.1, ClientConfig.guiScaleLoot.get() - 0.1))
        );
        if(Minecraft.getInstance().player != null && Minecraft.getInstance().player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
            this.addRenderableWidget(resetButton);
        this.addRenderableWidget(zoomInButton);
        this.addRenderableWidget(zoomOutButton);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {

        time += partialTicks * 0.01f;
        float scaleMultiplier = (float) (ClientConfig.guiScaleLoot.get()+0f);
        float scale = 1.5f*scaleMultiplier;
        int scaledItemSize = Math.max(1, (int)(16 * scale));
        int itemSpacing = (int)((scaledItemSize+2) * scale);
        int lineSpacing = (int)((scaledItemSize*2+2) * scale);
        int textOffsetY = (int)(20 * scale);
        int startX = scaledItemSize;
        startY = scaledItemSize;
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();

        renderCategory(guiGraphics, "Common " + MysteryChest.commonChance*100 + "%", ChatFormatting.GRAY,
                MysteryChest.commonItems, startX, startY, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY,scale,"common");
        startY += 15;
        renderCategory(guiGraphics, "Rare " + MysteryChest.rareChance*100 + "%", ChatFormatting.BLUE,
                MysteryChest.rareItems, startX, startY + lineSpacing, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY,scale,"rare");
        startY += 15;
        renderCategory(guiGraphics, "Mythic " + MysteryChest.mythicChance*100 + "%", ChatFormatting.LIGHT_PURPLE,
                MysteryChest.mythicItems, startX, startY + lineSpacing, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY,scale,"mythic");
        startY += 15;
        renderCategory(guiGraphics, "Legendary " + MysteryChest.legendaryChance*100 + "%", ChatFormatting.RED,
                MysteryChest.legendaryItems, startX, startY + lineSpacing, screenWidth, scaledItemSize, itemSpacing, lineSpacing, textOffsetY,scale,"legendary");
        guiGraphics.centeredText(this.font, Component.translatable("vp.mystery.desc4").withStyle(ChatFormatting.GRAY), this.width / 2, 10, VPPortGui.legacyTextColor(0xFFFFFF));
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
    }

    private void renderCategory(GuiGraphicsExtractor guiGraphics, String title, ChatFormatting color,
                                List<ItemStack> items, int startX, int startY, int screenWidth,
                                int itemSize, int itemSpacing, int lineSpacing, int textOffsetY, float scale, String rarity) {

        Font font = Minecraft.getInstance().font;
        int currentX = startX;
        int currentY = startY + (int)(10 * scale);
        int maxInRow = Math.max(1, (screenWidth - startX - itemSize) / Math.max(1, itemSize + itemSpacing));

        guiGraphics.text(font, title, startX, startY, VPPortGui.legacyTextColor(color.getColor()));
        for(int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if(i > 0 && i % maxInRow == 0) {
                currentX = startX;
                currentY += lineSpacing;
            }
            renderBack(guiGraphics,currentX+ (float) itemSize /2,currentY+ (float) itemSize /2,0,rarity,time,scale/2,itemSize);
            Matrix3x2fStack poseStack = guiGraphics.pose();
            poseStack.pushMatrix();
            poseStack.translate((float)(currentX), (float)(currentY));
            poseStack.scale((float)(scale), (float)(scale));
            guiGraphics.item(stack, 0, 0);
            poseStack.popMatrix();
            Component name = VPUtil.filterAndTranslate(stack.getItem().getDescriptionId(),color);
            int maxWidth = Math.max(1, (int)((itemSpacing - 8) * scale));
            List<FormattedCharSequence> lines = font.split(name, maxWidth);

            int textY = currentY + textOffsetY;
            for (FormattedCharSequence line : lines) {
                int textX = currentX + (itemSize/2) - (font.width(line)/2);
                guiGraphics.text(font, line, textX, textY, VPPortGui.legacyTextColor(color.getColor()));
                textY += font.lineHeight+2;
            }
            String count = "x" + stack.getCount();
            int countX = currentX + (itemSize/2) - (font.width(count)/2);
            guiGraphics.text(font, count, countX, textY, VPPortGui.legacyTextColor(color.getColor()));
            currentX += itemSize + itemSpacing;
        }
        this.startY = currentY;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0x80000000);
    }

    public static void renderBack(GuiGraphicsExtractor guiGraphics, float centerX, float centerY, float zOffset, String rarity, float time, float baseScale, int size) {
        Identifier texture = switch (rarity) {
            case "legendary" -> LEGENDARY_TEXTURE;
            case "mythic" -> MYTHIC_TEXTURE;
            case "rare" -> RARE_TEXTURE;
            default -> COMMON_TEXTURE;
        };
        Matrix3x2fStack poseStack = guiGraphics.pose();
        float scale = Math.max(0.01f, baseScale + Mth.sin(time * Mth.PI * 3) * 0.2f);
        float alpha = 1.0f + Mth.sin(time * Mth.PI * 3) * 0.3f;


        
        poseStack.pushMatrix();
        poseStack.translate((float)(centerX), (float)(centerY));
        poseStack.scale((float)(scale), (float)(scale));
        poseStack.rotate((float)Math.toRadians(time * 240));
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, -size/2, -size/2, 0, 0, size, size, size, size, VPPortGui.alphaWhite(alpha));
        poseStack.popMatrix();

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
